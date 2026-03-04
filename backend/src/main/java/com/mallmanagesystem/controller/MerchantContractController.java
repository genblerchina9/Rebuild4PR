package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.ContractHistory;
import com.mallmanagesystem.service.IContractHistoryService;
import com.mallmanagesystem.service.IMerchantContractService;
import com.mallmanagesystem.vo.ContractChainVO;
import com.mallmanagesystem.vo.ContractCompareVO;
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
    private final IContractHistoryService contractHistoryService;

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
            @RequestParam(required = false) Long merchantId,
            @RequestParam(required = false) Long assetId,
            @RequestParam(required = false) String contractType) {
        try {
            PageResult<ContractDetailVO> pageResult =
                    merchantContractService.getContractPage(page, size, keyword, contractStatus, merchantId, assetId, contractType);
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
    @Log(module = "招商合同", function = "创建合同", description = "创建招商合同", businessType = Log.BusinessType.INSERT, operationType = "ADD")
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
    @Log(module = "招商合同", function = "修改合同", description = "修改招商合同", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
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
    @Log(module = "招商合同", function = "删除合同", description = "删除招商合同", businessType = Log.BusinessType.DELETE, operationType = "DELETE")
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
    @Log(module = "招商合同", function = "变更合同状态", description = "变更合同状态", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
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
     * 查询所有生效合同列表（开业筹备选铺位用）
     */
    @GetMapping("/active-list")
    @PreAuthorize("hasAnyAuthority('merchant:contract:list','operation:renovation:list','operation:renovation:add','operation:sales:list','merchant:product:list','merchant:product:add')")
    public Result<java.util.List<ContractDetailVO>> getActiveContracts(
            @RequestParam(required = false) String keyword) {
        try {
            java.util.List<ContractDetailVO> list = merchantContractService.getActiveContracts(keyword);
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询生效合同列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 根据铺位ID查询生效合同（开业筹备用）
     */
    @GetMapping("/by-asset/{assetId}")
    @PreAuthorize("hasAnyAuthority('merchant:contract:query','operation:renovation:list','operation:renovation:add')")
    public Result<ContractDetailVO> getActiveContractByAssetId(@PathVariable @NotNull Long assetId) {
        try {
            ContractDetailVO detail = merchantContractService.getActiveContractByAssetId(assetId);
            return Result.success(detail);
        } catch (Exception e) {
            log.error("根据铺位查询生效合同失败, assetId={}", assetId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 从意向结转创建合同（核心接口）
     */
    @PostMapping("/from-intention/{intentionId}")
    @PreAuthorize("hasAuthority('merchant:contract:add')")
    @Log(module = "招商合同", function = "意向结转合同", description = "从意向结转创建合同", businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<ContractDetailVO> createFromIntention(@PathVariable @NotNull Long intentionId) {
        try {
            ContractDetailVO detail = merchantContractService.createFromIntention(intentionId);
            return Result.success(detail);
        } catch (Exception e) {
            log.error("从意向结转创建合同失败, intentionId={}", intentionId, e);
            return Result.error(e.getMessage());
        }
    }

    // ==================== 续签相关 ====================

    /**
     * 发起续签（创建续签合同草稿）
     */
    @PostMapping("/renew/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contract:add')")
    @Log(module = "招商合同", function = "发起续签", description = "基于原合同发起续签",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<ContractDetailVO> renewContract(@PathVariable @NotNull Long contractId) {
        try {
            ContractDetailVO detail = merchantContractService.renewContract(contractId);
            return Result.success(detail);
        } catch (Exception e) {
            log.error("发起续签失败, contractId={}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取续签对比数据
     */
    @GetMapping("/renewal-compare/{newId}")
    @PreAuthorize("hasAuthority('merchant:contract:query')")
    public Result<ContractCompareVO> getRenewalCompare(@PathVariable @NotNull Long newId) {
        try {
            ContractCompareVO compare = merchantContractService.getRenewalCompare(newId);
            return Result.success(compare);
        } catch (Exception e) {
            log.error("获取续签对比失败, newId={}", newId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 查询合同链路
     */
    @GetMapping("/chain/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contract:query')")
    public Result<ContractChainVO> getContractChain(@PathVariable @NotNull Long contractId) {
        try {
            ContractChainVO chain = merchantContractService.getContractChain(contractId);
            return Result.success(chain);
        } catch (Exception e) {
            log.error("查询合同链路失败, contractId={}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 历史快照详情
     */
    @GetMapping("/history/detail/{historyId}")
    @PreAuthorize("hasAuthority('merchant:contract:query')")
    public Result<ContractHistory> getHistoryDetail(@PathVariable @NotNull Long historyId) {
        try {
            ContractHistory history = contractHistoryService.getHistoryDetail(historyId);
            return Result.success(history);
        } catch (Exception e) {
            log.error("获取历史快照失败, historyId={}", historyId, e);
            return Result.error(e.getMessage());
        }
    }

}
