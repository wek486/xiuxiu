package com.ruoyi.xiuxiu;

import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;

/** @author cwy */
@RestController
@RequestMapping("/xiuxiu")
public class XiuxiuController extends BaseController
{
    private final XiuxiuService service;
    private final AmapAddressService addresses;

    public XiuxiuController(XiuxiuService service, AmapAddressService addresses)
    {
        this.service = service;
        this.addresses = addresses;
    }

    @GetMapping("/options")
    public AjaxResult options()
    {
        require("customer", "worker", "manager");
        return success().put("regions", service.regions(has("manager"))).put("types", service.serviceTypes())
            .put("serviceItems", service.serviceItems()).put("addressLocationAvailable", addresses.available());
    }

    @PostMapping("/addresses/current")
    @RateLimiter(time = 60, count = 30, limitType = LimitType.IP)
    public AjaxResult currentAddress(@RequestBody AmapAddressService.Coordinates position)
    {
        require("customer");
        return success(addresses.locate(position));
    }

    @PostMapping("/regions")
    public AjaxResult region(@RequestBody XiuxiuService.Region input)
    {
        require("manager");
        service.saveRegion(input);
        return success();
    }

    @GetMapping("/staff")
    public AjaxResult staff()
    {
        require("manager");
        return success(service.staff());
    }

    @GetMapping("/workers")
    public AjaxResult workers(@RequestParam(required = false) Long orderId)
    {
        require("manager");
        return success(service.workers(orderId));
    }

    @PostMapping("/workers")
    public AjaxResult createWorker(@RequestBody XiuxiuService.WorkerInput input)
    {
        require("manager");
        service.createWorker(input, getUsername());
        return success();
    }

    @PutMapping("/workers/{userId}/phone")
    public AjaxResult updateWorkerPhone(@PathVariable long userId, @RequestBody XiuxiuService.WorkerPhone input)
    {
        require("manager");
        service.updateWorkerPhone(userId, input);
        return success();
    }

    @PostMapping("/staff")
    public AjaxResult addStaff(@RequestBody XiuxiuService.Staff input)
    {
        require("manager");
        service.addStaff(input);
        return success();
    }

    @DeleteMapping("/staff")
    public AjaxResult removeStaff(@RequestBody XiuxiuService.Staff input)
    {
        require("manager");
        service.removeStaff(input);
        return success();
    }

    @GetMapping("/catalog")
    public AjaxResult catalog(@RequestParam String serviceType)
    {
        require("customer");
        return success(service.catalog(serviceType));
    }

    @PostMapping("/orders")
    public AjaxResult create(@RequestBody XiuxiuService.OrderInput input)
    {
        require("customer");
        return success().put("orderNo", service.create(getUserId(), input));
    }

    @GetMapping("/orders")
    public AjaxResult list(@RequestParam String scope, @RequestParam(required = false) Long regionId,
        @RequestParam(required = false) String serviceType, @RequestParam(required = false) String status,
        @RequestParam(required = false) String orderNo, @RequestParam(defaultValue = "1") int pageNum,
        @RequestParam(defaultValue = "10") int pageSize)
    {
        require(switch (scope) {
            case "mine" -> "customer";
            case "assigned", "available" -> "worker";
            case "manage" -> "manager";
            default -> throw new ServiceException("订单查询范围无效");
        });
        return success(service.orders(getUserId(), scope, regionId, serviceType, status, orderNo,
            Math.max(1, pageNum), Math.max(1, Math.min(100, pageSize))));
    }

    @GetMapping("/orders/{id}")
    public AjaxResult detail(@PathVariable long id)
    {
        require("customer", "worker", "manager");
        return success(service.detail(getUserId(), id, has("manager"), has("worker"), has("customer")));
    }

    @PostMapping("/orders/{id}/{action}")
    public AjaxResult act(@PathVariable long id, @PathVariable String action,
        @RequestBody(required = false) XiuxiuService.Action input)
    {
        require(switch (action) {
            case "assign" -> "manager";
            case "claim", "depart", "start", "submit", "release" -> "worker";
            case "accept", "reject", "cancel" -> "customer";
            default -> throw new ServiceException("不支持该操作");
        });
        service.act(getUserId(), id, action, input == null ? new XiuxiuService.Action(null, null, null) : input);
        return success();
    }

    private static boolean has(String role)
    {
        return SecurityUtils.hasPermi("xiuxiu:" + role);
    }

    private static void require(String... roles)
    {
        for (String role : roles)
        {
            if (has(role))
            {
                return;
            }
        }
        throw new org.springframework.security.access.AccessDeniedException("当前账号无权执行该操作");
    }
}

