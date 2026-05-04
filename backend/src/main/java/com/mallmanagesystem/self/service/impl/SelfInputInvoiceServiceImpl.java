package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.self.dto.SelfInputInvoiceDTO;
import com.mallmanagesystem.self.dto.SelfInputInvoiceQueryDTO;
import com.mallmanagesystem.self.entity.SelfInputInvoice;
import com.mallmanagesystem.self.mapper.SelfInputInvoiceMapper;
import com.mallmanagesystem.self.service.ISelfInputInvoiceService;
import com.mallmanagesystem.self.vo.SelfInputInvoiceVO;
import com.mallmanagesystem.voucher.core.model.VoucherDraftParams;
import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SelfInputInvoiceServiceImpl extends ServiceImpl<SelfInputInvoiceMapper, SelfInputInvoice>
        implements ISelfInputInvoiceService {

    private final BillMapper billMapper;
    private final VoucherDraftHelper voucherDraftHelper;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final Map<String, String> CATEGORY_LABELS = new HashMap<String, String>();
    private static final Map<String, String> STATUS_LABELS = new HashMap<String, String>();
    static {
        CATEGORY_LABELS.put("ORDINARY", "普票");
        CATEGORY_LABELS.put("SPECIAL", "专票");
        STATUS_LABELS.put("DRAFT", "待核验");
        STATUS_LABELS.put("VERIFIED", "已核验");
        STATUS_LABELS.put("CANCELLED", "已作废");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfInputInvoiceDTO dto) {
        log.info("Creating self input invoice: invoiceNo={}", dto.getInvoiceNo());

        if (dto.getInvoiceNo() == null || dto.getInvoiceNo().trim().isEmpty()) {
            return Result.error("发票号码不能为空");
        }

        // 检查发票号唯一性
        LambdaQueryWrapper<SelfInputInvoice> dupWrapper = new LambdaQueryWrapper<>();
        dupWrapper.eq(SelfInputInvoice::getInvoiceNo, dto.getInvoiceNo());
        if (baseMapper.selectCount(dupWrapper) > 0) {
            return Result.error("发票号码已存在: " + dto.getInvoiceNo());
        }

        SelfInputInvoice invoice = new SelfInputInvoice();
        BeanUtils.copyProperties(dto, invoice);
        invoice.setStatus("DRAFT");

        if (dto.getInvoiceDate() != null && !dto.getInvoiceDate().trim().isEmpty()) {
            invoice.setInvoiceDate(LocalDate.parse(dto.getInvoiceDate(), DATE_FMT));
        }

        baseMapper.insert(invoice);

        log.info("Created self input invoice: id={}, invoiceNo={}", invoice.getId(), invoice.getInvoiceNo());
        return Result.success(invoice.getId());
    }

    @Override
    public Result<SelfInputInvoiceVO> detail(Long id) {
        SelfInputInvoice invoice = baseMapper.selectById(id);
        if (invoice == null) {
            return Result.error("发票不存在");
        }
        return Result.success(convertToVO(invoice));
    }

    @Override
    public Result<PageResult<SelfInputInvoiceVO>> page(SelfInputInvoiceQueryDTO dto) {
        LambdaQueryWrapper<SelfInputInvoice> wrapper = new LambdaQueryWrapper<>();

        if (dto.getKeyword() != null && !dto.getKeyword().trim().isEmpty()) {
            wrapper.and(w -> w.like(SelfInputInvoice::getInvoiceNo, dto.getKeyword())
                    .or().like(SelfInputInvoice::getSupplierName, dto.getKeyword()));
        }
        if (dto.getSupplierId() != null) {
            wrapper.eq(SelfInputInvoice::getSupplierId, dto.getSupplierId());
        }
        if (dto.getStatus() != null && !dto.getStatus().trim().isEmpty()) {
            wrapper.eq(SelfInputInvoice::getStatus, dto.getStatus());
        }
        if (dto.getStartDate() != null && !dto.getStartDate().trim().isEmpty()) {
            wrapper.ge(SelfInputInvoice::getInvoiceDate, LocalDate.parse(dto.getStartDate(), DATE_FMT));
        }
        if (dto.getEndDate() != null && !dto.getEndDate().trim().isEmpty()) {
            wrapper.le(SelfInputInvoice::getInvoiceDate, LocalDate.parse(dto.getEndDate(), DATE_FMT));
        }
        wrapper.orderByDesc(SelfInputInvoice::getCreateTime);

        Page<SelfInputInvoice> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        Page<SelfInputInvoice> result = baseMapper.selectPage(page, wrapper);

        java.util.List<SelfInputInvoiceVO> vos = new ArrayList<SelfInputInvoiceVO>();
        for (SelfInputInvoice inv : result.getRecords()) {
            vos.add(convertToVO(inv));
        }

        return Result.success(new PageResult<SelfInputInvoiceVO>(
                vos, result.getTotal(), result.getSize(), result.getCurrent()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<SelfInputInvoiceVO> verify(Long id) {
        log.info("Verifying self input invoice: id={}", id);

        SelfInputInvoice invoice = baseMapper.selectById(id);
        if (invoice == null) {
            return Result.error("发票不存在");
        }
        if (!"DRAFT".equals(invoice.getStatus())) {
            return Result.error("只能核验待核验状态的发票");
        }

        // 与应付账单金额比对
        String verifyResult = "MATCH";
        String comment = "";
        BigDecimal difference = BigDecimal.ZERO;

        if (invoice.getBillId() != null) {
            Bill bill = billMapper.selectById(invoice.getBillId());
            if (bill != null && bill.getGrossAmount() != null) {
                difference = invoice.getGrossAmount().subtract(bill.getGrossAmount());
                if (difference.compareTo(BigDecimal.ZERO) != 0) {
                    verifyResult = "MISMATCH";
                    comment = "发票金额" + invoice.getGrossAmount() + "与账单金额" + bill.getGrossAmount() + "不一致，差额" + difference;
                }
            }
        } else {
            verifyResult = "MISMATCH";
            comment = "未关联应付账单";
        }

        invoice.setStatus("VERIFIED");
        invoice.setVerifyResult(verifyResult);
        invoice.setVerifyComment(comment);
        invoice.setVerifiedTime(LocalDateTime.now());
        baseMapper.updateById(invoice);

        // 推送凭证草稿
        voucherDraftHelper.pushDraft(VoucherEventType.INPUT_INVOICE_RECEIVED,
                VoucherDraftParams.builder()
                        .bizId(id)
                        .bizNo(invoice.getInvoiceNo())
                        .amount(invoice.getGrossAmount())
                        .build());

        log.info("Verified self input invoice: id={}, result={}", id, verifyResult);
        return Result.success(convertToVO(invoice));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> cancel(Long id) {
        SelfInputInvoice invoice = baseMapper.selectById(id);
        if (invoice == null) {
            return Result.error("发票不存在");
        }
        if ("CANCELLED".equals(invoice.getStatus())) {
            return Result.error("发票已作废");
        }
        invoice.setStatus("CANCELLED");
        baseMapper.updateById(invoice);

        log.info("Cancelled self input invoice: id={}", id);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        SelfInputInvoice invoice = baseMapper.selectById(id);
        if (invoice == null) {
            return Result.error("发票不存在");
        }
        if (!"DRAFT".equals(invoice.getStatus())) {
            return Result.error("只能删除待核验状态的发票");
        }
        baseMapper.deleteById(id);

        log.info("Deleted self input invoice: id={}", id);
        return Result.success();
    }

    private SelfInputInvoiceVO convertToVO(SelfInputInvoice invoice) {
        SelfInputInvoiceVO vo = new SelfInputInvoiceVO();
        BeanUtils.copyProperties(invoice, vo);
        vo.setInvoiceCategoryLabel(CATEGORY_LABELS.get(invoice.getInvoiceCategory()));
        vo.setStatusLabel(STATUS_LABELS.get(invoice.getStatus()));
        if (invoice.getInvoiceDate() != null) {
            vo.setInvoiceDate(invoice.getInvoiceDate().format(DATE_FMT));
        }
        if (invoice.getVerifiedTime() != null) {
            vo.setVerifiedTime(invoice.getVerifiedTime().format(DATETIME_FMT));
        }
        if (invoice.getCreateTime() != null) {
            vo.setCreateTime(invoice.getCreateTime().format(DATETIME_FMT));
        }
        return vo;
    }
}
