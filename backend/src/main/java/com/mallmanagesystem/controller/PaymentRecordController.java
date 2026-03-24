package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.PaymentRecordAuditDTO;
import com.mallmanagesystem.dto.PaymentRecordSubmitDTO;
import com.mallmanagesystem.entity.PaymentRecord;
import com.mallmanagesystem.entity.PaymentRecordBill;
import com.mallmanagesystem.service.IPaymentRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 收款记录控制器
 */
@RestController
@RequestMapping("/payment/record")
@RequiredArgsConstructor
public class PaymentRecordController {

    private final IPaymentRecordService paymentRecordService;

    /**
     * 提交收款登记
     */
    @PostMapping("/submit")
    @PreAuthorize("hasAuthority('payment:register:add')")
    @Log(module = "收款登记", function = "提交收款登记", description = "提交收款登记（待审核）",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<PaymentRecord> submit(@RequestBody PaymentRecordSubmitDTO dto) {
        return Result.success(paymentRecordService.submit(dto));
    }

    /**
     * 更新收款登记（仅限待审核和已驳回状态）
     */
    @PutMapping("/update/{id}")
    @PreAuthorize("hasAuthority('payment:register:edit')")
    @Log(module = "收款登记", function = "更新收款登记", description = "更新收款登记",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<PaymentRecord> update(@PathVariable Long id, @RequestBody PaymentRecordSubmitDTO dto) {
        return Result.success(paymentRecordService.update(id, dto));
    }

    /**
     * 审核通过
     */
    @PutMapping("/confirm/{id}")
    @PreAuthorize("hasAuthority('payment:register:audit')")
    @Log(module = "收款登记", function = "审核通过", description = "审核通过收款登记",
         businessType = Log.BusinessType.UPDATE, operationType = "AUDIT")
    public Result<PaymentRecord> confirm(@PathVariable Long id, @RequestBody(required = false) PaymentRecordAuditDTO dto) {
        if (dto == null) {
            dto = new PaymentRecordAuditDTO();
        }
        dto.setRecordId(id);
        return Result.success(paymentRecordService.confirm(dto));
    }

    /**
     * 审核驳回
     */
    @PutMapping("/reject/{id}")
    @PreAuthorize("hasAuthority('payment:register:audit')")
    @Log(module = "收款登记", function = "审核驳回", description = "审核驳回收款登记",
         businessType = Log.BusinessType.UPDATE, operationType = "AUDIT")
    public Result<PaymentRecord> reject(@PathVariable Long id, @RequestBody PaymentRecordAuditDTO dto) {
        dto.setRecordId(id);
        return Result.success(paymentRecordService.reject(dto));
    }

    /**
     * 分页查询
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('payment:register:list')")
    public Result<Page<PaymentRecord>> getPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long merchantId,
            @RequestParam(required = false) String periodMonth,
            @RequestParam(required = false) String dateStart,
            @RequestParam(required = false) String dateEnd) {
        Page<PaymentRecord> pageParam = new Page<>(page, size);
        return Result.success(paymentRecordService.getPage(pageParam, status, merchantId, periodMonth, dateStart, dateEnd));
    }

    /**
     * 获取详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('payment:register:list')")
    public Result<PaymentRecord> getDetail(@PathVariable Long id) {
        return Result.success(paymentRecordService.getDetail(id));
    }

    /**
     * 获取收款记录关联的账单列表
     */
    @GetMapping("/{id}/bills")
    @PreAuthorize("hasAuthority('payment:register:list')")
    public Result<List<PaymentRecordBill>> getBills(@PathVariable Long id) {
        return Result.success(paymentRecordService.getBillsByRecordId(id));
    }

    /**
     * 删除收款记录（仅限待审核和已驳回状态）
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('payment:register:delete')")
    @Log(module = "收款登记", function = "删除收款记录", description = "删除收款记录",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        paymentRecordService.delete(id);
        return Result.success();
    }
}
