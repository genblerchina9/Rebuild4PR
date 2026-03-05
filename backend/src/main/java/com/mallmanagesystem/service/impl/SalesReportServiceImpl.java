package com.mallmanagesystem.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.dto.SalesImportDTO;
import com.mallmanagesystem.dto.SalesImportResultDTO;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.entity.MerchantSalesReport;
import com.mallmanagesystem.mapper.MerchantSalesReportMapper;
import com.mallmanagesystem.service.ISalesReportService;
import com.mallmanagesystem.service.IContractMonthlyFeeService;
import com.mallmanagesystem.service.IMerchantContractService;
import com.mallmanagesystem.service.IMerchantProductService;
import com.mallmanagesystem.service.IAssetShopService;
import com.mallmanagesystem.service.IMerchantAccountService;
import com.mallmanagesystem.service.IMerchantInfoService;
import com.mallmanagesystem.notification.NotificationHelper;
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
    private final IMerchantContractService merchantContractService;
    private final IMerchantProductService merchantProductService;
    private final IAssetShopService assetShopService;
    private final IMerchantInfoService merchantInfoService;
    private final NotificationHelper notificationHelper;
    private final IMerchantAccountService merchantAccountService;

    @Value("${system.upload-path:D:/upload}")
    private String uploadPath;

    @Lazy
    @Autowired
    private IContractMonthlyFeeService monthlyFeeService;

    // 临时存储校验通过的数据
    private final Map<String, List<SalesImportDTO>> importCache = new ConcurrentHashMap<>();

    @Override
    public IPage<MerchantSalesReport> selectPage(Page<MerchantSalesReport> page, MerchantSalesReport query, String keyword) {
        return salesReportMapper.selectReportPage(page, query, keyword);
    }

    @Override
    public MerchantSalesReport getReportDetail(Long id) {
        return salesReportMapper.selectReportDetail(id);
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

            // 校验同一商户同一月份不能有 PENDING 或 APPROVED 状态的记录
            long existCount = this.count(new LambdaQueryWrapper<MerchantSalesReport>()
                    .eq(MerchantSalesReport::getMerchantId, report.getMerchantId())
                    .eq(MerchantSalesReport::getReportMonth, report.getReportMonth())
                    .in(MerchantSalesReport::getStatus, "PENDING", "APPROVED")
                    .eq(MerchantSalesReport::getDeleted, 0));
            if (existCount > 0) {
                throw BusinessException.badRequest("该商户本月已存在待审核或已通过的上报记录");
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
}
