package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.ContractAmendment;
import com.mallmanagesystem.service.IContractAmendmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 合同变更Controller
 */
@Slf4j
@RestController
@RequestMapping("/merchant/contract/amendment")
@RequiredArgsConstructor
public class ContractAmendmentController {

    private final IContractAmendmentService contractAmendmentService;

    /**
     * 创建变更申请
     */
    @PostMapping("/create/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contract:edit')")
    @Log(module = "合同变更", function = "创建变更申请", description = "创建合同变更申请",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<ContractAmendment> createAmendment(@PathVariable @NotNull Long contractId) {
        try {
            ContractAmendment amendment = contractAmendmentService.createAmendment(contractId);
            return Result.success(amendment);
        } catch (Exception e) {
            log.error("创建变更申请失败, contractId={}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 修改变更申请
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('merchant:contract:edit')")
    @Log(module = "合同变更", function = "修改变更申请", description = "修改合同变更申请",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> updateAmendment(@RequestBody ContractAmendment amendment) {
        try {
            boolean result = contractAmendmentService.updateAmendment(amendment);
            return result ? Result.success() : Result.error("修改变更申请失败");
        } catch (Exception e) {
            log.error("修改变更申请失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取变更详情
     */
    @GetMapping("/{amendmentId}")
    @PreAuthorize("hasAuthority('merchant:contract:query')")
    public Result<ContractAmendment> getAmendmentDetail(@PathVariable @NotNull Long amendmentId) {
        try {
            ContractAmendment amendment = contractAmendmentService.getAmendmentDetail(amendmentId);
            return Result.success(amendment);
        } catch (Exception e) {
            log.error("获取变更详情失败, id={}", amendmentId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 合同的变更记录列表
     */
    @GetMapping("/list/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contract:query')")
    public Result<List<ContractAmendment>> getAmendmentList(@PathVariable @NotNull Long contractId) {
        try {
            List<ContractAmendment> list = contractAmendmentService.getAmendmentList(contractId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询变更列表失败, contractId={}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 提交变更审批
     */
    @PostMapping("/submit/{amendmentId}")
    @PreAuthorize("hasAuthority('merchant:contract:status')")
    @Log(module = "合同变更", function = "提交变更审批", description = "提交变更申请进行审批",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submitAmendment(@PathVariable @NotNull Long amendmentId) {
        try {
            boolean result = contractAmendmentService.submitAmendment(amendmentId);
            return result ? Result.success() : Result.error("提交失败");
        } catch (Exception e) {
            log.error("提交变更审批失败, id={}", amendmentId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除变更草稿
     */
    @DeleteMapping("/{amendmentId}")
    @PreAuthorize("hasAuthority('merchant:contract:delete')")
    @Log(module = "合同变更", function = "删除变更申请", description = "删除变更草稿",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> deleteAmendment(@PathVariable @NotNull Long amendmentId) {
        try {
            boolean result = contractAmendmentService.deleteAmendment(amendmentId);
            return result ? Result.success() : Result.error("删除失败");
        } catch (Exception e) {
            log.error("删除变更申请失败, id={}", amendmentId, e);
            return Result.error(e.getMessage());
        }
    }
}
