package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.mapper.UtilityMeterReadingMapper;
import com.mallmanagesystem.service.*;
import com.mallmanagesystem.vo.UtilityReadingVO;
import com.mallmanagesystem.vo.UtilityStatisticsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class UtilityReadingServiceImpl extends ServiceImpl<UtilityMeterReadingMapper, UtilityMeterReading> implements IUtilityReadingService {

    private final IUtilityMeterService meterService;
    private final IUtilityPriceConfigService priceConfigService;
    private final IContractMonthlyFeeService monthlyFeeService;
    private final IBaseFeeItemService baseFeeItemService;
    private final IMerchantContractService contractService;

    // ======================== 查询 ========================

    @Override
    public Page<UtilityReadingVO> selectPage(Page<UtilityReadingVO> page, String meterType,
                                              String readingMonth, String status, String meterUsage, String keyword) {
        return baseMapper.selectReadingPage(page, meterType, readingMonth, status, meterUsage, keyword);
    }

    // ======================== 录入抄表 ========================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UtilityMeterReading submitReading(UtilityMeterReading reading) {
        UtilityMeter meter = meterService.getById(reading.getMeterId());
        if (meter == null || meter.getDeleted() == 1) {
            throw BusinessException.notFound("仪表不存在");
        }
        if (!"ACTIVE".equals(meter.getStatus())) {
            throw BusinessException.badRequest("仪表已停用或报废，无法抄表");
        }

        // 唯一性校验：同一仪表同月不能重复
        LambdaQueryWrapper<UtilityMeterReading> uw = new LambdaQueryWrapper<>();
        uw.eq(UtilityMeterReading::getMeterId, reading.getMeterId())
          .eq(UtilityMeterReading::getReadingMonth, reading.getReadingMonth())
          .eq(UtilityMeterReading::getDeleted, 0);
        if (this.count(uw) > 0) {
            throw BusinessException.badRequest("该仪表本月已有抄表记录");
        }

        // 获取上期读数
        BigDecimal previousReading = getLastReading(meter.getId(), reading.getReadingMonth());
        reading.setPreviousReading(previousReading);

        // 计算用量
        BigDecimal multiplier = meter.getMultiplier() != null ? meter.getMultiplier() : BigDecimal.ONE;
        reading.setMultiplier(multiplier);
        BigDecimal usageAmount = reading.getCurrentReading().subtract(previousReading).multiply(multiplier);
        reading.setUsageAmount(usageAmount.setScale(2, RoundingMode.HALF_UP));

        // 获取单价
        BigDecimal unitPrice = resolveUnitPrice(meter, reading.getReadingMonth());
        reading.setUnitPrice(unitPrice);

        // 计算费用
        BigDecimal feeAmount = usageAmount.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
        reading.setFeeAmount(feeAmount);

        // 快照关联信息
        reading.setShopId(meter.getShopId());
        reading.setContractId(meter.getContractId());
        reading.setMerchantId(meter.getMerchantId());
        reading.setMeterType(meter.getMeterType());
        reading.setMeterUsage(meter.getMeterUsage());

        if (reading.getReadingSource() == null) {
            reading.setReadingSource("MANUAL");
        }
        if (reading.getReader() == null) {
            reading.setReader(getCurrentUsername());
        }
        reading.setStatus("PENDING");
        reading.setDeleted(0);

        // 异常校验
        checkAbnormal(reading, meter);

        this.save(reading);
        log.info("抄表提交: meterId={}, month={}, usage={}, fee={}", meter.getId(), reading.getReadingMonth(), usageAmount, feeAmount);
        return reading;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<UtilityMeterReading> batchSubmit(List<UtilityMeterReading> readings) {
        List<UtilityMeterReading> results = new ArrayList<>();
        for (UtilityMeterReading reading : readings) {
            try {
                results.add(submitReading(reading));
            } catch (Exception e) {
                log.warn("批量抄表失败: meterId={}, error={}", reading.getMeterId(), e.getMessage());
                throw e;
            }
        }
        return results;
    }

    // ======================== 确认 ========================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmReading(Long id) {
        UtilityMeterReading reading = this.getById(id);
        if (reading == null || reading.getDeleted() == 1) {
            throw BusinessException.notFound("抄表记录不存在");
        }
        if (!"PENDING".equals(reading.getStatus())) {
            throw BusinessException.badRequest("只有待确认的记录可以确认");
        }
        // 异常记录需要填写异常原因
        if (reading.getIsAbnormal() != null && reading.getIsAbnormal() == 1
                && (reading.getAbnormalReason() == null || reading.getAbnormalReason().isEmpty())) {
            throw BusinessException.badRequest("异常记录需要填写异常原因后才能确认");
        }
        reading.setStatus("CONFIRMED");
        this.updateById(reading);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchConfirm(List<Long> ids) {
        for (Long id : ids) {
            try {
                confirmReading(id);
            } catch (BusinessException e) {
                log.warn("批量确认跳过: id={}, reason={}", id, e.getMessage());
            }
        }
    }

    // ======================== 生成费用 ========================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void generateFee(Long readingId) {
        UtilityMeterReading reading = this.getById(readingId);
        if (reading == null || reading.getDeleted() == 1) {
            throw BusinessException.notFound("抄表记录不存在");
        }
        if ("FEE_GENERATED".equals(reading.getStatus())) {
            throw BusinessException.badRequest("该记录已生成费用");
        }
        if ("PENDING".equals(reading.getStatus())) {
            throw BusinessException.badRequest("请先确认抄表记录");
        }

        // 自用表：直接生成一条费用
        if ("PRIVATE".equals(reading.getMeterUsage())) {
            if (reading.getContractId() == null) {
                throw BusinessException.badRequest("该仪表未关联合同，无法生成费用");
            }
            ContractMonthlyFee fee = createFeeFromReading(reading, reading.getContractId(),
                    reading.getFeeAmount(), "NORMAL");
            reading.setMonthlyFeeId(fee.getId());
        }
        // 公区表：提示使用公摊计算
        if ("PUBLIC".equals(reading.getMeterUsage())) {
            throw BusinessException.badRequest("公区仪表请使用公摊计算功能");
        }

        reading.setStatus("FEE_GENERATED");
        this.updateById(reading);
        log.info("费用已生成: readingId={}, feeAmount={}", readingId, reading.getFeeAmount());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchGenerateFee(List<Long> ids) {
        for (Long id : ids) {
            try {
                generateFee(id);
            } catch (BusinessException e) {
                log.warn("批量生成费用跳过: id={}, reason={}", id, e.getMessage());
            }
        }
    }

    // ======================== 公摊计算 ========================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int calculateShare(Long publicReadingId) {
        UtilityMeterReading publicReading = this.getById(publicReadingId);
        if (publicReading == null || publicReading.getDeleted() == 1) {
            throw BusinessException.notFound("抄表记录不存在");
        }
        if (!"PUBLIC".equals(publicReading.getMeterUsage())) {
            throw BusinessException.badRequest("只有公区仪表可以计算公摊");
        }
        if (!"CONFIRMED".equals(publicReading.getStatus())) {
            throw BusinessException.badRequest("请先确认公区抄表记录");
        }

        UtilityMeter publicMeter = meterService.getById(publicReading.getMeterId());
        if (publicMeter == null) {
            throw BusinessException.notFound("公区仪表不存在");
        }

        // 查询分摊范围内的商户自用表
        List<UtilityMeter> privateMeters = meterService.getPrivateMetersInScope(publicMeter);
        if (privateMeters.isEmpty()) {
            throw BusinessException.badRequest("分摊范围内没有有效的商户自用表");
        }

        BigDecimal totalFee = publicReading.getFeeAmount();
        String shareMethod = publicMeter.getShareMethod() != null ? publicMeter.getShareMethod() : "BY_AREA";
        String readingMonth = publicReading.getReadingMonth();
        String meterType = publicMeter.getMeterType();

        // 计算各商户分摊份额
        Map<Long, BigDecimal> shareMap = new LinkedHashMap<>(); // contractId → shareAmount

        switch (shareMethod) {
            case "BY_AREA":
                shareMap = calculateByArea(privateMeters, totalFee);
                break;
            case "BY_USAGE":
                shareMap = calculateByUsage(privateMeters, totalFee, readingMonth, meterType);
                break;
            case "EQUAL":
                shareMap = calculateEqual(privateMeters, totalFee);
                break;
            default:
                shareMap = calculateByArea(privateMeters, totalFee);
        }

        // 为每个商户生成公摊费用
        int count = 0;
        for (Map.Entry<Long, BigDecimal> entry : shareMap.entrySet()) {
            Long contractId = entry.getKey();
            BigDecimal amount = entry.getValue();
            if (amount.compareTo(BigDecimal.ZERO) > 0) {
                createFeeFromReading(publicReading, contractId, amount, "SHARED");
                count++;
            }
        }

        publicReading.setStatus("FEE_GENERATED");
        this.updateById(publicReading);

        log.info("公摊计算完成: readingId={}, shareMethod={}, merchants={}, totalFee={}",
                publicReadingId, shareMethod, count, totalFee);
        return count;
    }

    // ======================== 导入 ========================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importReadings(List<Map<String, String>> dataRows) {
        int successCount = 0;
        int failCount = 0;
        List<String> errors = new ArrayList<>();

        for (int i = 0; i < dataRows.size(); i++) {
            Map<String, String> row = dataRows.get(i);
            int rowNum = i + 2; // Excel行号（含表头）
            try {
                String meterCode = row.get("meterCode");
                String readingMonth = row.get("readingMonth");
                String currentReadingStr = row.get("currentReading");

                if (meterCode == null || meterCode.isEmpty()) {
                    errors.add("第" + rowNum + "行: 表号不能为空");
                    failCount++;
                    continue;
                }

                // 查找仪表
                LambdaQueryWrapper<UtilityMeter> mw = new LambdaQueryWrapper<>();
                mw.eq(UtilityMeter::getMeterCode, meterCode).eq(UtilityMeter::getDeleted, 0)
                  .eq(UtilityMeter::getStatus, "ACTIVE");
                UtilityMeter meter = meterService.getOne(mw);
                if (meter == null) {
                    errors.add("第" + rowNum + "行: 表号 " + meterCode + " 不存在或已停用");
                    failCount++;
                    continue;
                }

                BigDecimal currentReading;
                try {
                    currentReading = new BigDecimal(currentReadingStr);
                } catch (Exception e) {
                    errors.add("第" + rowNum + "行: 本期读数格式错误");
                    failCount++;
                    continue;
                }

                UtilityMeterReading reading = new UtilityMeterReading();
                reading.setMeterId(meter.getId());
                reading.setReadingMonth(readingMonth);
                reading.setCurrentReading(currentReading);
                reading.setReadingSource("IMPORT");
                reading.setReader(getCurrentUsername());

                String remarkStr = row.get("remark");
                if (remarkStr != null && !remarkStr.isEmpty()) {
                    reading.setRemark(remarkStr);
                }

                submitReading(reading);
                successCount++;
            } catch (BusinessException e) {
                errors.add("第" + rowNum + "行: " + e.getMessage());
                failCount++;
            } catch (Exception e) {
                errors.add("第" + rowNum + "行: " + e.getMessage());
                failCount++;
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("successCount", successCount);
        result.put("failCount", failCount);
        result.put("errors", errors);
        return result;
    }

    // ======================== 统计 ========================

    @Override
    public UtilityStatisticsVO getStatistics(String readingMonth, String meterType) {
        UtilityStatisticsVO vo = new UtilityStatisticsVO();

        LambdaQueryWrapper<UtilityMeterReading> base = new LambdaQueryWrapper<>();
        base.eq(UtilityMeterReading::getDeleted, 0);
        if (readingMonth != null && !readingMonth.isEmpty()) {
            base.eq(UtilityMeterReading::getReadingMonth, readingMonth);
        }
        if (meterType != null && !meterType.isEmpty()) {
            base.eq(UtilityMeterReading::getMeterType, meterType);
        }

        // 各状态数量
        LambdaQueryWrapper<UtilityMeterReading> pw = base.clone();
        pw.eq(UtilityMeterReading::getStatus, "PENDING");
        vo.setPendingCount((int) this.count(pw));

        LambdaQueryWrapper<UtilityMeterReading> cw = base.clone();
        cw.eq(UtilityMeterReading::getStatus, "CONFIRMED");
        vo.setConfirmedCount((int) this.count(cw));

        LambdaQueryWrapper<UtilityMeterReading> fw = base.clone();
        fw.eq(UtilityMeterReading::getStatus, "FEE_GENERATED");
        vo.setFeeGeneratedCount((int) this.count(fw));

        LambdaQueryWrapper<UtilityMeterReading> aw = base.clone();
        aw.eq(UtilityMeterReading::getIsAbnormal, 1);
        vo.setAbnormalCount((int) this.count(aw));

        // 总用量和总费用
        List<UtilityMeterReading> allReadings = this.list(base);
        BigDecimal totalUsage = BigDecimal.ZERO;
        BigDecimal totalFee = BigDecimal.ZERO;
        for (UtilityMeterReading r : allReadings) {
            if (r.getUsageAmount() != null) totalUsage = totalUsage.add(r.getUsageAmount());
            if (r.getFeeAmount() != null) totalFee = totalFee.add(r.getFeeAmount());
        }
        vo.setTotalUsage(totalUsage);
        vo.setTotalFeeAmount(totalFee);

        return vo;
    }

    // ======================== 内部方法 ========================

    /**
     * 获取仪表上期读数（上月的 current_reading，无则取 initial_reading）
     */
    private BigDecimal getLastReading(Long meterId, String readingMonth) {
        LambdaQueryWrapper<UtilityMeterReading> w = new LambdaQueryWrapper<>();
        w.eq(UtilityMeterReading::getMeterId, meterId)
         .eq(UtilityMeterReading::getDeleted, 0)
         .lt(UtilityMeterReading::getReadingMonth, readingMonth)
         .orderByDesc(UtilityMeterReading::getReadingMonth)
         .last("LIMIT 1");
        UtilityMeterReading last = this.getOne(w);
        if (last != null) {
            return last.getCurrentReading();
        }
        // 无历史记录则取初始读数
        UtilityMeter meter = meterService.getById(meterId);
        return meter != null && meter.getInitialReading() != null ? meter.getInitialReading() : BigDecimal.ZERO;
    }

    /**
     * 确定单价：仪表自定义 > 全局配置
     */
    private BigDecimal resolveUnitPrice(UtilityMeter meter, String readingMonth) {
        if (meter.getUnitPrice() != null && meter.getUnitPrice().compareTo(BigDecimal.ZERO) > 0) {
            return meter.getUnitPrice();
        }
        BigDecimal globalPrice = priceConfigService.getEffectivePrice(meter.getMeterType(), readingMonth);
        if (globalPrice != null) {
            return globalPrice;
        }
        throw BusinessException.badRequest("未配置" + meter.getMeterType() + "的单价");
    }

    /**
     * 异常校验
     */
    private void checkAbnormal(UtilityMeterReading reading, UtilityMeter meter) {
        reading.setIsAbnormal(0);

        // 负用量
        if (reading.getUsageAmount().compareTo(BigDecimal.ZERO) < 0) {
            reading.setIsAbnormal(1);
            reading.setAbnormalReason("用量为负值（本期读数小于上期读数）");
            return;
        }

        // 用量突增（>上月3倍，需有上月数据）
        LambdaQueryWrapper<UtilityMeterReading> w = new LambdaQueryWrapper<>();
        w.eq(UtilityMeterReading::getMeterId, meter.getId())
         .eq(UtilityMeterReading::getDeleted, 0)
         .lt(UtilityMeterReading::getReadingMonth, reading.getReadingMonth())
         .orderByDesc(UtilityMeterReading::getReadingMonth)
         .last("LIMIT 1");
        UtilityMeterReading lastReading = this.getOne(w);
        if (lastReading != null && lastReading.getUsageAmount() != null
                && lastReading.getUsageAmount().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal threshold = lastReading.getUsageAmount().multiply(BigDecimal.valueOf(3));
            if (reading.getUsageAmount().compareTo(threshold) > 0) {
                reading.setIsAbnormal(1);
                reading.setAbnormalReason("用量突增（超过上月3倍）");
            }
        }
    }

    /**
     * 从抄表记录创建月度费用
     */
    private ContractMonthlyFee createFeeFromReading(UtilityMeterReading reading, Long contractId,
                                                      BigDecimal amount, String feeType) {
        // 根据 meterType 找到对应的 baseFeeItem
        String itemCode = mapMeterTypeToFeeItemCode(reading.getMeterType());
        BaseFeeItem feeItem = baseFeeItemService.getByItemCode(itemCode);
        Long feeItemId = feeItem != null ? feeItem.getId() : null;
        String feeItemName = feeItem != null ? feeItem.getItemName() : reading.getMeterType() + "费";

        ContractMonthlyFee fee = new ContractMonthlyFee();
        fee.setContractId(contractId);
        fee.setFeeSource("METER");
        fee.setFeeType(feeType);
        fee.setYearMonth(reading.getReadingMonth());
        fee.setFeeItemId(feeItemId);
        fee.setFeeItemName(feeItemName);
        fee.setCalcType("METER_READING");
        fee.setOriginalAmount(amount);
        fee.setActualAmount(amount);
        fee.setDiscountRate(BigDecimal.valueOf(100));
        fee.setIsFree(0);
        fee.setIsIncreaseApplied(0);
        fee.setStatus("CONFIRMED");
        fee.setPaidAmount(BigDecimal.ZERO);
        fee.setIsRefundable(0);
        fee.setRefundStatus("NONE");
        fee.setDeleted(0);

        // 备注
        String usageInfo = "SHARED".equals(feeType) ? "公摊" : "自用";
        fee.setRemark(usageInfo + "抄表: " + reading.getPreviousReading() + "→" + reading.getCurrentReading()
                + ", 用量" + reading.getUsageAmount() + ", 单价" + reading.getUnitPrice());

        monthlyFeeService.save(fee);
        return fee;
    }

    private String mapMeterTypeToFeeItemCode(String meterType) {
        if ("WATER".equals(meterType)) return "WATER_FEE";
        if ("ELECTRIC".equals(meterType)) return "ELEC_FEE";
        if ("GAS".equals(meterType)) return "GAS_FEE";
        return meterType + "_FEE";
    }

    // ======================== 公摊计算方法 ========================

    private Map<Long, BigDecimal> calculateByArea(List<UtilityMeter> privateMeters, BigDecimal totalFee) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        BigDecimal totalArea = BigDecimal.ZERO;
        Map<Long, BigDecimal> contractAreas = new LinkedHashMap<>();

        for (UtilityMeter m : privateMeters) {
            if (m.getContractId() == null) continue;
            MerchantContract contract = contractService.getById(m.getContractId());
            if (contract != null && contract.getLeaseArea() != null) {
                BigDecimal area = contract.getLeaseArea();
                contractAreas.put(m.getContractId(), area);
                totalArea = totalArea.add(area);
            }
        }

        if (totalArea.compareTo(BigDecimal.ZERO) <= 0) return result;

        BigDecimal allocated = BigDecimal.ZERO;
        List<Long> contractIds = new ArrayList<>(contractAreas.keySet());
        for (int i = 0; i < contractIds.size(); i++) {
            Long cid = contractIds.get(i);
            BigDecimal area = contractAreas.get(cid);
            BigDecimal share;
            if (i == contractIds.size() - 1) {
                share = totalFee.subtract(allocated); // 最后一个用减法，避免精度丢失
            } else {
                share = totalFee.multiply(area).divide(totalArea, 2, RoundingMode.HALF_UP);
            }
            result.put(cid, share);
            allocated = allocated.add(share);
        }
        return result;
    }

    private Map<Long, BigDecimal> calculateByUsage(List<UtilityMeter> privateMeters, BigDecimal totalFee,
                                                     String readingMonth, String meterType) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        BigDecimal totalUsage = BigDecimal.ZERO;
        Map<Long, BigDecimal> contractUsages = new LinkedHashMap<>();

        for (UtilityMeter m : privateMeters) {
            if (m.getContractId() == null || m.getShopId() == null) continue;
            BigDecimal usage = baseMapper.sumUsageByShopAndMonth(m.getShopId(), readingMonth, meterType);
            if (usage != null && usage.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal existing = contractUsages.get(m.getContractId());
                if (existing != null) {
                    usage = existing.add(usage);
                }
                contractUsages.put(m.getContractId(), usage);
                totalUsage = totalUsage.add(usage);
            }
        }

        if (totalUsage.compareTo(BigDecimal.ZERO) <= 0) {
            // 无用量数据时回退到按面积
            return calculateByArea(privateMeters, totalFee);
        }

        BigDecimal allocated = BigDecimal.ZERO;
        List<Long> contractIds = new ArrayList<>(contractUsages.keySet());
        for (int i = 0; i < contractIds.size(); i++) {
            Long cid = contractIds.get(i);
            BigDecimal usage = contractUsages.get(cid);
            BigDecimal share;
            if (i == contractIds.size() - 1) {
                share = totalFee.subtract(allocated);
            } else {
                share = totalFee.multiply(usage).divide(totalUsage, 2, RoundingMode.HALF_UP);
            }
            result.put(cid, share);
            allocated = allocated.add(share);
        }
        return result;
    }

    private Map<Long, BigDecimal> calculateEqual(List<UtilityMeter> privateMeters, BigDecimal totalFee) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        Set<Long> contractIds = new LinkedHashSet<>();
        for (UtilityMeter m : privateMeters) {
            if (m.getContractId() != null) {
                contractIds.add(m.getContractId());
            }
        }
        if (contractIds.isEmpty()) return result;

        int count = contractIds.size();
        BigDecimal share = totalFee.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
        BigDecimal allocated = BigDecimal.ZERO;
        List<Long> idList = new ArrayList<>(contractIds);
        for (int i = 0; i < idList.size(); i++) {
            BigDecimal amount;
            if (i == idList.size() - 1) {
                amount = totalFee.subtract(allocated);
            } else {
                amount = share;
            }
            result.put(idList.get(i), amount);
            allocated = allocated.add(amount);
        }
        return result;
    }

    private String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "system";
    }
}
