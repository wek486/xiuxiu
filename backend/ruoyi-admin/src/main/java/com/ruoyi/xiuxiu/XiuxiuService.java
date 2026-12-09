package com.ruoyi.xiuxiu;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.service.ISysUserService;

/** @author cwy */
@Service
public class XiuxiuService
{
    private static final Map<String, List<String>> SERVICE_ITEMS = Map.of(
        "repair", List.of("家电维修", "水电维修", "门窗维修", "其他维修"),
        "install", List.of("家电安装", "灯具安装", "家具与挂件安装", "其他安装"),
        "recycle", List.of("旧家电回收", "旧家具回收", "废旧电子产品回收", "其他回收"));

    public Map<String, List<String>> serviceItems()
    {
        return SERVICE_ITEMS;
    }

    private static final String MATCH = """
        EXISTS (SELECT 1 FROM xx_staff_scope s
        JOIN xx_region sr ON sr.id=s.region_id AND sr.enabled=1
        JOIN sys_user u ON u.user_id=s.user_id AND u.status='0' AND u.del_flag='0'
        JOIN sys_user_role ur ON ur.user_id=u.user_id
        JOIN sys_role wr ON wr.role_id=ur.role_id AND wr.role_key='xiuxiu_worker'
            AND wr.status='0' AND wr.del_flag='0'
        WHERE s.region_id=o.region_id AND s.service_type=o.service_type
        """;
    private static final String PUBLIC_COLUMNS = """
        o.id, o.order_no AS orderNo, o.service_type AS serviceType, o.service_item AS serviceItem, r.name AS regionName,
        o.region_id AS regionId, o.item_name AS itemName, o.status, o.created_at AS createdAt
        """;
    private static final String PRIVATE_COLUMNS = """
        , o.address, o.contact, o.description, o.images,
        o.address_longitude AS addressLongitude, o.address_latitude AS addressLatitude,
        o.worker_id AS workerId, w.nick_name AS workerName
        """;
    private static final String ORDERS = """
        FROM xx_order o JOIN xx_region r ON r.id=o.region_id
        LEFT JOIN sys_user w ON w.user_id=o.worker_id
        """;

    private final JdbcTemplate db;
    private final ISysUserService users;

    public XiuxiuService(JdbcTemplate db, ISysUserService users)
    {
        this.db = db;
        this.users = users;
    }

    public record Region(Long id, String name, boolean enabled) {}
    public record Staff(Long userId, Long regionId, String serviceType) {}
    public record WorkerInput(String username, String name, String password, String phone, Long regionId, String serviceType) {}
    public record WorkerPhone(String phone) {}
    public record OrderInput(Long regionId, String serviceType, String serviceItem, String itemName, Long catalogProductId, String address,
        String contact, String description, String images, BigDecimal addressLongitude, BigDecimal addressLatitude) {}
    public record Action(Long workerId, String note, String images) {}
    public record Page(List<Map<String, Object>> rows, long total) {}
    private record Snapshot(Long regionId, String serviceType, Long customerId, Long workerId, String status) {}

    public List<Map<String, Object>> regions(boolean includeDisabled)
    {
        return db.queryForList("SELECT id,name,enabled FROM xx_region"
            + (includeDisabled ? "" : " WHERE enabled=1") + " ORDER BY name,id");
    }

    public void saveRegion(Region region)
    {
        String name = required(region.name(), "区域名称", 80);
        try
        {
            if (region.id() == null)
            {
                db.update("INSERT INTO xx_region(name,enabled) VALUES (?,?)", name, region.enabled());
            }
            else if (db.update("UPDATE xx_region SET name=?,enabled=? WHERE id=?",
                name, region.enabled(), region.id()) == 0)
            {
                throw new ServiceException("服务区域不存在");
            }
        }
        catch (org.springframework.dao.DuplicateKeyException e)
        {
            throw new ServiceException("该区域名称已存在");
        }
    }

    public List<Map<String, Object>> staff()
    {
        return db.queryForList("""
            SELECT s.user_id AS userId,s.region_id AS regionId,s.service_type AS serviceType,
                u.nick_name AS workerName,u.user_name AS username,u.phonenumber AS phone,r.name AS regionName
            FROM xx_staff_scope s JOIN sys_user u ON u.user_id=s.user_id
            JOIN xx_region r ON r.id=s.region_id WHERE u.del_flag='0'
            ORDER BY s.user_id,r.name,s.service_type
            """);
    }

    public List<Map<String, Object>> workers(Long orderId)
    {
        if (orderId != null)
        {
            return db.queryForList("""
                SELECT DISTINCT candidate.user_id AS id, u.nick_name AS name, u.user_name AS username
                FROM xx_staff_scope candidate JOIN sys_user u ON u.user_id=candidate.user_id
                JOIN xx_order o ON o.region_id=candidate.region_id AND o.service_type=candidate.service_type
                WHERE o.id=? AND
                """ + MATCH + " AND s.user_id=candidate.user_id) ORDER BY name,id", orderId);
        }
        return db.queryForList("""
            SELECT DISTINCT u.user_id AS id,u.nick_name AS name,u.user_name AS username
            FROM sys_user u JOIN sys_user_role ur ON ur.user_id=u.user_id
            JOIN sys_role r ON r.role_id=ur.role_id
            WHERE u.status='0' AND u.del_flag='0' AND r.role_key='xiuxiu_worker'
                AND r.status='0' AND r.del_flag='0' ORDER BY name,id
            """);
    }

    public List<Map<String, Object>> serviceTypes()
    {
        return db.queryForList("""
            SELECT dict_value AS value,dict_label AS label FROM sys_dict_data
            WHERE dict_type='xiuxiu_service' AND status='0' ORDER BY dict_sort,dict_code
            """);
    }

    @Transactional
    public void createWorker(WorkerInput input, String operator)
    {
        requireRegionAndType(input.regionId(), input.serviceType());
        String username = required(input.username(), "登录账号", UserConstants.USERNAME_MAX_LENGTH);
        if (username.length() < UserConstants.USERNAME_MIN_LENGTH || !username.matches("[A-Za-z0-9_]+"))
        {
            throw new ServiceException("登录账号须由字母、数字或下划线组成，且符合若依账号长度要求");
        }
        String password = input.password();
        if (password == null || password.isBlank() || password.length() < UserConstants.PASSWORD_MIN_LENGTH
            || password.length() > UserConstants.PASSWORD_MAX_LENGTH)
        {
            throw new ServiceException("初始密码长度须为 5 到 20 个字符");
        }
        List<Long> roles = db.queryForList("""
            SELECT role_id FROM sys_role WHERE role_key='xiuxiu_worker' AND status='0' AND del_flag='0'
            ORDER BY role_id LIMIT 1 FOR UPDATE
            """, Long.class);
        if (roles.isEmpty())
        {
            throw new ServiceException("请先启用修修工作人员角色");
        }

        SysUser user = new SysUser();
        user.setUserName(username);
        user.setNickName(required(input.name(), "工作人员姓名", 30));
        if (!users.checkUserNameUnique(user))
        {
            throw new ServiceException("登录账号已存在，请选择现有账号添加服务范围");
        }
        setPhone(user, input.phone());
        user.setStatus("0");
        user.setCreateBy(operator);
        user.setPassword(SecurityUtils.encryptPassword(password));
        user.setRoleIds(new Long[] { roles.get(0) });
        users.insertUser(user);
        db.update("INSERT INTO xx_staff_scope(user_id,region_id,service_type) VALUES (?,?,?)",
            user.getUserId(), input.regionId(), input.serviceType());
    }

    @Transactional
    public void updateWorkerPhone(long userId, WorkerPhone input)
    {
        Integer found = db.queryForObject("""
            SELECT COUNT(*) FROM sys_user u JOIN sys_user_role ur ON ur.user_id=u.user_id
            JOIN sys_role r ON r.role_id=ur.role_id
            WHERE u.user_id=? AND u.del_flag='0' AND r.role_key='xiuxiu_worker' AND r.del_flag='0'
            """, Integer.class, userId);
        if (found == 0)
        {
            throw new ServiceException("工作人员不存在");
        }
        SysUser user = new SysUser(userId);
        setPhone(user, input.phone());
        if (users.updateUserProfile(user) == 0)
        {
            throw new ServiceException("未能保存工作人员手机号，请重试");
        }
    }

    private void setPhone(SysUser user, String value)
    {
        user.setPhonenumber(mobile(value));
        if (!users.checkPhoneUnique(user))
        {
            throw new ServiceException("该手机号已被其他账号使用");
        }
    }

    public void addStaff(Staff staff)
    {
        requireRegionAndType(staff.regionId(), staff.serviceType());
        if (staff.userId() == null || workers(null).stream().noneMatch(row ->
            ((Number) row.get("id")).longValue() == staff.userId()))
        {
            throw new ServiceException("请选择启用且拥有修修工作人员角色的账号");
        }
        try
        {
            db.update("INSERT INTO xx_staff_scope(user_id,region_id,service_type) VALUES (?,?,?)",
                staff.userId(), staff.regionId(), staff.serviceType());
        }
        catch (org.springframework.dao.DuplicateKeyException e)
        {
            throw new ServiceException("该人员已配置相同的区域和岗位");
        }
    }

    public void removeStaff(Staff staff)
    {
        db.update("DELETE FROM xx_staff_scope WHERE user_id=? AND region_id=? AND service_type=?",
            staff.userId(), staff.regionId(), staff.serviceType());
    }

    public List<Map<String, Object>> catalog(String type)
    {
        if (type == null || !SERVICE_ITEMS.containsKey(type))
        {
            throw new ServiceException("请选择有效的服务类型");
        }
        return db.queryForList("""
            SELECT p.id,p.name,p.service_item AS serviceItem,p.keywords,c.id AS categoryId,c.name AS categoryName
            FROM xx_catalog_product p JOIN xx_catalog_category c ON c.id=p.category_id
            WHERE c.service_type=? AND c.enabled=1 AND p.enabled=1
            ORDER BY c.sort_order,c.id,p.sort_order,p.id
            """, type);
    }

    @Transactional
    public String create(long actor, OrderInput order)
    {
        requireRegionAndType(order.regionId(), order.serviceType());
        String serviceItem;
        String itemName;
        if (order.catalogProductId() == null)
        {
            serviceItem = required(order.serviceItem(), "服务子类目", 80);
            itemName = required(order.itemName(), "设备或物品名称", 100);
        }
        else
        {
            List<Map<String, Object>> products = db.queryForList("""
                SELECT p.name,p.service_item FROM xx_catalog_product p
                JOIN xx_catalog_category c ON c.id=p.category_id
                WHERE p.id=? AND c.service_type=? AND c.enabled=1 AND p.enabled=1
                """, order.catalogProductId(), order.serviceType());
            if (products.isEmpty())
            {
                throw new ServiceException("该设备或物品已停用或不属于当前服务类型，请重新选择");
            }
            itemName = (String) products.get(0).get("name");
            serviceItem = (String) products.get(0).get("service_item");
        }
        if (!SERVICE_ITEMS.getOrDefault(order.serviceType(), List.of()).contains(serviceItem))
        {
            throw new ServiceException("请选择与主类目对应的服务子类目");
        }
        BigDecimal longitude = order.addressLongitude();
        BigDecimal latitude = order.addressLatitude();
        if ((longitude != null || latitude != null) && !AmapAddressService.validCoordinates(longitude, latitude))
        {
            throw new ServiceException("地址坐标无效，请重新选择地址");
        }
        String number = "XX" + UUID.randomUUID().toString().replace("-", "").toUpperCase(java.util.Locale.ROOT);
        db.update("""
            INSERT INTO xx_order(order_no,region_id,service_type,service_item,customer_id,item_name,catalog_product_id,address,contact,description,images,
                address_longitude,address_latitude)
            VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)
            """, number, order.regionId(), order.serviceType(), serviceItem, actor, itemName, order.catalogProductId(),
            required(order.address(), "详细地址", 255), mobile(order.contact()),
            required(order.description(), "服务说明", 1000), optional(order.images(), 2000),
            longitude == null ? null : longitude.setScale(6, RoundingMode.HALF_UP),
            latitude == null ? null : latitude.setScale(6, RoundingMode.HALF_UP));
        long id = db.queryForObject("SELECT id FROM xx_order WHERE order_no=?", Long.class, number);
        log(id, actor, "create", null, "OPEN", null, null, null, null);
        return number;
    }

    public Page orders(long actor, String scope, Long region, String type, String status,
        String number, int page, int size)
    {
        List<Object> args = new ArrayList<>();
        String where = switch (scope)
        {
            case "mine" -> " WHERE o.customer_id=?";
            case "assigned" -> " WHERE o.worker_id=?";
            case "available" -> " WHERE o.status='OPEN' AND " + MATCH + " AND s.user_id=?)";
            case "manage" -> " WHERE 1=1";
            default -> throw new ServiceException("订单查询范围无效");
        };
        if (!"manage".equals(scope))
        {
            args.add(actor);
        }
        if (region != null)
        {
            where += " AND o.region_id=?";
            args.add(region);
        }
        if (type != null && !type.isBlank())
        {
            where += " AND o.service_type=?";
            args.add(type);
        }
        if (status != null && !status.isBlank())
        {
            where += " AND o.status=?";
            args.add(status);
        }
        if (number != null && !number.isBlank())
        {
            where += " AND o.order_no LIKE ?";
            args.add(number.trim() + "%");
        }
        long total = db.queryForObject("SELECT COUNT(*) " + ORDERS + where, Long.class, args.toArray());
        String columns = switch (scope)
        {
            case "available" -> PUBLIC_COLUMNS;
            case "manage" -> PUBLIC_COLUMNS + PRIVATE_COLUMNS + ", " + MATCH + ") AS hasEligible";
            default -> PUBLIC_COLUMNS + PRIVATE_COLUMNS;
        };
        args.add(size);
        args.add((long) (page - 1) * size);
        return new Page(db.queryForList("SELECT " + columns + " " + ORDERS + where +
            " ORDER BY o.id DESC LIMIT ? OFFSET ?", args.toArray()), total);
    }

    public Map<String, Object> detail(long actor, long id, boolean manager, boolean worker, boolean customer)
    {
        String access = " WHERE o.id=? AND (? OR (? AND o.worker_id=?) OR (? AND o.customer_id=?))";
        List<Map<String, Object>> rows = db.queryForList("SELECT " + PUBLIC_COLUMNS + PRIVATE_COLUMNS +
            ", CASE WHEN o.status IN ('ASSIGNED','EN_ROUTE','SERVING','REVIEW') OR ? THEN w.phonenumber END AS workerPhone "
            + ORDERS + access, manager, id, manager, worker, actor, customer, actor);
        if (rows.isEmpty())
        {
            throw new ServiceException("订单不存在或当前账号无权查看");
        }
        Map<String, Object> result = rows.get(0);
        result.put("history", db.queryForList("""
            SELECT l.id,l.action,l.note,l.images,l.to_status AS status,l.created_at AS createdAt,
                u.nick_name AS actorName,w.nick_name AS workerName,p.nick_name AS previousWorkerName
            FROM xx_order_log l LEFT JOIN sys_user u ON u.user_id=l.actor_id
            LEFT JOIN sys_user w ON w.user_id=l.worker_id
            LEFT JOIN sys_user p ON p.user_id=l.previous_worker_id
            WHERE l.order_id=? ORDER BY l.id
            """, id));
        return result;
    }

    @Transactional
    public void act(long actor, long id, String action, Action input)
    {
        List<Snapshot> rows = db.query("""
            SELECT region_id,service_type,customer_id,worker_id,status FROM xx_order WHERE id=? FOR UPDATE
            """, (rs, n) -> new Snapshot(rs.getLong("region_id"), rs.getString("service_type"),
                rs.getLong("customer_id"), rs.getObject("worker_id", Long.class), rs.getString("status")), id);
        if (rows.isEmpty())
        {
            throw new ServiceException("订单不存在");
        }
        Snapshot current = rows.get(0);
        String status = current.status();
        Long worker = current.workerId();
        String note = null;
        String images = null;
        String next;
        switch (action)
        {
            case "claim", "assign" -> {
                require("OPEN".equals(status) || ("assign".equals(action) && "ASSIGNED".equals(status)));
                worker = "claim".equals(action) ? Long.valueOf(actor) : input.workerId();
                require(worker != null && !worker.equals(current.workerId()));
                Integer matched = db.queryForObject("SELECT COUNT(*) FROM xx_order o WHERE o.id=? AND "
                    + MATCH + " AND s.user_id=?)", Integer.class, id, worker);
                if (matched == 0)
                {
                    throw new ServiceException("该人员当前不匹配订单的区域和岗位");
                }
                next = "ASSIGNED";
            }
            case "depart" -> {
                require(worker != null && worker == actor && "ASSIGNED".equals(status));
                next = "EN_ROUTE";
            }
            case "start" -> {
                require(worker != null && worker == actor && beforeService(status));
                next = "SERVING";
            }
            case "submit" -> {
                require(worker != null && worker == actor && "SERVING".equals(status));
                note = required(input.note(), "服务结果", 1000);
                images = optional(input.images(), 2000);
                next = "REVIEW";
            }
            case "accept", "reject" -> {
                require(current.customerId() == actor && "REVIEW".equals(status));
                if ("reject".equals(action))
                {
                    note = required(input.note(), "退回原因", 1000);
                }
                next = "accept".equals(action) ? "DONE" : "SERVING";
            }
            case "cancel" -> {
                require(current.customerId() == actor && ("OPEN".equals(status) || beforeService(status)));
                next = "CANCELLED";
            }
            case "release" -> {
                require(worker != null && worker == actor && beforeService(status));
                note = required(input.note(), "放弃原因", 1000);
                worker = null;
                next = "OPEN";
            }
            default -> throw new ServiceException("不支持该操作");
        }
        db.update("UPDATE xx_order SET status=?,worker_id=? WHERE id=?", next, worker, id);
        log(id, actor, action, status, next, current.workerId(), worker, note, images);
    }

    private void log(long order, long actor, String action, String before, String after, Long previousWorker,
        Long worker, String note, String images)
    {
        db.update("""
            INSERT INTO xx_order_log(order_id,actor_id,action,from_status,to_status,previous_worker_id,worker_id,note,images)
            VALUES (?,?,?,?,?,?,?,?,?)
            """, order, actor, action, before, after, previousWorker, worker, note, images);
    }

    private void requireRegionAndType(Long region, String type)
    {
        if (region == null || db.queryForObject("SELECT COUNT(*) FROM xx_region WHERE id=? AND enabled=1",
            Integer.class, region) == 0)
        {
            throw new ServiceException("请选择启用的服务区域");
        }
        if (type == null || serviceTypes().stream().noneMatch(row -> type.equals(row.get("value"))))
        {
            throw new ServiceException("请选择启用的服务类型");
        }
    }

    private static boolean beforeService(String status)
    {
        return "ASSIGNED".equals(status) || "EN_ROUTE".equals(status);
    }

    private static void require(boolean allowed)
    {
        if (!allowed)
        {
            throw new ServiceException("当前订单状态或归属不允许该操作，请刷新订单");
        }
    }

    private static String mobile(String value)
    {
        String phone = required(value, "手机号", 11);
        if (!phone.matches("1[3-9][0-9]{9}"))
        {
            throw new ServiceException("请输入有效的 11 位手机号");
        }
        return phone;
    }

    private static String required(String value, String label, int limit)
    {
        if (value == null || value.isBlank() || value.trim().length() > limit)
        {
            throw new ServiceException(label + "不能为空且不能超过 " + limit + " 字");
        }
        return value.trim();
    }

    private static String optional(String value, int limit)
    {
        if (value != null && value.length() > limit)
        {
            throw new ServiceException("图片引用过长");
        }
        return value;
    }
}

