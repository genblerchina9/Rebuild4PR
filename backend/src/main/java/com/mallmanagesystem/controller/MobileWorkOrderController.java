package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.WorkOrderCreateDTO;
import com.mallmanagesystem.dto.WorkOrderProcessDTO;
import com.mallmanagesystem.entity.WorkOrder;
import com.mallmanagesystem.service.IWorkOrderService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.WorkOrderVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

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

    @GetMapping("/my-todo")
    public Result<PageResult<WorkOrder>> myTodo(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(workOrderService.getPage(page, size,
                null, null, null, null, null, null, userId, null));
    }

    @GetMapping("/my-created")
    public Result<PageResult<WorkOrder>> myCreated(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(workOrderService.getPage(page, size,
                null, null, null, null, null, null, null, userId));
    }

    @GetMapping("/pool")
    public Result<PageResult<WorkOrder>> pool(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.success(workOrderService.getPage(page, size,
                null, "POOL", null, null, null, null, null, null));
    }

    @GetMapping("/{id}")
    public Result<WorkOrderVO> getDetail(@PathVariable Long id) {
        WorkOrderVO vo = workOrderService.getDetail(id);
        return vo != null ? Result.success(vo) : Result.error("工单不存在");
    }

    @PostMapping("/create")
    public Result<WorkOrder> create(@RequestBody WorkOrderCreateDTO dto) {
        try {
            dto.setSource("MERCHANT");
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
}
