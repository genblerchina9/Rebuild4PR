package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.WorkOrderAssignDTO;
import com.mallmanagesystem.dto.WorkOrderCreateDTO;
import com.mallmanagesystem.dto.WorkOrderProcessDTO;
import com.mallmanagesystem.entity.WorkOrder;
import com.mallmanagesystem.service.IDispatchService;
import com.mallmanagesystem.service.IWorkOrderService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.WorkOrderVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 移动端工单 API
 *
 * @author system
 * @since 2026-03-03
 */
@Slf4j
@RestController
@RequestMapping("/mobile/wo")
@RequiredArgsConstructor
public class MobileWorkOrderController {

    private final IWorkOrderService workOrderService;
    private final IDispatchService dispatchService;
    private final HttpServletRequest httpRequest;

    /**
     * 我的待办（商管身份）
     * - 商户身份：返回空列表
     * - 商管身份：返回分配给当前用户的工单
     */
    @GetMapping("/my-todo")
    public Result<PageResult<WorkOrder>> myTodo(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        // 商户没有待办工单
        if (isMerchant()) {
            return Result.success(new PageResult<WorkOrder>());
        }
        Long userId = SecurityUtils.getCurrentUserId();
        // 商管：查询分配给自己的工单（ASSIGNED或PROCESSING状态）
        return Result.success(workOrderService.getPage(page, size,
                null, "ASSIGNED,PROCESSING", null, null, null, null, userId, null));
    }

    /**
     * 我创建的工单
     * - 商户身份：返回source=MERCHANT且creatorId=当前用户的工单
     * - 商管身份：返回source=INTERNAL或SYSTEM且creatorId=当前用户的工单
     */
    @GetMapping("/my-created")
    public Result<PageResult<WorkOrder>> myCreated(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String source) {
        Long userId = SecurityUtils.getCurrentUserId();
        String activeIdentity = httpRequest.getHeader("X-Active-Identity");
        boolean merchant = isMerchant();
        // 根据身份过滤source
        String filterSource = source;
        if (filterSource == null) {
            filterSource = merchant ? "MERCHANT" : "INTERNAL,SYSTEM";
        }
        log.info("my-created query: userId={}, activeIdentity={}, isMerchant={}, filterSource={}",
                userId, activeIdentity, merchant, filterSource);
        return Result.success(workOrderService.getPageByCreatorAndSource(
                page, size, userId, filterSource));
    }

    /**
     * 工单池（仅商管身份可访问）
     * - 商户身份：返回错误
     * - 商管身份：返回状态为POOL的工单
     */
    @GetMapping("/pool")
    public Result<PageResult<WorkOrder>> pool(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        // 商户不能访问工单池
        if (isMerchant()) {
            return Result.error("商户无权访问工单池");
        }
        return Result.success(workOrderService.getPage(page, size,
                null, "POOL", null, null, null, null, null, null));
    }

    /**
     * 已完成的工单（VERIFIED + CLOSED）
     * - 商户身份：返回自己创建的已完成工单
     * - 商管身份：返回分配给自己且已完成的工单
     */
    @GetMapping("/my-done")
    public Result<PageResult<WorkOrder>> myDone(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (isMerchant()) {
            // 商户：查询自己创建的已验收/已关闭工单
            return Result.success(workOrderService.getPage(page, size,
                    null, "VERIFIED,CLOSED", null, null, null, null, null, userId));
        } else {
            // 商管：查询分配给自己的已验收/已关闭工单
            return Result.success(workOrderService.getPage(page, size,
                    null, "VERIFIED,CLOSED", null, null, null, null, userId, null));
        }
    }

    @GetMapping("/{id}")
    public Result<WorkOrderVO> getDetail(@PathVariable Long id) {
        WorkOrderVO vo = workOrderService.getDetail(id);
        return vo != null ? Result.success(vo) : Result.error("工单不存在");
    }

    @PostMapping("/create")
    public Result<WorkOrder> create(@RequestBody WorkOrderCreateDTO dto) {
        try {
            // 根据当前身份设置来源：商户身份→MERCHANT，商管身份→INTERNAL
            if (dto.getSource() == null || dto.getSource().isEmpty()) {
                dto.setSource(isMerchant() ? "MERCHANT" : "INTERNAL");
            }
            WorkOrder order = workOrderService.createOrder(dto);
            return Result.success(order);
        } catch (Exception e) {
            log.error("移动端创建工单失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/accept")
    public Result<Void> accept(@PathVariable Long id) {
        try {
            workOrderService.acceptOrder(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/process")
    public Result<Void> process(@PathVariable Long id, @RequestBody WorkOrderProcessDTO dto) {
        try {
            workOrderService.addProcessLog(id, dto);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/complete")
    public Result<Void> complete(@PathVariable Long id, @RequestBody(required = false) WorkOrderProcessDTO dto) {
        try {
            workOrderService.completeOrder(id, dto);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/claim")
    public Result<Void> claim(@PathVariable Long id) {
        try {
            workOrderService.claimOrder(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        try {
            workOrderService.cancelOrder(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/transfer")
    public Result<Void> transfer(@PathVariable Long id, @RequestBody WorkOrderAssignDTO dto) {
        try {
            workOrderService.transferOrder(id, dto);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/handlers")
    public Result<List<Map<String, Object>>> getHandlers() {
        try {
            return Result.success(dispatchService.getAvailableHandlers(null));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/force-close")
    public Result<Void> forceClose(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        try {
            String remark = body != null ? body.get("remark") : null;
            workOrderService.forceCloseOrder(id, remark);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 判断当前用户是否是商户身份
     * 优先从请求头 X-Active-Identity 读取前端切换的身份
     */
    private boolean isMerchant() {
        // 从请求头获取前端设置的当前身份
        String activeIdentity = httpRequest.getHeader("X-Active-Identity");
        if (activeIdentity != null && !activeIdentity.isEmpty()) {
            // 前端明确指定了身份
            return "merchant".equalsIgnoreCase(activeIdentity) || "MERCHANT".equalsIgnoreCase(activeIdentity);
        }
        // 兜底：如果请求头没有，检查用户是否关联商户
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            return false;
        }
        // 这里可以查询用户是否关联商户作为兜底
        // 但主要依赖前端传递的 X-Active-Identity
        return false;
    }
}
