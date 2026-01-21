package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantBrand;
import com.mallmanagesystem.mapper.MerchantBrandMapper;
import com.mallmanagesystem.service.IMerchantBrandService;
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

/**
 * 品牌Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantBrandServiceImpl extends ServiceImpl<MerchantBrandMapper, MerchantBrand> implements IMerchantBrandService {

    private final MerchantBrandMapper merchantBrandMapper;

    @Override
    public PageResult<MerchantBrand> getBrandPage(Integer page, Integer size, String keyword) {
        try {
            LambdaQueryWrapper<MerchantBrand> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantBrand::getDeleted, 0);

            // 关键词搜索
            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                    .like(MerchantBrand::getBrandName, keyword)
                    .or()
                    .like(MerchantBrand::getBrandCode, keyword)
                    .or()
                    .like(MerchantBrand::getContactPerson, keyword)
                );
            }

            // 排序
            queryWrapper.orderByAsc(MerchantBrand::getSortOrder)
                      .orderByDesc(MerchantBrand::getCreateTime);

            // 分页查询
            IPage<MerchantBrand> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询品牌列表失败", e);
            throw BusinessException.systemError("查询品牌列表失败");
        }
    }

    @Override
    public List<MerchantBrand> getAllBrands() {
        try {
            LambdaQueryWrapper<MerchantBrand> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantBrand::getDeleted, 0)
                      .orderByAsc(MerchantBrand::getSortOrder)
                      .orderByDesc(MerchantBrand::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有品牌列表失败", e);
            throw BusinessException.systemError("获取品牌列表失败");
        }
    }

    @Override
    public MerchantBrand getBrandById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("品牌ID不能为空");
            }

            MerchantBrand brand = this.getById(id);
            if (brand == null || brand.getDeleted() == 1) {
                throw BusinessException.notFound("品牌不存在");
            }

            return brand;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取品牌详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取品牌详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createBrand(MerchantBrand brand) {
        try {
            if (brand == null) {
                throw BusinessException.badRequest("品牌信息不能为空");
            }

            // 验证必填字段
            if (!StringUtils.hasText(brand.getBrandName())) {
                throw BusinessException.badRequest("品牌名称不能为空");
            }
            if (!StringUtils.hasText(brand.getBrandCode())) {
                throw BusinessException.badRequest("品牌编码不能为空");
            }
            if (brand.getIndustryId() == null) {
                throw BusinessException.badRequest("所属行业不能为空");
            }

            // 检查品牌编码是否已存在
            if (checkBrandCodeExists(brand.getBrandCode(), null)) {
                throw BusinessException.badRequest("品牌编码已存在");
            }

            // 设置默认值
            if (brand.getStatus() == null) {
                brand.setStatus(1);
            }
            if (brand.getSortOrder() == null) {
                brand.setSortOrder(0);
            }
            if (brand.getIsPreferred() == null) {
                brand.setIsPreferred(0);
            }
            if (brand.getIsAlternative() == null) {
                brand.setIsAlternative(0);
            }
            if (!StringUtils.hasText(brand.getBrandLevel())) {
                brand.setBrandLevel("ORDINARY");
            }

            return this.save(brand);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建品牌失败", e);
            throw BusinessException.systemError("创建品牌失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateBrand(MerchantBrand brand) {
        try {
            if (brand == null || brand.getId() == null) {
                throw BusinessException.badRequest("品牌ID不能为空");
            }

            // 检查品牌是否存在
            MerchantBrand existingBrand = getBrandById(brand.getId());
            if (existingBrand == null) {
                throw BusinessException.notFound("品牌不存在");
            }

            // 验证必填字段
            if (!StringUtils.hasText(brand.getBrandName())) {
                throw BusinessException.badRequest("品牌名称不能为空");
            }
            if (!StringUtils.hasText(brand.getBrandCode())) {
                throw BusinessException.badRequest("品牌编码不能为空");
            }

            // 检查品牌编码是否已存在（排除当前品牌）
            if (!Objects.equals(existingBrand.getBrandCode(), brand.getBrandCode()) &&
                checkBrandCodeExists(brand.getBrandCode(), brand.getId())) {
                throw BusinessException.badRequest("品牌编码已存在");
            }

            // 保持不能修改的字段
            brand.setCreateBy(existingBrand.getCreateBy());
            brand.setCreateTime(existingBrand.getCreateTime());

            return this.updateById(brand);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新品牌失败", e);
            throw BusinessException.systemError("更新品牌失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteBrand(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("品牌ID不能为空");
            }

            // 检查品牌是否存在
            MerchantBrand brand = getBrandById(id);
            if (brand == null) {
                throw BusinessException.notFound("品牌不存在");
            }

            // TODO: 检查是否有关联的商户、合同等数据，如果有则不能删除

            // 逻辑删除
            brand.setDeleted(1);
            brand.setUpdateTime(LocalDateTime.now());
            return this.updateById(brand);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除品牌失败, id: {}", id, e);
            throw BusinessException.systemError("删除品牌失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteBrands(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("品牌ID列表不能为空");
            }

            boolean result = true;
            for (Long id : ids) {
                if (!deleteBrand(id)) {
                    result = false;
                }
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除品牌失败", e);
            throw BusinessException.systemError("批量删除品牌失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateBrandStatus(Long id, Integer status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("品牌ID不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            // 检查品牌是否存在
            MerchantBrand brand = getBrandById(id);
            if (brand == null) {
                throw BusinessException.notFound("品牌不存在");
            }

            brand.setStatus(status);
            brand.setUpdateTime(LocalDateTime.now());
            return this.updateById(brand);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新品牌状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新品牌状态失败");
        }
    }

    @Override
    public boolean checkBrandCodeExists(String brandCode, Long excludeId) {
        try {
            if (!StringUtils.hasText(brandCode)) {
                return false;
            }

            LambdaQueryWrapper<MerchantBrand> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantBrand::getBrandCode, brandCode)
                      .eq(MerchantBrand::getDeleted, 0);

            if (excludeId != null) {
                queryWrapper.ne(MerchantBrand::getId, excludeId);
            }

            return this.count(queryWrapper) > 0;
        } catch (Exception e) {
            log.error("检查品牌编码是否存在失败, brandCode: {}, excludeId: {}", brandCode, excludeId, e);
            return false;
        }
    }

    @Override
    public List<MerchantBrand> getBrandsByLevel(String brandLevel) {
        try {
            LambdaQueryWrapper<MerchantBrand> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantBrand::getDeleted, 0)
                      .eq(MerchantBrand::getStatus, 1)
                      .eq(StringUtils.hasText(brandLevel), MerchantBrand::getBrandLevel, brandLevel)
                      .orderByAsc(MerchantBrand::getSortOrder)
                      .orderByDesc(MerchantBrand::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("根据品牌等级获取品牌列表失败, brandLevel: {}", brandLevel, e);
            throw BusinessException.systemError("获取品牌列表失败");
        }
    }

    @Override
    public List<MerchantBrand> getBrandsByIndustry(Long industryId) {
        try {
            if (industryId == null) {
                throw BusinessException.badRequest("行业ID不能为空");
            }

            LambdaQueryWrapper<MerchantBrand> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantBrand::getDeleted, 0)
                      .eq(MerchantBrand::getStatus, 1)
                      .eq(MerchantBrand::getIndustryId, industryId)
                      .orderByAsc(MerchantBrand::getSortOrder)
                      .orderByDesc(MerchantBrand::getCreateTime);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据行业ID获取品牌列表失败, industryId: {}", industryId, e);
            throw BusinessException.systemError("获取品牌列表失败");
        }
    }

    @Override
    public List<MerchantBrand> getPreferredBrands() {
        try {
            LambdaQueryWrapper<MerchantBrand> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantBrand::getDeleted, 0)
                      .eq(MerchantBrand::getStatus, 1)
                      .eq(MerchantBrand::getIsPreferred, 1)
                      .orderByAsc(MerchantBrand::getSortOrder)
                      .orderByDesc(MerchantBrand::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取首选品牌列表失败", e);
            throw BusinessException.systemError("获取品牌列表失败");
        }
    }

    @Override
    public List<MerchantBrand> getAlternativeBrands() {
        try {
            LambdaQueryWrapper<MerchantBrand> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantBrand::getDeleted, 0)
                      .eq(MerchantBrand::getStatus, 1)
                      .eq(MerchantBrand::getIsAlternative, 1)
                      .orderByAsc(MerchantBrand::getSortOrder)
                      .orderByDesc(MerchantBrand::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取备选品牌列表失败", e);
            throw BusinessException.systemError("获取品牌列表失败");
        }
    }

    @Override
    public Map<String, Object> getBrandStatistics() {
        try {
            Map<String, Object> statistics = new HashMap<>();

            // 总品牌数量
            long totalBrands = this.count();
            statistics.put("totalBrands", totalBrands);

            // 正常状态的品牌数量
            long activeBrands = this.lambdaQuery()
                    .eq(MerchantBrand::getStatus, 1)
                    .eq(MerchantBrand::getDeleted, 0)
                    .count();
            statistics.put("activeBrands", activeBrands);

            // 停用状态的品牌数量
            long inactiveBrands = totalBrands - activeBrands;
            statistics.put("inactiveBrands", inactiveBrands);

            // 首选品牌数量
            long preferredBrands = this.lambdaQuery()
                    .eq(MerchantBrand::getIsPreferred, 1)
                    .eq(MerchantBrand::getDeleted, 0)
                    .count();
            statistics.put("preferredBrands", preferredBrands);

            // 备选品牌数量
            long alternativeBrands = this.lambdaQuery()
                    .eq(MerchantBrand::getIsAlternative, 1)
                    .eq(MerchantBrand::getDeleted, 0)
                    .count();
            statistics.put("alternativeBrands", alternativeBrands);

            // 品牌等级统计
            List<MerchantBrand> brands = this.list();
            Map<String, Long> levelStatistics = new HashMap<>();
            for (MerchantBrand brand : brands) {
                if (StringUtils.hasText(brand.getBrandLevel())) {
                    levelStatistics.merge(brand.getBrandLevel(), 1L, Long::sum);
                }
            }
            statistics.put("levelStatistics", levelStatistics);

            return statistics;
        } catch (Exception e) {
            log.error("获取品牌统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchUpdateStatus(Long[] brandIds, Integer status) {
        try {
            if (brandIds == null || brandIds.length == 0) {
                throw BusinessException.badRequest("品牌ID列表不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            int count = 0;
            for (Long brandId : brandIds) {
                if (updateBrandStatus(brandId, status)) {
                    count++;
                }
            }
            return count;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量更新品牌状态失败", e);
            throw BusinessException.systemError("批量更新状态失败");
        }
    }
}
