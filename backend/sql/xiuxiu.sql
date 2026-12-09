-- Run against the existing RuoYi database after the base schema.
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS xx_region (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE,
    enabled TINYINT NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS xx_staff_scope (
    user_id BIGINT NOT NULL,
    region_id BIGINT NOT NULL,
    service_type VARCHAR(24) NOT NULL,
    PRIMARY KEY (user_id, region_id, service_type),
    KEY xx_scope_match (region_id, service_type, user_id),
    FOREIGN KEY (region_id) REFERENCES xx_region(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS xx_order (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(35) NOT NULL UNIQUE,
    region_id BIGINT NOT NULL,
    service_type VARCHAR(24) NOT NULL,
    service_item VARCHAR(80),
    customer_id BIGINT NOT NULL,
    worker_id BIGINT,
    item_name VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL,
    contact VARCHAR(30) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    images VARCHAR(2000),
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY xx_order_match (status, region_id, service_type, id),
    KEY xx_order_customer (customer_id, id),
    KEY xx_order_worker (worker_id, id),
    FOREIGN KEY (region_id) REFERENCES xx_region(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS xx_order_log (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    actor_id BIGINT NOT NULL,
    action VARCHAR(24) NOT NULL,
    from_status VARCHAR(24),
    to_status VARCHAR(24) NOT NULL,
    previous_worker_id BIGINT,
    worker_id BIGINT,
    note VARCHAR(1000),
    images VARCHAR(2000),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY xx_log_order (order_id, id),
    FOREIGN KEY (order_id) REFERENCES xx_order(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

START TRANSACTION;
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by)
SELECT '修修服务类型', 'xiuxiu_service', '0', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type='xiuxiu_service');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, is_default, status, create_by)
SELECT 1, '维修', 'repair', 'xiuxiu_service', 'N', '0', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type='xiuxiu_service' AND dict_value='repair');
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, is_default, status, create_by)
SELECT 2, '安装', 'install', 'xiuxiu_service', 'N', '0', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type='xiuxiu_service' AND dict_value='install');
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, is_default, status, create_by)
SELECT 3, '回收', 'recycle', 'xiuxiu_service', 'N', '0', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type='xiuxiu_service' AND dict_value='recycle');

INSERT INTO sys_role (role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by)
SELECT '修修客户', 'xiuxiu_customer', 10, '1', 1, 1, '0', '0', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key='xiuxiu_customer');
INSERT INTO sys_role (role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by)
SELECT '修修工作人员', 'xiuxiu_worker', 11, '1', 1, 1, '0', '0', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key='xiuxiu_worker');
INSERT INTO sys_role (role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by)
SELECT '修修业务管理员', 'xiuxiu_manager', 12, '1', 1, 1, '0', '0', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key='xiuxiu_manager');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, is_frame, is_cache, menu_type, visible, status, icon, create_by)
SELECT '修修服务', 0, 12, 'xiuxiu', 1, 0, 'M', '0', '0', 'tool', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=0 AND path='xiuxiu');
SET @xiuxiu_parent = (SELECT menu_id FROM sys_menu WHERE parent_id=0 AND path='xiuxiu' ORDER BY menu_id LIMIT 1);

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by)
SELECT '在线下单', @xiuxiu_parent, 1, 'create', 'xiuxiu/create', 1, 1, 'C', '1', '0', 'xiuxiu:customer', '#', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@xiuxiu_parent AND path='create');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by)
SELECT entry.title, @xiuxiu_parent, entry.sort_order, entry.path, 'xiuxiu/create', 1, 1, 'C', '0', '0', 'xiuxiu:customer', '#', 'admin'
FROM (
    SELECT '维修下单' AS title, 'create-repair' AS path, 1 AS sort_order
    UNION ALL SELECT '安装下单', 'create-install', 1
    UNION ALL SELECT '回收下单', 'create-recycle', 1
) entry
WHERE @xiuxiu_parent IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@xiuxiu_parent AND path=entry.path)
ORDER BY FIELD(entry.path, 'create-repair', 'create-install', 'create-recycle');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by)
SELECT '我的订单', @xiuxiu_parent, 2, 'mine', 'xiuxiu/mine', 1, 1, 'C', '0', '0', 'xiuxiu:customer', '#', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@xiuxiu_parent AND path='mine');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by)
SELECT '可接订单', @xiuxiu_parent, 3, 'available', 'xiuxiu/available', 1, 1, 'C', '0', '0', 'xiuxiu:worker', '#', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@xiuxiu_parent AND path='available');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by)
SELECT '我的任务', @xiuxiu_parent, 4, 'assigned', 'xiuxiu/assigned', 1, 1, 'C', '0', '0', 'xiuxiu:worker', '#', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@xiuxiu_parent AND path='assigned');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by)
SELECT '服务订单管理', @xiuxiu_parent, 5, 'manage', 'xiuxiu/manage', 1, 1, 'C', '0', '0', 'xiuxiu:manager', '#', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@xiuxiu_parent AND path='manage');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by)
SELECT '服务区域管理', @xiuxiu_parent, 6, 'regions', 'xiuxiu/regions', 1, 1, 'C', '0', '0', 'xiuxiu:manager', '#', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@xiuxiu_parent AND path='regions');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by)
SELECT '工作人员管理', @xiuxiu_parent, 7, 'staff', 'xiuxiu/staff', 1, 1, 'C', '0', '0', 'xiuxiu:manager', '#', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@xiuxiu_parent AND path='staff');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r CROSS JOIN sys_menu m
WHERE r.role_key IN ('xiuxiu_customer', 'xiuxiu_worker', 'xiuxiu_manager')
  AND (m.menu_id=@xiuxiu_parent OR (m.parent_id=@xiuxiu_parent AND m.perms=CONCAT('xiuxiu:', SUBSTRING(r.role_key, 8))));
COMMIT;

