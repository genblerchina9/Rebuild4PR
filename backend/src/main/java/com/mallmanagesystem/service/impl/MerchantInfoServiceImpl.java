package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.entity.MerchantInfoBrandRel;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.mapper.MerchantInfoBrandRelMapper;
import com.mallmanagesystem.service.ICodeRuleService;
import com.mallmanagesystem.service.IMerchantInfoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 商户信息Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantInfoServiceImpl extends ServiceImpl<MerchantInfoMapper, MerchantInfo> implements IMerchantInfoService {

    private final MerchantInfoMapper merchantInfoMapper;
    private final MerchantInfoBrandRelMapper merchantInfoBrandRelMapper;
    private final ICodeRuleService codeRuleService;

    @Override
    public PageResult<MerchantInfo> getMerchantPage(Integer page, Integer size, String keyword, String status) {
        try {
            LambdaQueryWrapper<MerchantInfo> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantInfo::getDeleted, 0);

            // 关键词搜索
            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                    .like(MerchantInfo::getMerchantName, keyword)
                    .or()
                    .like(MerchantInfo::getMerchantCode, keyword)
                    .or()
                    .like(MerchantInfo::getContactPerson, keyword)
                    .or()
                    .like(MerchantInfo::getLegalPerson, keyword)
                );
            }

            // 状态筛选
            if (StringUtils.hasText(status)) {
                queryWrapper.eq(MerchantInfo::getMerchantStatus, status);
            }

            // 排序
            queryWrapper.orderByAsc(MerchantInfo::getSortOrder)
                      .orderByDesc(MerchantInfo::getCreateTime);

            // 分页查询
            IPage<MerchantInfo> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询商户列表失败", e);
            throw BusinessException.systemError("查询商户列表失败");
        }
    }

    @Override
    public List<MerchantInfo> getAllMerchants() {
        try {
            LambdaQueryWrapper<MerchantInfo> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantInfo::getDeleted, 0)
                      .orderByAsc(MerchantInfo::getSortOrder)
                      .orderByDesc(MerchantInfo::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有商户列表失败", e);
            throw BusinessException.systemError("获取商户列表失败");
        }
    }

    @Override
    public MerchantInfo getMerchantById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("商户ID不能为空");
            }

            MerchantInfo merchant = this.getById(id);
            if (merchant == null || merchant.getDeleted() == 1) {
                throw BusinessException.notFound("商户不存在");
            }

            return merchant;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取商户详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取商户详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createMerchant(MerchantInfo merchant) {
        try {
            if (merchant == null) {
                throw BusinessException.badRequest("商户信息不能为空");
            }

            // 验证必填字段
            if (!StringUtils.hasText(merchant.getMerchantName())) {
                throw BusinessException.badRequest("商户名称不能为空");
            }
            if (merchant.getIndustryId() == null) {
                throw BusinessException.badRequest("所属行业不能为空");
            }

            // 商户编码为空时自动生成（最多重试3次避免序列不同步导致冲突）
            if (!StringUtils.hasText(merchant.getMerchantCode())) {
                int retry = 0;
                while (retry < 3) {
                    try {
                        String autoCode = codeRuleService.generateNextCode("MERCHANT");
                        if (!checkMerchantCodeExists(autoCode, null)) {
                            merchant.setMerchantCode(autoCode);
                            break;
                        }
                        log.warn("自动生成的商户编码{}已存在，重试({}/3)", autoCode, retry + 1);
                    } catch (Exception e) {
                        log.warn("自动生成商户编码失败: {}", e.getMessage());
                        break;
                    }
                    retry++;
                }
            }

            // 检查商户编码是否已存在
            if (StringUtils.hasText(merchant.getMerchantCode()) &&
                checkMerchantCodeExists(merchant.getMerchantCode(), null)) {
                throw BusinessException.badRequest("商户编码已存在");
            }

            // 设置默认值
            if (merchant.getStatus() == null) {
                merchant.setStatus(1);
            }
            if (merchant.getSortOrder() == null) {
                merchant.setSortOrder(0);
            }
            if (!StringUtils.hasText(merchant.getMerchantType())) {
                merchant.setMerchantType("COMPANY");
            }
            if (!StringUtils.hasText(merchant.getMerchantStatus())) {
                merchant.setMerchantStatus("POTENTIAL");
            }
            if (!StringUtils.hasText(merchant.getCreditRating())) {
                merchant.setCreditRating("A");
            }

            boolean result = this.save(merchant);
            // 保存品牌关联
            if (result && merchant.getBrandIds() != null && !merchant.getBrandIds().isEmpty()) {
                saveMerchantBrandRels(merchant.getId(), merchant.getBrandIds());
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建商户失败", e);
            throw BusinessException.systemError("创建商户失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateMerchant(MerchantInfo merchant) {
        try {
            if (merchant == null || merchant.getId() == null) {
                throw BusinessException.badRequest("商户ID不能为空");
            }

            // 检查商户是否存在
            MerchantInfo existingMerchant = getMerchantById(merchant.getId());
            if (existingMerchant == null) {
                throw BusinessException.notFound("商户不存在");
            }

            // 验证必填字段
            if (!StringUtils.hasText(merchant.getMerchantName())) {
                throw BusinessException.badRequest("商户名称不能为空");
            }
            if (!StringUtils.hasText(merchant.getMerchantCode())) {
                throw BusinessException.badRequest("商户编码不能为空");
            }

            // 检查商户编码是否已存在
            if (!Objects.equals(existingMerchant.getMerchantCode(), merchant.getMerchantCode()) &&
                checkMerchantCodeExists(merchant.getMerchantCode(), merchant.getId())) {
                throw BusinessException.badRequest("商户编码已存在");
            }

            // 保持不能修改的字段
            merchant.setCreateBy(existingMerchant.getCreateBy());
            merchant.setCreateTime(existingMerchant.getCreateTime());

            boolean result = this.updateById(merchant);
            // 更新品牌关联：先删除再新增
            if (result) {
                // 删除原有品牌关联
                LambdaQueryWrapper<MerchantInfoBrandRel> delWrapper = new LambdaQueryWrapper<>();
                delWrapper.eq(MerchantInfoBrandRel::getMerchantId, merchant.getId());
                merchantInfoBrandRelMapper.delete(delWrapper);
                // 保存新品牌关联
                if (merchant.getBrandIds() != null && !merchant.getBrandIds().isEmpty()) {
                    saveMerchantBrandRels(merchant.getId(), merchant.getBrandIds());
                }
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新商户失败", e);
            throw BusinessException.systemError("更新商户失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteMerchant(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("商户ID不能为空");
            }

            // 检查商户是否存在
            MerchantInfo merchant = getMerchantById(id);
            if (merchant == null) {
                throw BusinessException.notFound("商户不存在");
            }

            // TODO: 检查是否有关联的合同、洽谈记录等数据

            // 逻辑删除（使用removeById，MyBatis-Plus会自动处理逻辑删除字段）
            return this.removeById(id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除商户失败, id: {}", id, e);
            throw BusinessException.systemError("删除商户失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteMerchants(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("商户ID列表不能为空");
            }

            boolean result = true;
            for (Long id : ids) {
                if (!deleteMerchant(id)) {
                    result = false;
                }
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除商户失败", e);
            throw BusinessException.systemError("批量删除商户失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateMerchantStatus(Long id, Integer status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("商户ID不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            MerchantInfo merchant = getMerchantById(id);
            merchant.setStatus(status);
            merchant.setUpdateTime(LocalDateTime.now());
            return this.updateById(merchant);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新商户状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新商户状态失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateMerchantBusinessStatus(Long id, String merchantStatus) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("商户ID不能为空");
            }
            if (!StringUtils.hasText(merchantStatus)) {
                throw BusinessException.badRequest("业务状态不能为空");
            }

            MerchantInfo merchant = getMerchantById(id);
            merchant.setMerchantStatus(merchantStatus);
            merchant.setUpdateTime(LocalDateTime.now());
            return this.updateById(merchant);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新商户业务状态失败, id: {}, status: {}", id, merchantStatus, e);
            throw BusinessException.systemError("更新商户业务状态失败");
        }
    }

    @Override
    public boolean checkMerchantCodeExists(String merchantCode, Long excludeId) {
        try {
            if (!StringUtils.hasText(merchantCode)) {
                return false;
            }

            LambdaQueryWrapper<MerchantInfo> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantInfo::getMerchantCode, merchantCode)
                      .eq(MerchantInfo::getDeleted, 0);

            if (excludeId != null) {
                queryWrapper.ne(MerchantInfo::getId, excludeId);
            }

            return this.count(queryWrapper) > 0;
        } catch (Exception e) {
            log.error("检查商户编码是否存在失败, merchantCode: {}, excludeId: {}", merchantCode, excludeId, e);
            return false;
        }
    }

    @Override
    public List<MerchantInfo> getMerchantsByStatus(String merchantStatus) {
        try {
            LambdaQueryWrapper<MerchantInfo> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantInfo::getDeleted, 0)
                      .eq(MerchantInfo::getStatus, 1)
                      .eq(StringUtils.hasText(merchantStatus), MerchantInfo::getMerchantStatus, merchantStatus)
                      .orderByAsc(MerchantInfo::getSortOrder)
                      .orderByDesc(MerchantInfo::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("根据业务状态获取商户列表失败, merchantStatus: {}", merchantStatus, e);
            throw BusinessException.systemError("获取商户列表失败");
        }
    }

    @Override
    public List<MerchantInfo> getMerchantsByBrand(Long brandId) {
        try {
            if (brandId == null) {
                throw BusinessException.badRequest("品牌ID不能为空");
            }

            LambdaQueryWrapper<MerchantInfo> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantInfo::getDeleted, 0)
                      .eq(MerchantInfo::getStatus, 1)
                      .eq(MerchantInfo::getBrandId, brandId)
                      .orderByAsc(MerchantInfo::getSortOrder)
                      .orderByDesc(MerchantInfo::getCreateTime);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据品牌ID获取商户列表失败, brandId: {}", brandId, e);
            throw BusinessException.systemError("获取商户列表失败");
        }
    }

    @Override
    public List<MerchantInfo> getMerchantsByIndustry(Long industryId) {
        try {
            if (industryId == null) {
                throw BusinessException.badRequest("行业ID不能为空");
            }

            LambdaQueryWrapper<MerchantInfo> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantInfo::getDeleted, 0)
                      .eq(MerchantInfo::getStatus, 1)
                      .eq(MerchantInfo::getIndustryId, industryId)
                      .orderByAsc(MerchantInfo::getSortOrder)
                      .orderByDesc(MerchantInfo::getCreateTime);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据行业ID获取商户列表失败, industryId: {}", industryId, e);
            throw BusinessException.systemError("获取商户列表失败");
        }
    }

    @Override
    public Map<String, Object> getMerchantStatistics() {
        try {
            Map<String, Object> statistics = new HashMap<>();

            // 总商户数量
            long totalMerchants = this.count();
            statistics.put("totalMerchants", totalMerchants);

            // 正常状态的商户数量
            long activeMerchants = this.lambdaQuery()
                    .eq(MerchantInfo::getStatus, 1)
                    .eq(MerchantInfo::getDeleted, 0)
                    .count();
            statistics.put("activeMerchants", activeMerchants);

            // 按业务状态统计
            List<MerchantInfo> merchants = this.list();
            Map<String, Long> statusStatistics = new HashMap<>();
            for (MerchantInfo merchant : merchants) {
                if (StringUtils.hasText(merchant.getMerchantStatus())) {
                    statusStatistics.merge(merchant.getMerchantStatus(), 1L, Long::sum);
                }
            }
            statistics.put("statusStatistics", statusStatistics);

            // 按类型统计
            Map<String, Long> typeStatistics = new HashMap<>();
            for (MerchantInfo merchant : merchants) {
                if (StringUtils.hasText(merchant.getMerchantType())) {
                    typeStatistics.merge(merchant.getMerchantType(), 1L, Long::sum);
                }
            }
            statistics.put("typeStatistics", typeStatistics);

            return statistics;
        } catch (Exception e) {
            log.error("获取商户统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchUpdateStatus(Long[] merchantIds, Integer status) {
        try {
            if (merchantIds == null || merchantIds.length == 0) {
                throw BusinessException.badRequest("商户ID列表不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            int count = 0;
            for (Long merchantId : merchantIds) {
                if (updateMerchantStatus(merchantId, status)) {
                    count++;
                }
            }
            return count;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量更新商户状态失败", e);
            throw BusinessException.systemError("批量更新状态失败");
        }
    }

    @Override
    public List<Long> getBrandIdsByMerchantId(Long merchantId) {
        try {
            if (merchantId == null) {
                return new java.util.ArrayList<>();
            }
            LambdaQueryWrapper<MerchantInfoBrandRel> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantInfoBrandRel::getMerchantId, merchantId)
                      .eq(MerchantInfoBrandRel::getDeleted, 0)
                      .orderByAsc(MerchantInfoBrandRel::getSortOrder);
            List<MerchantInfoBrandRel> rels = merchantInfoBrandRelMapper.selectList(queryWrapper);
            return rels.stream().map(MerchantInfoBrandRel::getBrandId).collect(Collectors.toList());
        } catch (Exception e) {
            log.error("获取商户品牌关联失败, merchantId: {}", merchantId, e);
            return new java.util.ArrayList<>();
        }
    }

    /**
     * 保存商户品牌关联
     */
    private void saveMerchantBrandRels(Long merchantId, List<Long> brandIds) {
        if (merchantId == null || brandIds == null || brandIds.isEmpty()) {
            return;
        }
        for (int i = 0; i < brandIds.size(); i++) {
            MerchantInfoBrandRel rel = new MerchantInfoBrandRel();
            rel.setMerchantId(merchantId);
            rel.setBrandId(brandIds.get(i));
            rel.setSortOrder(i);
            merchantInfoBrandRelMapper.insert(rel);
        }
    }
}
