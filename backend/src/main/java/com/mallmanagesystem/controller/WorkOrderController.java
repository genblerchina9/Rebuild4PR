package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.WorkOrderAssignDTO;
import com.mallmanagesystem.dto.WorkOrderCreateDTO;
import com.mallmanagesystem.dto.WorkOrderProcessDTO;
import com.mallmanagesystem.dto.WorkOrderVerifyDTO;
import com.mallmanagesystem.entity.WorkOrder;
import com.mallmanagesystem.mapper.MerchantContractMapper;
import com.mallmanagesystem.service.IDispatchService;
import com.mallmanagesystem.service.IWorkOrderService;
import com.mallmanagesystem.vo.ContractDetailVO;
import com.mallmanagesystem.vo.WorkOrderStatisticsVO;
import com.mallmanagesystem.vo.WorkOrderVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 工单管理 Controller
 *
 * @author system
 * @since 2026-03-03
 */
@Slf4j
@RestController
@RequestMapping("/wo")
@RequiredArgsConstructor
public class WorkOrderController {

    private final IWorkOrderService workOrderService;
    private final IDispatchService dispatchService;
    private final MerchantContractMapper merchantContractMapper;

    // ==================== 查询 ====================

    @GetMapping("/shops/active")
    public Result<List<Map<String, Object>>> getActiveShops(
            @RequestParam(required = false) String keyword) {
        List<ContractDetailVO> contracts = merchantContractMapper.selectActiveContractsByKeyword(keyword, "");
        // 转换为简化的铺位选项列表
        List<Map<String, Object>> options = contracts.stream()
                .map(c -> {
                    Map<String, Object> item = new java.util.HashMap<>();
                    item.put("assetId", c.getAssetId());
                    item.put("shopName", c.getAssetName());
                    item.put("merchantId", c.getMerchantId());
                    item.put("merchantName", c.getMerchantName());
                    item.put("contractNo", c.getContractNo());
                    item.put("label", c.getAssetName() + " - " + c.getMerchantName() + " (" + c.getContractNo() + ")");
                    return item;
                })
                .collect(Collectors.toList());
        return Result.success(options);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('wo:list')")
    public Result<PageResult<WorkOrder>> getPage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String orderType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) Long assignedTo,
            @RequestParam(required = false) Long creatorId) {
        PageResult<WorkOrder> result = workOrderService.getPage(page, size,
                orderType, status, priority, keyword, startTime, endTime, assignedTo, creatorId);
        return Result.success(result);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('wo:query')")
    public Result<WorkOrderVO> getDetail(@PathVariable Long id) {
        WorkOrderVO vo = workOrderService.getDetail(id);
        if (vo == null) {
            return Result.error("工单不存在");
        }
        return Result.success(vo);
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('wo:list')")
    public Result<WorkOrderStatisticsVO> getStatistics() {
        return Result.success(workOrderService.getStatistics());
    }

    @GetMapping("/handlers")
    @PreAuthorize("hasAuthority('wo:assign')")
    public Result<List<Map<String, Object>>> getHandlers(
            @RequestParam(required = false) Long deptId) {
        return Result.success(dispatchService.getAvailableHandlers(deptId));
    }

    // ==================== 创建/编辑/删除 ====================

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('wo:add')")
    @Log(module = "工单管理", function = "创建工单", description = "创建工单",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<WorkOrder> create(@RequestBody WorkOrderCreateDTO dto) {
        try {
            WorkOrder order = workOrderService.createOrder(dto);
            return Result.success(order);
        } catch (Exception e) {
            log.error("创建工单失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update/{id}")
    @PreAuthorize("hasAuthority('wo:edit')")
    @Log(module = "工单管理", function = "编辑工单", description = "编辑工单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@PathVariable Long id, @RequestBody WorkOrderCreateDTO dto) {
        try {
            workOrderService.updateOrder(id, dto);
            return Result.success();
        } catch (Exception e) {
            log.error("编辑工单失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('wo:delete')")
    @Log(module = "工单管理", function = "删除工单", description = "删除工单",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            workOrderService.deleteOrder(id);
            return Result.success();
        } catch (Exception e) {
            log.error("删除工单失败", e);
            return Result.error(e.getMessage());
        }
    }

    // ==================== 派单 ====================

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAuthority('wo:assign')")
    @Log(module = "工单管理", function = "手动派单", description = "手动派单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> assign(@PathVariable Long id, @RequestBody WorkOrderAssignDTO dto) {
        try {
            workOrderService.assignOrder(id, dto);
            return Result.success();
        } catch (Exception e) {
            log.error("手动派单失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/auto-assign")
    @PreAuthorize("hasAuthority('wo:assign')")
    @Log(module = "工单管理", function = "自动派单", description = "自动派单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> autoAssign(@PathVariable Long id) {
        try {
            workOrderService.autoAssignOrder(id);
            return Result.success();
        } catch (Exception e) {
            log.error("自动派单失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/pool")
    @PreAuthorize("hasAuthority('wo:assign')")
    @Log(module = "工单管理", function = "放入抢单池", description = "放入抢单池",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> putToPool(@PathVariable Long id) {
        try {
            workOrderService.putToPool(id);
            return Result.success();
        } catch (Exception e) {
            log.error("放入抢单池失败", e);
            return Result.error(e.getMessage());
        }
    }

    // ==================== 处理 ====================

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasAuthority('wo:process')")
    @Log(module = "工单管理", function = "接单", description = "接单处理",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> accept(@PathVariable Long id) {
        try {
            workOrderService.acceptOrder(id);
            return Result.success();
        } catch (Exception e) {
            log.error("接单失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/process")
    @PreAuthorize("hasAuthority('wo:process')")
    @Log(module = "工单管理", function = "添加处理记录", description = "添加处理记录",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> addProcessLog(@PathVariable Long id, @RequestBody WorkOrderProcessDTO dto) {
        try {
            workOrderService.addProcessLog(id, dto);
            return Result.success();
        } catch (Exception e) {
            log.error("添加处理记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('wo:process')")
    @Log(module = "工单管理", function = "完成处理", description = "完成处理",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> complete(@PathVariable Long id, @RequestBody(required = false) WorkOrderProcessDTO dto) {
        try {
            workOrderService.completeOrder(id, dto);
            return Result.success();
        } catch (Exception e) {
            log.error("完成处理失败", e);
            return Result.error(e.getMessage());
        }
    }

    // ==================== 验收/关闭 ====================

    @PostMapping("/{id}/verify")
    @PreAuthorize("hasAuthority('wo:verify')")
    @Log(module = "工单管理", function = "验收工单", description = "验收工单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> verify(@PathVariable Long id, @RequestBody WorkOrderVerifyDTO dto) {
        try {
            workOrderService.verifyOrder(id, dto);
            return Result.success();
        } catch (Exception e) {
            log.error("验收工单失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAuthority('wo:close')")
    @Log(module = "工单管理", function = "关闭工单", description = "关闭归档",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> close(@PathVariable Long id) {
        try {
            workOrderService.closeOrder(id);
            return Result.success();
        } catch (Exception e) {
            log.error("关闭工单失败", e);
            return Result.error(e.getMessage());
        }
    }

    // ==================== 其他操作 ====================

    @PostMapping("/{id}/transfer")
    @PreAuthorize("hasAuthority('wo:assign')")
    @Log(module = "工单管理", function = "转单", description = "转单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> transfer(@PathVariable Long id, @RequestBody WorkOrderAssignDTO dto) {
        try {
            workOrderService.transferOrder(id, dto);
            return Result.success();
        } catch (Exception e) {
            log.error("转单失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/suspend")
    @PreAuthorize("hasAuthority('wo:process')")
    @Log(module = "工单管理", function = "挂起工单", description = "挂起工单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> suspend(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        try {
            String remark = body != null ? body.get("remark") : null;
            workOrderService.suspendOrder(id, remark);
            return Result.success();
        } catch (Exception e) {
            log.error("挂起工单失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/resume")
    @PreAuthorize("hasAuthority('wo:process')")
    @Log(module = "工单管理", function = "恢复工单", description = "恢复工单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> resume(@PathVariable Long id) {
        try {
            workOrderService.resumeOrder(id);
            return Result.success();
        } catch (Exception e) {
            log.error("恢复工单失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/urge")
    @PreAuthorize("hasAuthority('wo:urge')")
    @Log(module = "工单管理", function = "催办", description = "催办工单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> urge(@PathVariable Long id) {
        try {
            workOrderService.urgeOrder(id);
            return Result.success();
        } catch (Exception e) {
            log.error("催办失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/claim")
    @PreAuthorize("hasAuthority('wo:process')")
    @Log(module = "工单管理", function = "认领工单", description = "认领工单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> claim(@PathVariable Long id) {
        try {
            workOrderService.claimOrder(id);
            return Result.success();
        } catch (Exception e) {
            log.error("认领工单失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/submit-approval")
    @PreAuthorize("hasAuthority('wo:approve')")
    @Log(module = "工单管理", function = "提交审批", description = "提交审批",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submitApproval(@PathVariable Long id) {
        try {
            workOrderService.submitForApproval(id);
            return Result.success();
        } catch (Exception e) {
            log.error("提交审批失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/cancel")
    @Log(module = "工单管理", function = "撤回工单", description = "创建者撤回工单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long id) {
        try {
            workOrderService.cancelOrder(id);
            return Result.success();
        } catch (Exception e) {
            log.error("撤回工单失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/force-close")
    @PreAuthorize("hasAuthority('wo:close')")
    @Log(module = "工单管理", function = "强制关闭", description = "强制关闭工单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> forceClose(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        try {
            String remark = body != null ? body.get("remark") : null;
            workOrderService.forceCloseOrder(id, remark);
            return Result.success();
        } catch (Exception e) {
            log.error("强制关闭工单失败", e);
            return Result.error(e.getMessage());
        }
    }
}
