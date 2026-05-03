package com.mallmanagesystem.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.dto.SalesImportDTO;
import com.mallmanagesystem.dto.SalesImportResultDTO;
import com.mallmanagesystem.dto.SalesItemDTO;
import com.mallmanagesystem.dto.SalesPaymentDTO;
import com.mallmanagesystem.dto.SalesReportSubmitDTO;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.entity.MerchantProduct;
import com.mallmanagesystem.entity.MerchantProductContract;
import com.mallmanagesystem.entity.MerchantProductSku;
import com.mallmanagesystem.entity.MerchantSalesItem;
import com.mallmanagesystem.entity.MerchantSalesPayment;
import com.mallmanagesystem.entity.MerchantSalesReport;
import com.mallmanagesystem.entity.SysPayInstrument;
import com.mallmanagesystem.mapper.MerchantSalesItemMapper;
import com.mallmanagesystem.mapper.MerchantSalesPaymentMapper;
import com.mallmanagesystem.mapper.MerchantSalesReportMapper;
import com.mallmanagesystem.mapper.SysPayInstrumentMapper;
import com.mallmanagesystem.service.ISalesReportService;
import com.mallmanagesystem.service.IContractMonthlyFeeService;
import com.mallmanagesystem.service.IMerchantContractService;
import com.mallmanagesystem.service.IMerchantProductService;
import com.mallmanagesystem.service.IMerchantProductContractService;
import com.mallmanagesystem.service.IAssetShopService;
import com.mallmanagesystem.service.IMerchantAccountService;
import com.mallmanagesystem.service.IMerchantInfoService;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.util.DataScopeHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 销售数据上报服务实现
 *
 * @author system
 * @since 2026-02-27
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SalesReportServiceImpl extends ServiceImpl<MerchantSalesReportMapper, MerchantSalesReport>
        implements ISalesReportService {

    private final MerchantSalesReportMapper salesReportMapper;
    private final MerchantSalesItemMapper salesItemMapper;
    private final MerchantSalesPaymentMapper salesPaymentMapper;
    private final SysPayInstrumentMapper payInstrumentMapper;
    private final IMerchantContractService merchantContractService;
    private final IMerchantProductService merchantProductService;
    private final IMerchantProductContractService productContractService;
    private final IAssetShopService assetShopService;
    private final IMerchantInfoService merchantInfoService;
    private final NotificationHelper notificationHelper;
    private final IMerchantAccountService merchantAccountService;
    private final DataScopeHelper dataScopeHelper;

    @Value("${system.upload-path:D:/upload}")
    private String uploadPath;

    @Lazy
    @Autowired
    private IContractMonthlyFeeService monthlyFeeService;

    // 临时存储校验通过的数据
    private final Map<String, List<SalesImportDTO>> importCache = new ConcurrentHashMap<>();

    @Override
    public IPage<MerchantSalesReport> selectPage(Page<MerchantSalesReport> page, MerchantSalesReport query, String keyword) {
        // 注入数据权限过滤（admin/总部用户返回空字符串自动跳过）
        String dataScopeSql = dataScopeHelper.buildSqlSnippet("r.org_id", "r.dept_id", "r.create_by");
        return salesReportMapper.selectReportPage(page, query, keyword, dataScopeSql);
    }

    @Override
    public MerchantSalesReport getReportDetail(Long id) {
        MerchantSalesReport report = salesReportMapper.selectReportDetail(id);
        if (report != null) {
            report.setItems(salesItemMapper.selectByReportId(id));
            report.setPayments(salesPaymentMapper.selectByReportId(id));
        }
        return report;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitReport(MerchantSalesReport report) {
        try {
            if (report.getMerchantId() == null) {
                throw BusinessException.badRequest("商户不能为空");
            }
            if (report.getReportMonth() == null || report.getReportMonth().isEmpty()) {
                throw BusinessException.badRequest("上报月份不能为空");
            }
            if (report.getSalesAmount() == null) {
                throw BusinessException.badRequest("销售金额不能为空");
            }

            // 根据周期类型处理日期字段
            if (report.getPeriodType() == null || report.getPeriodType().isEmpty()) {
                report.setPeriodType("MONTHLY");
            }
            if ("MONTHLY".equals(report.getPeriodType())) {
                // 按月上报：report_date 列是 DATE 类型，YYYY-MM 格式无效，置空
                report.setReportDate(null);
            } else if ("DAILY".equals(report.getPeriodType())) {
                // 按天上报：从 reportDate 推导 reportMonth
                if (report.getReportDate() != null && report.getReportDate().length() >= 7) {
                    report.setReportMonth(report.getReportDate().substring(0, 7));
                }
            }

            // 自动填充 product_id（合同默认商品）
            if (report.getProductId() == null && report.getContractId() != null) {
                try {
                    com.mallmanagesystem.entity.MerchantProduct defaultProduct =
                            merchantProductService.getDefaultByContractId(report.getContractId());
                    if (defaultProduct != null) {
                        report.setProductId(defaultProduct.getId());
                    }
                } catch (Exception e) {
                    log.warn("自动填充商品ID失败, contractId={}", report.getContractId(), e);
                }
            }

            // 设置默认值
            report.setReportType("OPERATION_PROXY");
            report.setReportTime(LocalDateTime.now());
            report.setStatus("PENDING");
            if (report.getStatusFlag() == null) {
                report.setStatusFlag(1);
            }

            boolean result = this.save(report);
            if (!result) {
                throw BusinessException.systemError("提交销售上报失败");
            }

            log.info("提交销售上报成功, id={}, merchantId={}, reportMonth={}",
                    report.getId(), report.getMerchantId(), report.getReportMonth());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("提交销售上报失败", e);
            throw BusinessException.systemError("提交销售上报失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateReport(MerchantSalesReport report) {
        try {
            if (report.getId() == null) {
                throw BusinessException.badRequest("上报记录ID不能为空");
            }

            MerchantSalesReport existing = this.getById(report.getId());
            if (existing == null) {
                throw BusinessException.notFound("上报记录不存在");
            }

            if (!"PENDING".equals(existing.getStatus())) {
                throw BusinessException.badRequest("仅待审核状态的记录可修改");
            }

            // 仅允许更新部分字段
            existing.setSalesAmount(report.getSalesAmount());
            existing.setAttachments(report.getAttachments());
            existing.setRemark(report.getRemark());

            boolean result = this.updateById(existing);
            if (!result) {
                throw BusinessException.systemError("修改销售上报失败");
            }

            log.info("修改销售上报成功, id={}", report.getId());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("修改销售上报失败, id={}", report.getId(), e);
            throw BusinessException.systemError("修改销售上报失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawReport(Long id) {
        try {
            MerchantSalesReport existing = this.getById(id);
            if (existing == null) {
                throw BusinessException.notFound("上报记录不存在");
            }

            if (!"PENDING".equals(existing.getStatus())) {
                throw BusinessException.badRequest("仅待审核状态的记录可撤回");
            }

            // 逻辑删除
            boolean result = this.removeById(id);
            if (!result) {
                throw BusinessException.systemError("撤回销售上报失败");
            }

            log.info("撤回销售上报成功, id={}", id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("撤回销售上报失败, id={}", id, e);
            throw BusinessException.systemError("撤回销售上报失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveReport(Long id, String reviewer) {
        try {
            MerchantSalesReport existing = this.getById(id);
            if (existing == null) {
                throw BusinessException.notFound("上报记录不存在");
            }

            if (!"PENDING".equals(existing.getStatus())) {
                throw BusinessException.badRequest("仅待审核状态的记录可审核通过");
            }

            existing.setStatus("APPROVED");
            existing.setReviewer(reviewer);
            existing.setReviewTime(LocalDateTime.now());

            boolean result = this.updateById(existing);
            if (!result) {
                throw BusinessException.systemError("审核通过失败");
            }

            log.info("销售上报审核通过, id={}, reviewer={}", id, reviewer);

            // 通知商户审核结果
            notifyMerchant("SALES_APPROVED", existing);

            // 触发扣点费用重算
            triggerCommissionRecalc(existing);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("审核通过失败, id={}", id, e);
            throw BusinessException.systemError("审核通过失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectReport(Long id, String reviewer, String rejectReason) {
        try {
            if (rejectReason == null || rejectReason.trim().isEmpty()) {
                throw BusinessException.badRequest("驳回原因不能为空");
            }

            MerchantSalesReport existing = this.getById(id);
            if (existing == null) {
                throw BusinessException.notFound("上报记录不存在");
            }

            if (!"PENDING".equals(existing.getStatus())) {
                throw BusinessException.badRequest("仅待审核状态的记录可驳回");
            }

            existing.setStatus("REJECTED");
            existing.setReviewer(reviewer);
            existing.setReviewTime(LocalDateTime.now());
            existing.setRejectReason(rejectReason.trim());

            boolean result = this.updateById(existing);
            if (!result) {
                throw BusinessException.systemError("审核驳回失败");
            }

            log.info("销售上报审核驳回, id={}, reviewer={}, reason={}", id, reviewer, rejectReason);

            // 通知商户审核结果
            notifyMerchant("SALES_REJECTED", existing);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("审核驳回失败, id={}", id, e);
            throw BusinessException.systemError("审核驳回失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchApprove(List<Long> ids, String reviewer) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("请选择需要审核的记录");
            }

            // 查询所有记录并校验状态
            List<MerchantSalesReport> reports = this.listByIds(ids);
            if (reports.size() != ids.size()) {
                throw BusinessException.badRequest("部分上报记录不存在");
            }

            for (MerchantSalesReport report : reports) {
                if (!"PENDING".equals(report.getStatus())) {
                    throw BusinessException.badRequest(
                            String.format("记录ID=%s不是待审核状态，无法批量通过", report.getId()));
                }
            }

            // 批量更新
            LocalDateTime now = LocalDateTime.now();
            for (MerchantSalesReport report : reports) {
                report.setStatus("APPROVED");
                report.setReviewer(reviewer);
                report.setReviewTime(now);
            }

            boolean result = this.updateBatchById(reports);
            if (!result) {
                throw BusinessException.systemError("批量审核通过失败");
            }

            log.info("批量审核通过成功, ids={}, reviewer={}", ids, reviewer);

            // 批量触发：收集唯一 (contractId, reportMonth) 组合并逐个重算
            Set<String> processed = new HashSet<>();
            for (MerchantSalesReport report : reports) {
                String key = report.getContractId() + "_" + report.getReportMonth();
                if (processed.add(key) && report.getContractId() != null) {
                    triggerCommissionRecalc(report);
                }
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量审核通过失败, ids={}", ids, e);
            throw BusinessException.systemError("批量审核通过失败");
        }
    }

    @Override
    public Map<String, Long> getStatistics(String reportMonth) {
        List<Map<String, Object>> rawData = salesReportMapper.selectCountByStatus();

        // 初始化所有状态
        Map<String, Long> statistics = new LinkedHashMap<>();
        statistics.put("PENDING", 0L);
        statistics.put("APPROVED", 0L);
        statistics.put("REJECTED", 0L);

        // 填充实际数据
        for (Map<String, Object> row : rawData) {
            String status = (String) row.get("status");
            Number count = (Number) row.get("count");
            if (status != null && count != null) {
                statistics.put(status, count.longValue());
            }
        }

        // 统计未上报数量
        if (reportMonth != null && !reportMonth.isEmpty()) {
            int unreported = salesReportMapper.selectCountUnreported(reportMonth);
            statistics.put("unreported", (long) unreported);
        } else {
            statistics.put("unreported", 0L);
        }

        return statistics;
    }

    @Override
    public byte[] generateImportTemplate() {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            // 模板数据
            List<List<String>> head = new ArrayList<>();
            head.add(Collections.singletonList("商户编号*"));
            head.add(Collections.singletonList("商户名称"));
            head.add(Collections.singletonList("铺位编号*"));
            head.add(Collections.singletonList("周期类型*"));
            head.add(Collections.singletonList("上报日期*"));
            head.add(Collections.singletonList("销售金额*"));
            head.add(Collections.singletonList("备注"));

            // 示例数据
            List<List<Object>> dataList = new ArrayList<>();
            List<Object> example1 = new ArrayList<>();
            example1.add("M001");
            example1.add("示例商户A");
            example1.add("S001");
            example1.add("MONTHLY");
            example1.add("2026-02");
            example1.add(100000.00);
            example1.add("示例备注");
            dataList.add(example1);

            List<Object> example2 = new ArrayList<>();
            example2.add("M002");
            example2.add("示例商户B");
            example2.add("S002");
            example2.add("DAILY");
            example2.add("2026-02-15");
            example2.add(5000.00);
            example2.add("");
            dataList.add(example2);

            EasyExcel.write(outputStream)
                    .head(head)
                    .sheet("销售上报导入")
                    .doWrite(dataList);

            return outputStream.toByteArray();
        } catch (Exception e) {
            log.error("生成导入模板失败", e);
            throw BusinessException.systemError("生成导入模板失败");
        }
    }

    @Override
    public SalesImportResultDTO validateImportData(MultipartFile file) {
        try {
            List<SalesImportDTO> dataList = EasyExcel.read(file.getInputStream())
                    .head(SalesImportDTO.class)
                    .sheet()
                    .doReadSync();

            SalesImportResultDTO result = new SalesImportResultDTO();
            result.setTotalRows(dataList.size());
            result.setValidRows(0);
            result.setInvalidRows(0);
            result.setErrors(new ArrayList<>());
            result.setPreview(new ArrayList<>());

            // 加载商户和铺位映射
            Map<String, Long> merchantCodeMap = loadMerchantCodeMap();
            Map<String, Long> shopCodeMap = loadShopCodeMap();

            int validCount = 0;
            List<SalesImportDTO> validData = new ArrayList<>();

            for (int i = 0; i < dataList.size(); i++) {
                SalesImportDTO dto = dataList.get(i);
                dto.setRowNum(i + 2); // Excel行号从2开始（第1行是标题）

                StringBuilder errorMsg = new StringBuilder();

                // 校验商户编号
                if (dto.getMerchantCode() == null || dto.getMerchantCode().trim().isEmpty()) {
                    errorMsg.append("商户编号不能为空; ");
                } else {
                    Long merchantId = merchantCodeMap.get(dto.getMerchantCode().trim());
                    if (merchantId == null) {
                        errorMsg.append("商户编号不存在; ");
                    } else {
                        dto.setMerchantId(merchantId);
                    }
                }

                // 校验铺位编号
                if (dto.getShopCode() == null || dto.getShopCode().trim().isEmpty()) {
                    errorMsg.append("铺位编号不能为空; ");
                } else {
                    Long shopId = shopCodeMap.get(dto.getShopCode().trim());
                    if (shopId == null) {
                        errorMsg.append("铺位编号不存在; ");
                    } else {
                        dto.setShopId(shopId);
                    }
                }

                // 校验周期类型
                if (dto.getPeriodType() == null || dto.getPeriodType().trim().isEmpty()) {
                    errorMsg.append("周期类型不能为空; ");
                } else if (!"MONTHLY".equalsIgnoreCase(dto.getPeriodType().trim())
                        && !"DAILY".equalsIgnoreCase(dto.getPeriodType().trim())) {
                    errorMsg.append("周期类型只能是MONTHLY或DAILY; ");
                } else {
                    dto.setPeriodType(dto.getPeriodType().trim().toUpperCase());
                }

                // 校验上报日期
                if (dto.getReportDate() == null || dto.getReportDate().trim().isEmpty()) {
                    errorMsg.append("上报日期不能为空; ");
                }

                // 校验销售金额
                if (dto.getSalesAmount() == null) {
                    errorMsg.append("销售金额不能为空; ");
                } else if (dto.getSalesAmount().compareTo(BigDecimal.ZERO) < 0) {
                    errorMsg.append("销售金额不能为负数; ");
                }

                if (errorMsg.length() > 0) {
                    dto.setValid(false);
                    dto.setError(errorMsg.toString());
                    result.getErrors().add(dto);
                } else {
                    dto.setValid(true);
                    validCount++;
                    validData.add(dto);
                    // 添加到预览（最多10条）
                    if (result.getPreview().size() < 10) {
                        result.getPreview().add(dto);
                    }
                }
            }

            result.setValidRows(validCount);
            result.setInvalidRows(dataList.size() - validCount);

            // 生成importId并缓存数据
            if (validCount > 0) {
                String importId = UUID.randomUUID().toString().replace("-", "");
                importCache.put(importId, validData);
                result.setImportId(importId);
            }

            return result;
        } catch (Exception e) {
            log.error("校验导入数据失败", e);
            throw BusinessException.systemError("校验导入数据失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesImportResultDTO confirmImportData(String importId) {
        try {
            List<SalesImportDTO> cachedData = importCache.remove(importId);
            if (cachedData == null || cachedData.isEmpty()) {
                throw BusinessException.badRequest("导入数据已过期或不存在，请重新上传");
            }

            SalesImportResultDTO result = new SalesImportResultDTO();
            result.setSuccessCount(0);
            result.setFailCount(0);
            result.setTotalSalesAmount(BigDecimal.ZERO);

            int successCount = 0;
            int failCount = 0;
            BigDecimal totalAmount = BigDecimal.ZERO;

            for (SalesImportDTO dto : cachedData) {
                try {
                    MerchantSalesReport report = new MerchantSalesReport();
                    report.setMerchantId(dto.getMerchantId());
                    report.setShopId(dto.getShopId());
                    report.setPeriodType(dto.getPeriodType());
                    report.setSalesAmount(dto.getSalesAmount());
                    report.setRemark(dto.getRemark());

                    if ("DAILY".equals(dto.getPeriodType())) {
                        report.setReportDate(dto.getReportDate());
                        // 同时设置reportMonth为月份
                        if (dto.getReportDate() != null && dto.getReportDate().length() >= 7) {
                            report.setReportMonth(dto.getReportDate().substring(0, 7));
                        }
                    } else {
                        report.setReportMonth(dto.getReportDate());
                    }

                    report.setReportType("OPERATION_PROXY");
                    report.setStatus("PENDING");
                    report.setStatusFlag(1);
                    report.setReportTime(LocalDateTime.now());

                    boolean saved = this.save(report);
                    if (saved) {
                        successCount++;
                        totalAmount = totalAmount.add(dto.getSalesAmount() != null ? dto.getSalesAmount() : BigDecimal.ZERO);
                    } else {
                        failCount++;
                    }
                } catch (Exception e) {
                    log.error("导入单条数据失败: {}", dto, e);
                    failCount++;
                }
            }

            result.setSuccessCount(successCount);
            result.setFailCount(failCount);
            result.setTotalSalesAmount(totalAmount);

            log.info("确认导入完成, importId={}, success={}, fail={}", importId, successCount, failCount);
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("确认导入失败, importId={}", importId, e);
            throw BusinessException.systemError("确认导入失败");
        }
    }

    @Override
    public void uploadAttachment(Long id, MultipartFile file) {
        // 附件上传功能暂不实现，前端使用通用文件上传
        throw BusinessException.badRequest("请使用通用文件上传接口");
    }

    @Override
    public void deleteAttachment(Long id, String fileUrl) {
        // 附件删除功能暂不实现
        throw BusinessException.badRequest("请使用通用文件删除接口");
    }

    @Override
    public BigDecimal getApprovedSalesTotal(Long contractId, String yearMonth) {
        if (contractId == null || yearMonth == null) {
            return null;
        }
        // 1. 直接按 contractId 查
        LambdaQueryWrapper<MerchantSalesReport> w = new LambdaQueryWrapper<>();
        w.eq(MerchantSalesReport::getContractId, contractId)
         .eq(MerchantSalesReport::getReportMonth, yearMonth)
         .eq(MerchantSalesReport::getStatus, "APPROVED")
         .eq(MerchantSalesReport::getDeleted, 0);
        List<MerchantSalesReport> reports = this.list(w);

        // 2. 如无结果，尝试按商户ID回退查询
        if (reports.isEmpty()) {
            MerchantContract contract = merchantContractService.getById(contractId);
            if (contract != null && contract.getMerchantId() != null) {
                w = new LambdaQueryWrapper<>();
                w.eq(MerchantSalesReport::getMerchantId, contract.getMerchantId())
                 .eq(MerchantSalesReport::getReportMonth, yearMonth)
                 .eq(MerchantSalesReport::getStatus, "APPROVED")
                 .eq(MerchantSalesReport::getDeleted, 0);
                reports = this.list(w);
            }
        }

        if (reports.isEmpty()) {
            return null;
        }

        BigDecimal total = BigDecimal.ZERO;
        for (MerchantSalesReport r : reports) {
            if (r.getSalesAmount() != null) {
                total = total.add(r.getSalesAmount());
            }
        }
        return total;
    }

    @Override
    public Map<String, BigDecimal> getApprovedSalesTotalMap(Long contractId) {
        Map<String, BigDecimal> result = new HashMap<>();
        if (contractId == null) {
            return result;
        }

        // 1. 按 contractId 查询所有 APPROVED 记录
        LambdaQueryWrapper<MerchantSalesReport> w = new LambdaQueryWrapper<>();
        w.eq(MerchantSalesReport::getContractId, contractId)
         .eq(MerchantSalesReport::getStatus, "APPROVED")
         .eq(MerchantSalesReport::getDeleted, 0);
        List<MerchantSalesReport> reports = this.list(w);

        // 2. 如无结果，尝试按商户ID回退查询
        if (reports.isEmpty()) {
            MerchantContract contract = merchantContractService.getById(contractId);
            if (contract != null && contract.getMerchantId() != null) {
                w = new LambdaQueryWrapper<>();
                w.eq(MerchantSalesReport::getMerchantId, contract.getMerchantId())
                 .eq(MerchantSalesReport::getStatus, "APPROVED")
                 .eq(MerchantSalesReport::getDeleted, 0);
                reports = this.list(w);
            }
        }

        // 3. 按 reportMonth 聚合
        for (MerchantSalesReport r : reports) {
            if (r.getReportMonth() != null && r.getSalesAmount() != null) {
                result.merge(r.getReportMonth(), r.getSalesAmount(), BigDecimal::add);
            }
        }

        return result;
    }

    /**
     * 通知商户用户
     */
    private void notifyMerchant(String templateKey, MerchantSalesReport report) {
        try {
            if (report.getMerchantId() != null) {
                List<Long> userIds = merchantAccountService.getUserIdsByMerchantId(report.getMerchantId());
                if (!userIds.isEmpty()) {
                    String bizNo = report.getReportDate() != null ? report.getReportDate() : report.getReportMonth();
                    notificationHelper.notifyUsers(templateKey, userIds, report.getId(), bizNo);
                }
            }
        } catch (Exception e) {
            log.warn("通知商户失败, templateKey={}, reportId={}", templateKey, report.getId(), e);
        }
    }

    /**
     * 触发扣点费用重算
     */
    private void triggerCommissionRecalc(MerchantSalesReport report) {
        try {
            if (report.getContractId() != null) {
                monthlyFeeService.recalculateCommissionFees(report.getContractId(), report.getReportMonth());
            } else if (report.getMerchantId() != null) {
                // 查找活跃合同
                List<MerchantContract> contracts = merchantContractService.getActiveContractsByMerchantId(report.getMerchantId());
                for (MerchantContract c : contracts) {
                    monthlyFeeService.recalculateCommissionFees(c.getId(), report.getReportMonth());
                }
            }
        } catch (Exception e) {
            log.warn("扣点费用重算失败: merchantId={}, month={}", report.getMerchantId(), report.getReportMonth(), e);
        }
    }

    /**
     * 加载商户编号映射
     */
    private Map<String, Long> loadMerchantCodeMap() {
        Map<String, Long> map = new HashMap<>();
        try {
            List<MerchantInfo> merchants = merchantInfoService.list(
                    new LambdaQueryWrapper<MerchantInfo>()
                            .eq(MerchantInfo::getDeleted, 0)
            );
            for (MerchantInfo merchant : merchants) {
                if (merchant.getMerchantCode() != null && merchant.getId() != null) {
                    map.put(merchant.getMerchantCode(), merchant.getId());
                }
            }
        } catch (Exception e) {
            log.error("加载商户编号映射失败", e);
        }
        return map;
    }

    /**
     * 加载铺位编号映射
     */
    private Map<String, Long> loadShopCodeMap() {
        Map<String, Long> map = new HashMap<>();
        try {
            List<AssetShop> shops = assetShopService.list(
                    new LambdaQueryWrapper<AssetShop>()
                            .eq(AssetShop::getDeleted, 0)
            );
            for (AssetShop shop : shops) {
                if (shop.getShopCode() != null && shop.getId() != null) {
                    map.put(shop.getShopCode(), shop.getId());
                }
            }
        } catch (Exception e) {
            log.error("加载铺位编号映射失败", e);
        }
        return map;
    }

    // ==================== V2: 统一提交（简化/完整模式） ====================

    @Override
    public String generateTransactionNo() {
        String datePrefix = "SAL-" + java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd").format(java.time.LocalDate.now()) + "-";
        // 查当日最大序号
        LambdaQueryWrapper<MerchantSalesReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(MerchantSalesReport::getTransactionNo, datePrefix)
               .orderByDesc(MerchantSalesReport::getTransactionNo)
               .last("LIMIT 1");
        MerchantSalesReport last = this.getOne(wrapper);
        int nextSeq = 1;
        if (last != null && last.getTransactionNo() != null) {
            String seqPart = last.getTransactionNo().substring(datePrefix.length());
            try {
                nextSeq = Integer.parseInt(seqPart) + 1;
            } catch (NumberFormatException e) {
                nextSeq = 1;
            }
        }
        return datePrefix + String.format("%04d", nextSeq);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitReportV2(SalesReportSubmitDTO dto, String username) {
        try {
            // 生成交易号
            String transactionNo = generateTransactionNo();

            // 判断简化模式 or 完整模式
            boolean simpleMode = (dto.getItems() == null || dto.getItems().isEmpty());

            // 构建主表
            MerchantSalesReport report = new MerchantSalesReport();
            report.setTransactionNo(transactionNo);
            report.setSource(dto.getSource() != null ? dto.getSource() : "MANUAL");
            report.setTerminalNo(dto.getTerminalNo());
            report.setBusinessType(dto.getBusinessType());
            report.setContractId(dto.getContractId());
            report.setMerchantId(dto.getMerchantId());
            report.setShopId(dto.getShopId());
            report.setPeriodType(dto.getPeriodType() != null ? dto.getPeriodType() : "MONTHLY");
            report.setReportMonth(dto.getReportMonth());
            report.setReportDate(dto.getReportDate());
            report.setTransactionTime(dto.getTransactionTime() != null ? dto.getTransactionTime() : LocalDateTime.now());
            report.setRemark(dto.getRemark());
            report.setAttachments(dto.getAttachments());
            report.setReportType(dto.getReportType() != null ? dto.getReportType() : "OPERATION_PROXY");
            report.setReportedBy(username);
            report.setReportTime(LocalDateTime.now());
            report.setStatus("PENDING");
            report.setStatusFlag(1);

            if (simpleMode) {
                // 简化模式：总额直接传
                if (dto.getTotalAmount() == null) {
                    throw BusinessException.badRequest("销售金额不能为空");
                }
                report.setSalesAmount(dto.getTotalAmount());
                report.setTotalAmount(dto.getTotalAmount());
                report.setOriginalAmount(dto.getTotalAmount());
                report.setDiscountAmount(BigDecimal.ZERO);
                report.setTotalQuantity(1);
            } else {
                // 完整模式：从 items 聚合
                BigDecimal originalAmount = BigDecimal.ZERO;
                BigDecimal discountAmount = BigDecimal.ZERO;
                BigDecimal totalAmount = BigDecimal.ZERO;
                int totalQuantity = 0;

                for (SalesItemDTO item : dto.getItems()) {
                    BigDecimal price = item.getUnitPrice() != null ? item.getUnitPrice() : BigDecimal.ZERO;
                    int qty = item.getQuantity() != null ? item.getQuantity() : 1;
                    BigDecimal rate = item.getDiscountRate() != null ? item.getDiscountRate() : BigDecimal.valueOf(100);

                    BigDecimal lineOriginal = price.multiply(BigDecimal.valueOf(qty));
                    BigDecimal lineDiscount = lineOriginal.multiply(BigDecimal.ONE.subtract(rate.divide(BigDecimal.valueOf(100), 4, BigDecimal.ROUND_HALF_UP)));
                    BigDecimal lineSubtotal = lineOriginal.subtract(lineDiscount);

                    originalAmount = originalAmount.add(lineOriginal);
                    discountAmount = discountAmount.add(lineDiscount);
                    totalAmount = totalAmount.add(lineSubtotal);
                    totalQuantity += qty;
                }

                report.setOriginalAmount(originalAmount);
                report.setDiscountAmount(discountAmount);
                report.setTotalAmount(totalAmount);
                report.setSalesAmount(totalAmount); // 向后兼容
                report.setTotalQuantity(totalQuantity);

                // 校验支付合计
                if (dto.getPayments() != null && !dto.getPayments().isEmpty()) {
                    BigDecimal paymentTotal = BigDecimal.ZERO;
                    for (SalesPaymentDTO p : dto.getPayments()) {
                        if (p.getAmount() != null) {
                            paymentTotal = paymentTotal.add(p.getAmount());
                        }
                    }
                    if (paymentTotal.compareTo(totalAmount) != 0) {
                        throw BusinessException.badRequest("支付合计(" + paymentTotal + ")与实收总额(" + totalAmount + ")不一致");
                    }
                }
            }

            // 处理日期
            if ("DAILY".equals(report.getPeriodType())) {
                if (report.getReportDate() != null && report.getReportDate().length() >= 7) {
                    report.setReportMonth(report.getReportDate().substring(0, 7));
                }
            } else {
                report.setReportDate(null);
            }

            // 自动填充 merchantId/shopId（如果只选了合同）
            if (report.getContractId() != null && report.getMerchantId() == null) {
                MerchantContract contract = merchantContractService.getById(report.getContractId());
                if (contract != null) {
                    report.setMerchantId(contract.getMerchantId());
                    report.setShopId(contract.getAssetId());
                }
            }

            // 保存主表
            boolean saved = this.save(report);
            if (!saved) {
                throw BusinessException.systemError("保存销售记录失败");
            }

            Long reportId = report.getId();

            // 保存商品明细
            if (simpleMode) {
                // 简化模式：自动生成1行item（默认商品）
                MerchantProduct defaultProduct = null;
                if (report.getContractId() != null) {
                    try {
                        defaultProduct = merchantProductService.getDefaultByContractId(report.getContractId());
                    } catch (Exception e) {
                        log.warn("查询默认商品失败, contractId={}", report.getContractId(), e);
                    }
                }
                MerchantSalesItem item = new MerchantSalesItem();
                item.setReportId(reportId);
                item.setProductId(defaultProduct != null ? defaultProduct.getId() : null);
                item.setProductName(defaultProduct != null ? defaultProduct.getProductName() : "默认商品");
                item.setSkuCode(defaultProduct != null ? defaultProduct.getProductCode() : null);
                item.setSalesType("OTHER");
                item.setUnitPrice(dto.getTotalAmount());
                item.setQuantity(1);
                item.setDiscountRate(BigDecimal.valueOf(100));
                item.setDiscountAmount(BigDecimal.ZERO);
                item.setSubtotal(dto.getTotalAmount());
                item.setRowNo(1);
                item.setCreateBy(username);
                item.setCreateTime(LocalDateTime.now());
                salesItemMapper.insert(item);

                // 自动生成1行payment（总额）
                MerchantSalesPayment payment = new MerchantSalesPayment();
                payment.setReportId(reportId);
                payment.setPaymentMethodCode("TOTAL");
                payment.setPaymentMethodName("合计");
                payment.setAmount(dto.getTotalAmount());
                payment.setCreateTime(LocalDateTime.now());
                salesPaymentMapper.insert(payment);
            } else {
                // 完整模式：保存 items + payments
                int rowNo = 1;
                for (SalesItemDTO itemDTO : dto.getItems()) {
                    MerchantSalesItem item = new MerchantSalesItem();
                    item.setReportId(reportId);
                    item.setProductId(itemDTO.getProductId());
                    item.setSkuId(itemDTO.getSkuId());
                    item.setCreateBy(username);
                    item.setCreateTime(LocalDateTime.now());
                    item.setRowNo(rowNo++);

                    // 填充商品快照
                    if (itemDTO.getProductName() != null) {
                        item.setProductName(itemDTO.getProductName());
                    } else if (itemDTO.getProductId() != null) {
                        try {
                            MerchantProduct product = merchantProductService.getById(itemDTO.getProductId());
                            if (product != null) {
                                item.setProductName(product.getProductName());
                                item.setSkuCode(product.getProductCode());
                            }
                        } catch (Exception e) {
                            log.warn("查询商品信息失败, productId={}", itemDTO.getProductId(), e);
                        }
                    }

                    // 填充SKU编码
                    if (itemDTO.getSkuId() != null) {
                        try {
                            List<MerchantProductSku> skuList = merchantProductService.getSkuList(itemDTO.getProductId());
                            for (MerchantProductSku sku : skuList) {
                                if (sku.getId().equals(itemDTO.getSkuId()) && sku.getSkuCode() != null) {
                                    item.setSkuCode(sku.getSkuCode());
                                    break;
                                }
                            }
                        } catch (Exception e) {
                            log.warn("查询SKU信息失败, skuId={}", itemDTO.getSkuId(), e);
                        }
                    }

                    BigDecimal price = itemDTO.getUnitPrice() != null ? itemDTO.getUnitPrice() : BigDecimal.ZERO;
                    int qty = itemDTO.getQuantity() != null ? itemDTO.getQuantity() : 1;
                    BigDecimal rate = itemDTO.getDiscountRate() != null ? itemDTO.getDiscountRate() : BigDecimal.valueOf(100);
                    BigDecimal lineOriginal = price.multiply(BigDecimal.valueOf(qty));
                    BigDecimal lineDiscount = lineOriginal.multiply(BigDecimal.ONE.subtract(rate.divide(BigDecimal.valueOf(100), 4, BigDecimal.ROUND_HALF_UP)));
                    BigDecimal lineSubtotal = lineOriginal.subtract(lineDiscount);

                    item.setUnitPrice(price);
                    item.setQuantity(qty);
                    item.setDiscountRate(rate);
                    item.setDiscountAmount(lineDiscount);
                    item.setSubtotal(lineSubtotal);
                    item.setSalesType(itemDTO.getSalesType() != null ? itemDTO.getSalesType() : "OTHER");

                    salesItemMapper.insert(item);
                }

                // 保存 payments
                if (dto.getPayments() != null) {
                    // 查询支付方式名称映射
                    Map<String, String> paymentNameMap = new HashMap<>();
                    List<SysPayInstrument> methods = getActivePaymentMethods();
                    for (SysPayInstrument m : methods) {
                        paymentNameMap.put(m.getInstrumentCode(), m.getInstrumentName());
                    }

                    for (SalesPaymentDTO pDTO : dto.getPayments()) {
                        if (pDTO.getAmount() == null || pDTO.getAmount().compareTo(BigDecimal.ZERO) == 0) {
                            continue; // 跳过0金额
                        }
                        MerchantSalesPayment payment = new MerchantSalesPayment();
                        payment.setReportId(reportId);
                        payment.setPaymentMethodCode(pDTO.getPaymentMethodCode());
                        payment.setPaymentMethodName(paymentNameMap.getOrDefault(pDTO.getPaymentMethodCode(), pDTO.getPaymentMethodCode()));
                        payment.setAmount(pDTO.getAmount());
                        payment.setCreateTime(LocalDateTime.now());
                        salesPaymentMapper.insert(payment);
                    }
                }
            }

            // 自动填充 product_id（旧字段兼容）
            if (report.getProductId() == null && simpleMode) {
                try {
                    MerchantProduct defaultProduct = merchantProductService.getDefaultByContractId(report.getContractId());
                    if (defaultProduct != null) {
                        report.setProductId(defaultProduct.getId());
                        this.updateById(report);
                    }
                } catch (Exception e) {
                    log.warn("回填product_id失败", e);
                }
            }

            log.info("V2提交销售成功, id={}, transactionNo={}, businessType={}", reportId, transactionNo, dto.getBusinessType());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("V2提交销售失败", e);
            throw BusinessException.systemError("提交销售数据失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateReportV2(SalesReportSubmitDTO dto) {
        if (dto.getId() == null) {
            throw BusinessException.badRequest("记录ID不能为空");
        }
        MerchantSalesReport existing = this.getById(dto.getId());
        if (existing == null) {
            throw BusinessException.notFound("记录不存在");
        }
        if (!"PENDING".equals(existing.getStatus())) {
            throw BusinessException.badRequest("仅待审核状态可修改");
        }

        // 删除旧 items + payments
        salesItemMapper.delete(new LambdaQueryWrapper<MerchantSalesItem>().eq(MerchantSalesItem::getReportId, dto.getId()));
        salesPaymentMapper.delete(new LambdaQueryWrapper<MerchantSalesPayment>().eq(MerchantSalesPayment::getReportId, dto.getId()));

        // 重新提交（复用提交逻辑但保留原 transactionNo 和 id）
        dto.setBusinessType(existing.getBusinessType());
        // 直接调用内部保存逻辑
        boolean simpleMode = (dto.getItems() == null || dto.getItems().isEmpty());

        // 更新主表字段
        existing.setRemark(dto.getRemark());
        existing.setAttachments(dto.getAttachments());
        existing.setTerminalNo(dto.getTerminalNo());
        existing.setTransactionTime(dto.getTransactionTime());
        existing.setPeriodType(dto.getPeriodType());
        existing.setReportMonth(dto.getReportMonth());
        existing.setReportDate(dto.getReportDate());

        if (simpleMode && dto.getTotalAmount() != null) {
            existing.setSalesAmount(dto.getTotalAmount());
            existing.setTotalAmount(dto.getTotalAmount());
            existing.setOriginalAmount(dto.getTotalAmount());
            existing.setDiscountAmount(BigDecimal.ZERO);
            existing.setTotalQuantity(1);
        } else if (!simpleMode) {
            // 重新计算
            BigDecimal originalAmount = BigDecimal.ZERO;
            BigDecimal discountAmount = BigDecimal.ZERO;
            BigDecimal totalAmount = BigDecimal.ZERO;
            int totalQuantity = 0;
            for (SalesItemDTO item : dto.getItems()) {
                BigDecimal price = item.getUnitPrice() != null ? item.getUnitPrice() : BigDecimal.ZERO;
                int qty = item.getQuantity() != null ? item.getQuantity() : 1;
                BigDecimal rate = item.getDiscountRate() != null ? item.getDiscountRate() : BigDecimal.valueOf(100);
                BigDecimal lineOriginal = price.multiply(BigDecimal.valueOf(qty));
                BigDecimal lineDiscount = lineOriginal.multiply(BigDecimal.ONE.subtract(rate.divide(BigDecimal.valueOf(100), 4, BigDecimal.ROUND_HALF_UP)));
                BigDecimal lineSubtotal = lineOriginal.subtract(lineDiscount);
                originalAmount = originalAmount.add(lineOriginal);
                discountAmount = discountAmount.add(lineDiscount);
                totalAmount = totalAmount.add(lineSubtotal);
                totalQuantity += qty;
            }
            existing.setOriginalAmount(originalAmount);
            existing.setDiscountAmount(discountAmount);
            existing.setTotalAmount(totalAmount);
            existing.setSalesAmount(totalAmount);
            existing.setTotalQuantity(totalQuantity);
        }

        this.updateById(existing);

        // 重插 items + payments（复用 submitReportV2 中的逻辑）
        Long reportId = dto.getId();
        if (simpleMode && dto.getTotalAmount() != null) {
            MerchantSalesItem item = new MerchantSalesItem();
            item.setReportId(reportId);
            item.setProductName("默认商品");
            item.setSalesType("OTHER");
            item.setUnitPrice(dto.getTotalAmount());
            item.setQuantity(1);
            item.setDiscountRate(BigDecimal.valueOf(100));
            item.setDiscountAmount(BigDecimal.ZERO);
            item.setSubtotal(dto.getTotalAmount());
            item.setRowNo(1);
            item.setCreateBy(existing.getReportedBy());
            item.setCreateTime(LocalDateTime.now());
            salesItemMapper.insert(item);

            MerchantSalesPayment payment = new MerchantSalesPayment();
            payment.setReportId(reportId);
            payment.setPaymentMethodCode("TOTAL");
            payment.setPaymentMethodName("合计");
            payment.setAmount(dto.getTotalAmount());
            payment.setCreateTime(LocalDateTime.now());
            salesPaymentMapper.insert(payment);
        } else if (!simpleMode) {
            int rowNo = 1;
            for (SalesItemDTO itemDTO : dto.getItems()) {
                MerchantSalesItem item = new MerchantSalesItem();
                item.setReportId(reportId);
                item.setProductId(itemDTO.getProductId());
                item.setSkuId(itemDTO.getSkuId());
                item.setRowNo(rowNo++);
                item.setCreateBy(existing.getReportedBy());
                item.setCreateTime(LocalDateTime.now());

                if (itemDTO.getProductId() != null) {
                    try {
                        MerchantProduct product = merchantProductService.getById(itemDTO.getProductId());
                        if (product != null) {
                            item.setProductName(product.getProductName());
                            item.setSkuCode(product.getProductCode());
                        }
                    } catch (Exception e) {
                        log.warn("查询商品信息失败", e);
                    }
                }

                BigDecimal price = itemDTO.getUnitPrice() != null ? itemDTO.getUnitPrice() : BigDecimal.ZERO;
                int qty = itemDTO.getQuantity() != null ? itemDTO.getQuantity() : 1;
                BigDecimal rate = itemDTO.getDiscountRate() != null ? itemDTO.getDiscountRate() : BigDecimal.valueOf(100);
                BigDecimal lineOriginal = price.multiply(BigDecimal.valueOf(qty));
                BigDecimal lineDiscount = lineOriginal.multiply(BigDecimal.ONE.subtract(rate.divide(BigDecimal.valueOf(100), 4, BigDecimal.ROUND_HALF_UP)));
                item.setUnitPrice(price);
                item.setQuantity(qty);
                item.setDiscountRate(rate);
                item.setDiscountAmount(lineDiscount);
                item.setSubtotal(lineOriginal.subtract(lineDiscount));
                item.setSalesType(itemDTO.getSalesType() != null ? itemDTO.getSalesType() : "OTHER");
                salesItemMapper.insert(item);
            }

            if (dto.getPayments() != null) {
                Map<String, String> paymentNameMap = new HashMap<>();
                for (SysPayInstrument m : getActivePaymentMethods()) {
                    paymentNameMap.put(m.getInstrumentCode(), m.getInstrumentName());
                }
                for (SalesPaymentDTO pDTO : dto.getPayments()) {
                    if (pDTO.getAmount() == null || pDTO.getAmount().compareTo(BigDecimal.ZERO) == 0) continue;
                    MerchantSalesPayment payment = new MerchantSalesPayment();
                    payment.setReportId(reportId);
                    payment.setPaymentMethodCode(pDTO.getPaymentMethodCode());
                    payment.setPaymentMethodName(paymentNameMap.getOrDefault(pDTO.getPaymentMethodCode(), pDTO.getPaymentMethodCode()));
                    payment.setAmount(pDTO.getAmount());
                    payment.setCreateTime(LocalDateTime.now());
                    salesPaymentMapper.insert(payment);
                }
            }
        }

        log.info("V2更新销售成功, id={}", reportId);
    }

    @Override
    public List<MerchantProduct> getProductsByContractId(Long contractId) {
        if (contractId == null) {
            return Collections.emptyList();
        }
        // 查询合同绑定的所有商品
        LambdaQueryWrapper<MerchantProductContract> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MerchantProductContract::getContractId, contractId)
               .eq(MerchantProductContract::getStatus, 1);
        List<MerchantProductContract> bindings = productContractService.list(wrapper);

        if (bindings.isEmpty()) {
            // 无绑定，尝试返回默认商品
            MerchantProduct defaultProduct = merchantProductService.getDefaultByContractId(contractId);
            return defaultProduct != null ? Collections.singletonList(defaultProduct) : Collections.emptyList();
        }

        List<Long> productIds = new ArrayList<>();
        for (MerchantProductContract b : bindings) {
            if (b.getProductId() != null) {
                productIds.add(b.getProductId());
            }
        }
        if (productIds.isEmpty()) {
            return Collections.emptyList();
        }
        return merchantProductService.listByIds(productIds);
    }

    @Override
    public List<SysPayInstrument> getActivePaymentMethods() {
        return payInstrumentMapper.selectList(
            new LambdaQueryWrapper<SysPayInstrument>()
                .eq(SysPayInstrument::getStatus, 1)
                .eq(SysPayInstrument::getIsSales, 1)
                .eq(SysPayInstrument::getDeleted, 0)
                .orderByAsc(SysPayInstrument::getSortOrder)
        );
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateReportItems(Long reportId, List<Map<String, Object>> itemsRaw) {
        salesItemMapper.delete(new LambdaQueryWrapper<MerchantSalesItem>()
                .eq(MerchantSalesItem::getReportId, reportId));
        for (Map<String, Object> itemMap : itemsRaw) {
            MerchantSalesItem item = new MerchantSalesItem();
            item.setReportId(reportId);
            item.setSalesType((String) itemMap.get("salesType"));
            Object qtyObj = itemMap.get("quantity");
            int qty = (qtyObj != null) ? new BigDecimal(qtyObj.toString()).intValue() : 1;
            item.setQuantity(qty);
            Object amountObj = itemMap.get("amount");
            BigDecimal amount = (amountObj != null) ? new BigDecimal(amountObj.toString()) : BigDecimal.ZERO;
            item.setUnitPrice(qty > 0 ? amount.divide(BigDecimal.valueOf(qty), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
            item.setSubtotal(amount);
            item.setDiscountRate(BigDecimal.valueOf(100));
            item.setProductName(buildProductName((String) itemMap.get("salesType")));
            salesItemMapper.insert(item);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateReportPayments(Long reportId, List<Map<String, Object>> paymentsRaw) {
        salesPaymentMapper.delete(new LambdaQueryWrapper<MerchantSalesPayment>()
                .eq(MerchantSalesPayment::getReportId, reportId));
        // 预加载支付方式名称映射
        Map<String, String> nameMap = new HashMap<String, String>();
        List<SysPayInstrument> instruments = payInstrumentMapper.selectList(null);
        for (SysPayInstrument inst : instruments) {
            nameMap.put(inst.getInstrumentCode(), inst.getInstrumentName());
        }
        for (Map<String, Object> pMap : paymentsRaw) {
            MerchantSalesPayment payment = new MerchantSalesPayment();
            payment.setReportId(reportId);
            String code = (String) pMap.get("paymentMethodCode");
            payment.setPaymentMethodCode(code);
            payment.setPaymentMethodName(nameMap.get(code) != null ? nameMap.get(code) : code);
            Object amtObj = pMap.get("amount");
            payment.setAmount(amtObj != null ? new BigDecimal(amtObj.toString()) : BigDecimal.ZERO);
            salesPaymentMapper.insert(payment);
        }
    }

    private String buildProductName(String salesType) {
        if (salesType == null) return "当日销售";
        if ("DINE_IN".equals(salesType)) return "堂食销售";
        if ("TAKEOUT".equals(salesType)) return "外卖销售";
        if ("GROUP_BUY".equals(salesType)) return "团购销售";
        if ("DELIVERY".equals(salesType)) return "配送销售";
        if ("ONLINE".equals(salesType)) return "线上销售";
        if ("OFFLINE".equals(salesType)) return "线下销售";
        return "其他销售";
    }
}
