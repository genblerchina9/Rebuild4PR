package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.InputInvoiceCreateDTO;
import com.mallmanagesystem.dto.InputInvoiceDiscrepancyDTO;
import com.mallmanagesystem.dto.InputInvoiceQueryDTO;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.entity.InputInvoice;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.mapper.InputInvoiceMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IInputInvoiceService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.InputInvoiceVO;
import com.mallmanagesystem.vo.InvoiceVerifyResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class InputInvoiceServiceImpl implements IInputInvoiceService {

    private final InputInvoiceMapper inputInvoiceMapper;
    private final BillMapper billMapper;
    private final NotificationHelper notificationHelper;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(InputInvoiceCreateDTO dto) {
        // Check invoice_no uniqueness
        LambdaQueryWrapper<InputInvoice> checkWrapper = new LambdaQueryWrapper<>();
        checkWrapper.eq(InputInvoice::getInvoiceNo, dto.getInvoiceNo());
        Integer count = inputInvoiceMapper.selectCount(checkWrapper);
        if (count != null && count > 0) {
            return Result.error("发票号码已存在");
        }

        InputInvoice entity = new InputInvoice();
        entity.setInvoiceNo(dto.getInvoiceNo());
        entity.setInvoiceCode(dto.getInvoiceCode());
        entity.setInvoiceCategory(dto.getInvoiceCategory());
        entity.setPartnerId(dto.getPartnerId());
        entity.setSellerName(dto.getSellerName());
        entity.setSellerTaxNo(dto.getSellerTaxNo());
        entity.setGrossAmount(dto.getGrossAmount());
        entity.setTaxRate(dto.getTaxRate());
        entity.setTaxAmount(dto.getTaxAmount());
        entity.setNetAmount(dto.getNetAmount());
        entity.setBusinessMode("JOINT");
        entity.setDeptId(dto.getDeptId());
        entity.setContractId(dto.getContractId());
        entity.setBillId(dto.getBillId());
        entity.setInvoiceDate(dto.getInvoiceDate() != null ? LocalDate.parse(dto.getInvoiceDate(), DATE_FORMATTER) : null);
        entity.setImageUrl(dto.getImageUrl());
        entity.setRemark(dto.getRemark());
        entity.setStatus("DRAFT");
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setCreateTime(LocalDateTime.now());

        inputInvoiceMapper.insert(entity);
        log.info("进项发票已创建，id={}, invoiceNo={}", entity.getId(), entity.getInvoiceNo());
        return Result.success(entity.getId());
    }

    @Override
    public Result<PageResult<InputInvoiceVO>> page(InputInvoiceQueryDTO dto) {
        LambdaQueryWrapper<InputInvoice> wrapper = new LambdaQueryWrapper<>();

        if (dto.getStatus() != null && !dto.getStatus().isEmpty()) {
            wrapper.eq(InputInvoice::getStatus, dto.getStatus());
        }
        if (dto.getPartnerId() != null) {
            wrapper.eq(InputInvoice::getPartnerId, dto.getPartnerId());
        }
        if (dto.getKeyword() != null && !dto.getKeyword().isEmpty()) {
            wrapper.and(w -> w.like(InputInvoice::getInvoiceNo, dto.getKeyword())
                    .or()
                    .like(InputInvoice::getSellerName, dto.getKeyword()));
        }
        if (dto.getStartDate() != null && !dto.getStartDate().isEmpty()) {
            wrapper.ge(InputInvoice::getInvoiceDate, LocalDate.parse(dto.getStartDate()));
        }
        if (dto.getEndDate() != null && !dto.getEndDate().isEmpty()) {
            wrapper.le(InputInvoice::getInvoiceDate, LocalDate.parse(dto.getEndDate()));
        }

        wrapper.orderByDesc(InputInvoice::getCreateTime);

        List<InputInvoice> invoices = inputInvoiceMapper.selectList(wrapper);

        int total = invoices.size();
        int start = (dto.getPageNum() - 1) * dto.getPageSize();
        int end = Math.min(start + dto.getPageSize(), total);
        List<InputInvoice> pageData = start < total ? invoices.subList(start, end) : new ArrayList<InputInvoice>();

        List<InputInvoiceVO> voList = new ArrayList<InputInvoiceVO>();
        for (InputInvoice invoice : pageData) {
            InputInvoiceVO vo = convertToVO(invoice);
            voList.add(vo);
        }

        return Result.success(new PageResult<InputInvoiceVO>(voList, (long) total, (long) dto.getPageSize(), (long) dto.getPageNum()));
    }

    @Override
    public Result<InputInvoiceVO> detail(Long id) {
        InputInvoice invoice = inputInvoiceMapper.selectById(id);
        if (invoice == null) {
            return Result.error("进项发票不存在");
        }
        return Result.success(convertToVO(invoice));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<InvoiceVerifyResultVO> verify(Long id) {
        InputInvoice invoice = inputInvoiceMapper.selectById(id);
        if (invoice == null) {
            return Result.error("进项发票不存在");
        }

        if (!"DRAFT".equals(invoice.getStatus()) && !"DISCREPANCY".equals(invoice.getStatus())) {
            return Result.error("仅待核验或差异状态的发票可核验");
        }

        Bill bill = null;
        if (invoice.getBillId() != null) {
            bill = billMapper.selectById(invoice.getBillId());
        } else {
            // Auto-find bill
            LambdaQueryWrapper<Bill> billWrapper = new LambdaQueryWrapper<>();
            billWrapper.eq(Bill::getDeleted, 0)
                    .eq(Bill::getDirection, "PAYABLE")
                    .eq(Bill::getPartnerId, invoice.getPartnerId())
                    .in(Bill::getStatus, "CONFIRMED", "PARTIAL")
                    .orderByDesc(Bill::getCreateTime)
                    .last("LIMIT 1");
            List<Bill> bills = billMapper.selectList(billWrapper);
            if (bills != null && !bills.isEmpty()) {
                bill = bills.get(0);
            }
        }

        InvoiceVerifyResultVO resultVO = new InvoiceVerifyResultVO();
        resultVO.setInvoiceId(id);
        resultVO.setInvoiceAmount(invoice.getGrossAmount());

        if (bill == null) {
            resultVO.setVerifyResult("MISMATCH");
            resultVO.setBillAmount(BigDecimal.ZERO);
            resultVO.setDifference(invoice.getGrossAmount());
            resultVO.setMessage("未找到匹配的应付账单");

            LambdaUpdateWrapper<InputInvoice> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(InputInvoice::getId, id)
                    .set(InputInvoice::getStatus, "DISCREPANCY")
                    .set(InputInvoice::getVerifyResult, "MISMATCH")
                    .set(InputInvoice::getVerifyComment, "未找到匹配的应付账单")
                    .set(InputInvoice::getVerifiedBy, SecurityUtils.getCurrentUsername())
                    .set(InputInvoice::getVerifiedTime, LocalDateTime.now());
            inputInvoiceMapper.update(null, wrapper);

            notificationHelper.notify("INVOICE_INPUT_DISCREPANCY", id, invoice.getInvoiceNo(), invoice.getCreateBy());
            return Result.success(resultVO);
        }

        resultVO.setBillAmount(bill.getGrossAmount());
        resultVO.setMatchedBillId(bill.getId());
        resultVO.setDifference(invoice.getGrossAmount().subtract(bill.getGrossAmount()));

        // Compare amounts (allow 0.01 difference for rounding)
        BigDecimal diff = invoice.getGrossAmount().subtract(bill.getGrossAmount()).abs();
        if (diff.compareTo(new BigDecimal("0.01")) <= 0) {
            resultVO.setVerifyResult("MATCH");
            resultVO.setMessage("金额匹配");

            LambdaUpdateWrapper<InputInvoice> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(InputInvoice::getId, id)
                    .set(InputInvoice::getStatus, "VERIFIED")
                    .set(InputInvoice::getVerifyResult, "MATCH")
                    .set(InputInvoice::getVerifyComment, "金额匹配")
                    .set(InputInvoice::getVerifiedBy, SecurityUtils.getCurrentUsername())
                    .set(InputInvoice::getVerifiedTime, LocalDateTime.now())
                    .set(InputInvoice::getBillId, bill.getId());
            inputInvoiceMapper.update(null, wrapper);

            notificationHelper.notify("INVOICE_INPUT_VERIFIED", id, invoice.getInvoiceNo(), invoice.getCreateBy());
        } else {
            resultVO.setVerifyResult("MISMATCH");
            resultVO.setMessage("金额不匹配，差额：" + resultVO.getDifference());

            LambdaUpdateWrapper<InputInvoice> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(InputInvoice::getId, id)
                    .set(InputInvoice::getStatus, "DISCREPANCY")
                    .set(InputInvoice::getVerifyResult, "MISMATCH")
                    .set(InputInvoice::getVerifyComment, "金额不匹配，差额：" + resultVO.getDifference())
                    .set(InputInvoice::getVerifiedBy, SecurityUtils.getCurrentUsername())
                    .set(InputInvoice::getVerifiedTime, LocalDateTime.now())
                    .set(InputInvoice::getBillId, bill.getId());
            inputInvoiceMapper.update(null, wrapper);

            notificationHelper.notify("INVOICE_INPUT_DISCREPANCY", id, invoice.getInvoiceNo(), invoice.getCreateBy());
        }

        log.info("进项发票核验完成，id={}, result={}", id, resultVO.getVerifyResult());
        return Result.success(resultVO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> handleDiscrepancy(Long id, InputInvoiceDiscrepancyDTO dto) {
        InputInvoice invoice = inputInvoiceMapper.selectById(id);
        if (invoice == null) {
            return Result.error("进项发票不存在");
        }

        if (!"DISCREPANCY".equals(invoice.getStatus())) {
            return Result.error("仅差异状态的发票可处理");
        }

        if ("FORCE_VERIFY".equals(dto.getAction())) {
            LambdaUpdateWrapper<InputInvoice> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(InputInvoice::getId, id)
                    .set(InputInvoice::getStatus, "VERIFIED")
                    .set(InputInvoice::getVerifyResult, "MATCH")
                    .set(InputInvoice::getVerifyComment, dto.getComment())
                    .set(InputInvoice::getBillId, dto.getBillId() != null ? dto.getBillId() : invoice.getBillId());
            inputInvoiceMapper.update(null, wrapper);

            notificationHelper.notify("INVOICE_INPUT_VERIFIED", id, invoice.getInvoiceNo(), invoice.getCreateBy());
            log.info("进项发票强制核验通过，id={}", id);
        } else if ("REJECT".equals(dto.getAction())) {
            LambdaUpdateWrapper<InputInvoice> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(InputInvoice::getId, id)
                    .set(InputInvoice::getStatus, "DRAFT")
                    .set(InputInvoice::getVerifyResult, (String) null)
                    .set(InputInvoice::getVerifyComment, (String) null)
                    .set(InputInvoice::getVerifiedBy, (String) null)
                    .set(InputInvoice::getVerifiedTime, (LocalDateTime) null);
            inputInvoiceMapper.update(null, wrapper);

            log.info("进项发票退回到待核验状态，id={}", id);
        } else {
            return Result.error("无效的处理动作");
        }

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        InputInvoice invoice = inputInvoiceMapper.selectById(id);
        if (invoice == null) {
            return Result.error("进项发票不存在");
        }

        if (!"DRAFT".equals(invoice.getStatus())) {
            return Result.error("仅待核验状态的发票可删除");
        }

        inputInvoiceMapper.deleteById(id);
        log.info("进项发票已删除，id={}", id);
        return Result.success();
    }

    @Override
    public Result<List<InputInvoiceVO>> getAvailableBills(Long partnerId) {
        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Bill::getDeleted, 0)
                .eq(Bill::getDirection, "PAYABLE")
                .eq(Bill::getPartnerId, partnerId)
                .in(Bill::getStatus, "CONFIRMED", "PARTIAL")
                .orderByAsc(Bill::getBillDate);

        List<Bill> bills = billMapper.selectList(wrapper);
        List<InputInvoiceVO> voList = new ArrayList<InputInvoiceVO>();

        for (Bill bill : bills) {
            InputInvoiceVO vo = new InputInvoiceVO();
            vo.setId(bill.getId());
            vo.setInvoiceNo("BILL-" + bill.getId());
            vo.setSellerName(null);
            vo.setGrossAmount(bill.getGrossAmount());
            vo.setBillGrossAmount(bill.getGrossAmount());
            vo.setDifferenceAmount(BigDecimal.ZERO);
            voList.add(vo);
        }

        return Result.success(voList);
    }

    private InputInvoiceVO convertToVO(InputInvoice invoice) {
        InputInvoiceVO vo = new InputInvoiceVO();
        vo.setId(invoice.getId());
        vo.setInvoiceNo(invoice.getInvoiceNo());
        vo.setInvoiceCode(invoice.getInvoiceCode());
        vo.setInvoiceCategory(invoice.getInvoiceCategory());
        vo.setPartnerId(invoice.getPartnerId());
        vo.setSellerName(invoice.getSellerName());
        vo.setSellerTaxNo(invoice.getSellerTaxNo());
        vo.setGrossAmount(invoice.getGrossAmount());
        vo.setTaxRate(invoice.getTaxRate());
        vo.setTaxAmount(invoice.getTaxAmount());
        vo.setNetAmount(invoice.getNetAmount());
        vo.setBusinessMode(invoice.getBusinessMode());
        vo.setDeptId(invoice.getDeptId());
        vo.setContractId(invoice.getContractId());
        vo.setBillId(invoice.getBillId());
        vo.setInvoiceDate(invoice.getInvoiceDate() != null ? invoice.getInvoiceDate().format(DATE_FORMATTER) : null);
        vo.setStatus(invoice.getStatus());
        vo.setVerifyResult(invoice.getVerifyResult());
        vo.setVerifyComment(invoice.getVerifyComment());
        vo.setVerifiedBy(invoice.getVerifiedBy());
        vo.setVerifiedTime(invoice.getVerifiedTime() != null ? invoice.getVerifiedTime().format(DATE_FORMATTER) : null);
        vo.setImageUrl(invoice.getImageUrl());
        vo.setRemark(invoice.getRemark());
        vo.setCreateBy(invoice.getCreateBy());
        vo.setCreateTime(invoice.getCreateTime() != null ? invoice.getCreateTime().format(DATE_FORMATTER) : null);

        if (invoice.getBillId() != null) {
            Bill bill = billMapper.selectById(invoice.getBillId());
            if (bill != null) {
                vo.setBillGrossAmount(bill.getGrossAmount());
                vo.setDifferenceAmount(invoice.getGrossAmount().subtract(bill.getGrossAmount()));
            }
        }

        return vo;
    }
}
