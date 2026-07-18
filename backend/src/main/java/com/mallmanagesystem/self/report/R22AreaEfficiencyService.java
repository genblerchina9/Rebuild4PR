package com.mallmanagesystem.self.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.entity.SalesRecord;
import com.mallmanagesystem.joint.entity.JointContract;
import com.mallmanagesystem.joint.mapper.JointContractMapper;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.mapper.MerchantContractMapper;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.mapper.SalesRecordMapper;
import com.mallmanagesystem.self.report.dto.R22QueryDTO;
import com.mallmanagesystem.self.report.vo.R22AreaEfficiencyVO;
import com.mallmanagesystem.common.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;

/**
 * R22 坪效综合分析报表服务
 * 用于分析铺位的销售坪效、租金坪效和综合坪效
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class R22AreaEfficiencyService {

    private final AssetShopMapper assetShopMapper;
    private final SalesRecordMapper salesRecordMapper;
    private final MerchantContractMapper merchantContractMapper;
    private final MerchantInfoMapper merchantInfoMapper;
    private final JointContractMapper jointContractMapper;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * 查询坪效综合分析报表
     */
    public PageResult<R22AreaEfficiencyVO> queryAreaEfficiency(R22QueryDTO queryDTO) {
        log.info("查询坪效综合分析报表，参数：{}", queryDTO);

        // 1. 构建查询条件获取铺位列表
        LambdaQueryWrapper<AssetShop> shopWrapper = new LambdaQueryWrapper<>();
        if (queryDTO.getFloorId() != null) {
            shopWrapper.eq(AssetShop::getFloorId, queryDTO.getFloorId());
        }
        if (queryDTO.getShopType() != null) {
            shopWrapper.eq(AssetShop::getShopType, queryDTO.getShopType());
        }
        shopWrapper.eq(AssetShop::getStatus, "RENTED");
        shopWrapper.eq(AssetShop::getDeleted, 0);

        List<AssetShop> shops = assetShopMapper.selectList(shopWrapper);
        log.info("查询到 {} 个铺位", shops.size());

        // 解析日期范围
        LocalDate startDate = null;
        LocalDate endDate = null;
        try {
            if (queryDTO.getStartDate() != null) {
                startDate = LocalDate.parse(queryDTO.getStartDate(), DATE_FORMATTER);
            }
            if (queryDTO.getEndDate() != null) {
                endDate = LocalDate.parse(queryDTO.getEndDate(), DATE_FORMATTER);
            }
        } catch (Exception e) {
            log.error("日期解析失败", e);
            return new PageResult<>(new ArrayList<R22AreaEfficiencyVO>(), 0L,
                queryDTO.getPageSize().longValue(), queryDTO.getPageNum().longValue());
        }

        // 2. 批量查询销售记录
        List<Long> shopIds = shops.stream().map(AssetShop::getId).collect(Collectors.toList());
        Map<Long, List<SalesRecord>> shopSalesMap = new HashMap<>();
        if (!shopIds.isEmpty()) {
            LambdaQueryWrapper<SalesRecord> salesWrapper = new LambdaQueryWrapper<>();
            salesWrapper.in(SalesRecord::getShopId, shopIds);
            salesWrapper.eq(SalesRecord::getStatus, "CONFIRMED");
            salesWrapper.eq(SalesRecord::getDeleted, 0);

            if (startDate != null) {
                salesWrapper.ge(SalesRecord::getTransactionTime, startDate.atStartOfDay());
            }
            if (endDate != null) {
                salesWrapper.le(SalesRecord::getTransactionTime, endDate.atTime(23, 59, 59));
            }

            List<SalesRecord> salesRecords = salesRecordMapper.selectList(salesWrapper);
            shopSalesMap = salesRecords.stream().collect(Collectors.groupingBy(SalesRecord::getShopId));
            log.info("查询到 {} 条销售记录", salesRecords.size());
        }

        // 3. 查询租金收入（通过 SalesRecord 中 businessType=RENTAL 的记录）
        Map<Long, BigDecimal> shopRentMap = new HashMap<>();
        if (!shopIds.isEmpty()) {
            LambdaQueryWrapper<SalesRecord> rentWrapper = new LambdaQueryWrapper<>();
            rentWrapper.in(SalesRecord::getShopId, shopIds);
            rentWrapper.eq(SalesRecord::getBusinessType, "RENTAL");
            rentWrapper.eq(SalesRecord::getStatus, "CONFIRMED");
            rentWrapper.eq(SalesRecord::getDeleted, 0);

            if (startDate != null) {
                rentWrapper.ge(SalesRecord::getTransactionTime, startDate.atStartOfDay());
            }
            if (endDate != null) {
                rentWrapper.le(SalesRecord::getTransactionTime, endDate.atTime(23, 59, 59));
            }

            List<SalesRecord> rentRecords = salesRecordMapper.selectList(rentWrapper);
            for (SalesRecord r : rentRecords) {
                Long shopId = r.getShopId();
                BigDecimal amt = r.getGrossAmount() != null ? r.getGrossAmount() : BigDecimal.ZERO;
                shopRentMap.put(shopId, shopRentMap.containsKey(shopId)
                        ? shopRentMap.get(shopId).add(amt) : amt);
            }
            log.info("查询到 {} 条租金销售记录", rentRecords.size());
        }

        // 4. 批量查询铺位对应的合同 → 商户名称和经营模式
        Map<Long, String> shopMerchantNameMap = new HashMap<>();
        Map<Long, String> shopOperationModeMap = new HashMap<>();
        if (!shopIds.isEmpty()) {
            // 查有效合同：asset_id 匹配铺位，合同状态为执行中
            LambdaQueryWrapper<MerchantContract> contractWrapper = new LambdaQueryWrapper<>();
            contractWrapper.in(MerchantContract::getAssetId, shopIds)
                    .eq(MerchantContract::getDeleted, 0)
                    .in(MerchantContract::getContractStatus, "EXECUTING", "ACTIVE")
                    .orderByDesc(MerchantContract::getCreateTime);
            List<MerchantContract> contracts = merchantContractMapper.selectList(contractWrapper);

            // 收集 merchantId 用于批量查商户名
            Set<Long> merchantIds = new HashSet<>();
            for (MerchantContract c : contracts) {
                if (c.getMerchantId() != null) {
                    merchantIds.add(c.getMerchantId());
                }
            }
            Map<Long, String> merchantNameMap = new HashMap<>();
            if (!merchantIds.isEmpty()) {
                List<MerchantInfo> merchants = merchantInfoMapper.selectBatchIds(merchantIds);
                for (MerchantInfo m : merchants) {
                    merchantNameMap.put(m.getId(), m.getMerchantName());
                }
            }

            // 查联营合同 → 确定经营模式（有联营合同=JOINT，否则=RENTAL）
            Set<Long> jointMerchantIds = new HashSet<>();
            if (!merchantIds.isEmpty()) {
                LambdaQueryWrapper<JointContract> jointWrapper = new LambdaQueryWrapper<>();
                jointWrapper.in(JointContract::getMerchantId, merchantIds)
                        .eq(JointContract::getAssetType, "SHOP");
                List<JointContract> jointContracts = jointContractMapper.selectList(jointWrapper);
                for (JointContract jc : jointContracts) {
                    jointMerchantIds.add(jc.getMerchantId());
                }
            }

            // 每个铺位取最新合同（第一条匹配的）
            Set<Long> assigned = new HashSet<>();
            for (MerchantContract c : contracts) {
                if (c.getAssetId() != null && !assigned.contains(c.getAssetId())) {
                    assigned.add(c.getAssetId());
                    shopMerchantNameMap.put(c.getAssetId(),
                            merchantNameMap.getOrDefault(c.getMerchantId(), ""));
                    // 通过是否有关联联营合同判断经营模式
                    if (c.getMerchantId() != null && jointMerchantIds.contains(c.getMerchantId())) {
                        shopOperationModeMap.put(c.getAssetId(), "JOINT");
                    } else {
                        shopOperationModeMap.put(c.getAssetId(), "RENTAL");
                    }
                }
            }
        }

        // 5. 组装VO数据
        List<R22AreaEfficiencyVO> voList = new ArrayList<>();
        for (AssetShop shop : shops) {
            // 跳过面积为空或0的铺位
            if (shop.getArea() == null || shop.getArea().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            List<SalesRecord> salesRecords = shopSalesMap.get(shop.getId());
            BigDecimal monthlySales = BigDecimal.ZERO;
            BigDecimal monthlyRent = shopRentMap.getOrDefault(shop.getId(), BigDecimal.ZERO);
            if (salesRecords != null && !salesRecords.isEmpty()) {
                monthlySales = salesRecords.stream()
                    .map(r -> r.getGrossAmount() != null ? r.getGrossAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            }

            R22AreaEfficiencyVO vo = new R22AreaEfficiencyVO();
            vo.setShopId(shop.getId());
            vo.setShopCode(shop.getShopCode());
            vo.setShopName(shop.getShopName());
            vo.setArea(shop.getArea());

            // 经营模式：从合同→联营合同判断（JOINT/RENTAL）
            String operationMode = shopOperationModeMap.getOrDefault(shop.getId(), "RENTAL");

            // 如果查询指定了经营模式，过滤不匹配的记录
            if (queryDTO.getBusinessType() != null && !queryDTO.getBusinessType().equals(operationMode)) {
                continue;
            }

            vo.setBusinessType(operationMode);
            vo.setBusinessTypeName(getOperationModeName(operationMode));
            vo.setMerchantName(shopMerchantNameMap.getOrDefault(shop.getId(), ""));
            vo.setMonthlySales(monthlySales);
            vo.setMonthlyRent(monthlyRent);

            // 计算坪效指标
            BigDecimal area = shop.getArea();

            // 销售坪效 = 销售额 / 面积
            if (monthlySales.compareTo(BigDecimal.ZERO) > 0) {
                vo.setSalesPerSqm(monthlySales.divide(area, 2, RoundingMode.HALF_UP));
            } else {
                vo.setSalesPerSqm(BigDecimal.ZERO);
            }

            // 租金坪效 = 租金 / 面积
            if (monthlyRent.compareTo(BigDecimal.ZERO) > 0) {
                vo.setRentPerSqm(monthlyRent.divide(area, 2, RoundingMode.HALF_UP));
            } else {
                vo.setRentPerSqm(BigDecimal.ZERO);
            }

            // 综合坪效 = (销售额 + 租金) / 面积
            BigDecimal totalRevenue = monthlySales.add(monthlyRent);
            if (totalRevenue.compareTo(BigDecimal.ZERO) > 0) {
                vo.setRevenuePerSqm(totalRevenue.divide(area, 2, RoundingMode.HALF_UP));
            } else {
                vo.setRevenuePerSqm(BigDecimal.ZERO);
            }

            voList.add(vo);
        }

        log.info("生成 {} 条坪效分析记录", voList.size());

        // 5. 手动分页
        int total = voList.size();
        int pageNum = queryDTO.getPageNum();
        int pageSize = queryDTO.getPageSize();
        int fromIndex = (pageNum - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);

        List<R22AreaEfficiencyVO> pageData = new ArrayList<>();
        if (fromIndex < total) {
            pageData = voList.subList(fromIndex, toIndex);
        }

        return new PageResult<>(pageData, (long) total, (long) pageSize, (long) pageNum);
    }

    private String getOperationModeName(String operationMode) {
        if (operationMode == null) return "未知";
        switch (operationMode) {
            case "JOINT": return "联营";
            case "SELF_OPERATED": return "自营";
            case "RENTAL": return "租赁";
            default: return operationMode;
        }
    }
}
