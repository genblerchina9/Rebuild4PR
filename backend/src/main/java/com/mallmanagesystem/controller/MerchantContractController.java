package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.service.IMerchantContractService;
import com.mallmanagesystem.vo.ContractDetailVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;

/**
 * 招商合同Controller
 *
 * @author system
 * @since 2026-02-09
 */
@Slf4j
@RestController
@RequestMapping("/merchant/contract")
@RequiredArgsConstructor
@Validated
public class MerchantContractController {

    private final IMerchantContractService merchantContractService;

    /**
     * 分页查询合同列表
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('merchant:contract:list')")
    public Result<PageResult<ContractDetailVO>> getContractPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String contractStatus,
            @RequestParam(required = false) Long merchantId) {
        try {
            PageResult<ContractDetailVO> pageResult =
                    merchantContractService.getContractPage(page, size, keyword, contractStatus, merchantId);
            return Result.success(pageResult);
        } catch (Exception e) {
            log.error("查询合同分页失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取合同详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:contract:query')")
    public Result<ContractDetailVO> getContractDetail(@PathVariable @NotNull Long id) {
        try {
            ContractDetailVO detail = merchantContractService.getContractDetail(id);
            return Result.success(detail);
        } catch (Exception e) {
            log.error("查询合同详情失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建合同
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('merchant:contract:add')")
    public Result<Void> createContract(@RequestBody MerchantContract contract) {
        try {
            boolean result = merchantContractService.createContract(contract);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建合同失败");
            }
        } catch (Exception e) {
            log.error("创建合同失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新合同
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('merchant:contract:edit')")
    public Result<Void> updateContract(@RequestBody MerchantContract contract) {
        try {
            boolean result = merchantContractService.updateContract(contract);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新合同失败");
            }
        } catch (Exception e) {
            log.error("更新合同失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除合同
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:contract:delete')")
    public Result<Void> deleteContract(@PathVariable @NotNull Long id) {
        try {
            boolean result = merchantContractService.deleteContract(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除合同失败");
            }
        } catch (Exception e) {
            log.error("删除合同失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新合同状态
     */
    @PutMapping("/{id}/status/{contractStatus}")
    @PreAuthorize("hasAuthority('merchant:contract:status')")
    public Result<Void> updateContractStatus(
            @PathVariable @NotNull Long id,
            @PathVariable String contractStatus) {
        try {
            boolean result = merchantContractService.updateContractStatus(id, contractStatus);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新合同状态失败");
            }
        } catch (Exception e) {
            log.error("更新合同状态失败, id={}, status={}", id, contractStatus, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 从意向结转创建合同（核心接口）
     */
    @PostMapping("/from-intention/{intentionId}")
    @PreAuthorize("hasAuthority('merchant:contract:add')")
    public Result<ContractDetailVO> createFromIntention(@PathVariable @NotNull Long intentionId) {
        try {
            ContractDetailVO detail = merchantContractService.createFromIntention(intentionId);
            return Result.success(detail);
        } catch (Exception e) {
            log.error("从意向结转创建合同失败, intentionId={}", intentionId, e);
            return Result.error(e.getMessage());
        }
    }
}
