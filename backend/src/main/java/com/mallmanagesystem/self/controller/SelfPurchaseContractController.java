package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.entity.SelfPurchaseContractItem;
import com.mallmanagesystem.self.dto.SelfPurchaseContractDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseContractQueryDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseContractTerminateDTO;
import com.mallmanagesystem.self.service.ISelfPurchaseContractService;
import com.mallmanagesystem.self.vo.SelfPurchaseContractVO;
import com.mallmanagesystem.self.vo.SelfPurchaseContractItemVO;
import com.mallmanagesystem.vo.ContractChainVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 自营采购合同管理 Controller
 *
 * @author system
 * @since 2026-05-04
 */
@RestController
@RequestMapping("/self/purchase-contract")
@RequiredArgsConstructor
public class SelfPurchaseContractController {

    private final ISelfPurchaseContractService purchaseContractService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:purchase:contract:create')")
    @Log(module = "采购合同", function = "创建采购合同", description = "创建自营采购合同",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Valid @RequestBody SelfPurchaseContractDTO dto) {
        return purchaseContractService.create(dto);
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('self:purchase:contract:edit')")
    @Log(module = "采购合同", function = "修改采购合同", description = "修改自营采购合同",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@Valid @RequestBody SelfPurchaseContractDTO dto) {
        return purchaseContractService.update(dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:purchase:contract:delete')")
    @Log(module = "采购合同", function = "删除采购合同", description = "删除自营采购合同",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return purchaseContractService.delete(id);
    }

    @GetMapping("/{contractId}/items")
    @PreAuthorize("hasAuthority('self:purchase:contract')")
    public Result<List<SelfPurchaseContractItem>> getItemsByContractId(@PathVariable Long contractId) {
        return Result.success(purchaseContractService.getItemsByContractId(contractId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:purchase:contract')")
    public Result<SelfPurchaseContractVO> detail(@PathVariable Long id) {
        return purchaseContractService.detail(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:purchase:contract')")
    public Result<PageResult<SelfPurchaseContractVO>> page(SelfPurchaseContractQueryDTO dto) {
        return purchaseContractService.page(dto);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('self:purchase:contract:submit')")
    @Log(module = "采购合同", function = "提交审批", description = "提交采购合同审批",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submit(@PathVariable Long id) {
        return purchaseContractService.submit(id);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('self:purchase:contract:edit')")
    @Log(module = "采购合同", function = "取消合同", description = "取消采购合同",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long id) {
        return purchaseContractService.cancel(id);
    }

    @PostMapping("/{id}/withdraw")
    @PreAuthorize("hasAuthority('self:purchase:contract:submit')")
    @Log(module = "采购合同", function = "撤回审批", description = "撤回采购合同审批",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> withdraw(@PathVariable Long id) {
        return purchaseContractService.withdraw(id);
    }

    @GetMapping("/items-by-product")
    public Result<List<SelfPurchaseContractItemVO>> getItemsByProduct(@RequestParam Long productId) {
        return purchaseContractService.getItemsByProduct(productId);
    }

    @PostMapping("/{id}/renew")
    @PreAuthorize("hasAuthority('self:purchase:contract:create')")
    @Log(module = "采购合同", function = "发起续签", description = "基于原合同发起续签",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<SelfPurchaseContractVO> renewContract(@PathVariable Long id) {
        return purchaseContractService.renewContract(id);
    }

    @PostMapping("/{id}/amend")
    @PreAuthorize("hasAuthority('self:purchase:contract:create')")
    @Log(module = "采购合同", function = "发起变更", description = "基于原合同发起变更",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<SelfPurchaseContractVO> amendContract(@PathVariable Long id) {
        return purchaseContractService.amendContract(id);
    }

    @PostMapping("/{id}/terminate")
    @PreAuthorize("hasAuthority('self:purchase:contract:terminate')")
    @Log(module = "采购合同", function = "终止合同", description = "终止采购合同",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> terminateContract(@PathVariable Long id,
                                           @Valid @RequestBody SelfPurchaseContractTerminateDTO dto) {
        return purchaseContractService.terminateContract(id, dto);
    }

    @GetMapping("/chain/{contractId}")
    @PreAuthorize("hasAuthority('self:purchase:contract')")
    public Result<ContractChainVO> getContractChain(@PathVariable Long contractId) {
        return purchaseContractService.getContractChain(contractId);
    }

    @GetMapping("/active-list")
    @PreAuthorize("hasAnyAuthority('self:purchase:contract','merchant:product:list','merchant:product:add')")
    public Result<List<SelfPurchaseContractVO>> getActiveContracts() {
        return purchaseContractService.getActiveContracts();
    }
}
