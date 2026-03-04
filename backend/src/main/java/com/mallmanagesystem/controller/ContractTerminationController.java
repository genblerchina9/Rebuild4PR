package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.ContractTerminationDTO;
import com.mallmanagesystem.service.IContractTerminationService;
import com.mallmanagesystem.vo.ContractTerminationVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 合同退场Controller
 */
@Slf4j
@RestController
@RequestMapping("/contract/termination")
@RequiredArgsConstructor
@Validated
public class ContractTerminationController {

    private final IContractTerminationService terminationService;

    /**
     * 按状态统计退场记录数
     */
    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('merchant:termination:query')")
    public Result<Map<String, Long>> getStatistics() {
        try {
            Map<String, Long> statistics = terminationService.getStatistics();
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("查询退场统计失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 分页查询退场列表
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('merchant:termination:query')")
    public Result<PageResult<ContractTerminationVO>> getPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        try {
            PageResult<ContractTerminationVO> pageResult =
                    terminationService.getTerminationPage(page, size, keyword, status);
            return Result.success(pageResult);
        } catch (Exception e) {
            log.error("查询退场分页失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 退场详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:termination:query')")
    public Result<ContractTerminationVO> getDetail(@PathVariable @NotNull Long id) {
        try {
            ContractTerminationVO detail = terminationService.getTerminationDetail(id);
            return Result.success(detail);
        } catch (Exception e) {
            log.error("查询退场详情失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建退场申请（DRAFT）
     */
    @PostMapping
    @PreAuthorize("hasAuthority('merchant:termination:add')")
    @Log(module = "合同退场", function = "创建退场申请", description = "创建合同退场申请",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<ContractTerminationVO> create(@RequestBody @Valid ContractTerminationDTO dto) {
        try {
            ContractTerminationVO result = terminationService.createTermination(dto);
            return Result.success(result);
        } catch (Exception e) {
            log.error("创建退场申请失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 编辑退场（仅DRAFT）
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:termination:edit')")
    @Log(module = "合同退场", function = "编辑退场申请", description = "编辑合同退场申请",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<ContractTerminationVO> update(@PathVariable @NotNull Long id,
                                                 @RequestBody @Valid ContractTerminationDTO dto) {
        try {
            ContractTerminationVO result = terminationService.updateTermination(id, dto);
            return Result.success(result);
        } catch (Exception e) {
            log.error("编辑退场申请失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除退场（仅DRAFT）
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:termination:delete')")
    @Log(module = "合同退场", function = "删除退场申请", description = "删除合同退场申请",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        try {
            terminationService.deleteTermination(id);
            return Result.success();
        } catch (Exception e) {
            log.error("删除退场申请失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 提交退场审批
     */
    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('merchant:termination:submit')")
    @Log(module = "合同退场", function = "提交退场审批", description = "提交合同退场审批",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submit(@PathVariable @NotNull Long id) {
        try {
            terminationService.submitForApproval(id);
            return Result.success();
        } catch (Exception e) {
            log.error("提交退场审批失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取/重算费用结算明细
     */
    @GetMapping("/{id}/settlement")
    @PreAuthorize("hasAuthority('merchant:termination:query')")
    public Result<Map<String, Object>> getSettlement(@PathVariable @NotNull Long id) {
        try {
            Map<String, Object> settlement = terminationService.calculateSettlement(id);
            return Result.success(settlement);
        } catch (Exception e) {
            log.error("获取费用结算失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 按合同查退场记录
     */
    @GetMapping("/by-contract/{contractId}")
    @PreAuthorize("hasAuthority('merchant:termination:query')")
    public Result<List<ContractTerminationVO>> getByContract(@PathVariable @NotNull Long contractId) {
        try {
            List<ContractTerminationVO> list = terminationService.getByContractId(contractId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("按合同查退场记录失败, contractId={}", contractId, e);
            return Result.error(e.getMessage());
        }
    }
}
