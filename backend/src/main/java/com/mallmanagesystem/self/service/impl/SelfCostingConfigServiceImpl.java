package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfCostingConfigDTO;
import com.mallmanagesystem.self.entity.SelfCostingConfig;
import com.mallmanagesystem.self.mapper.SelfCostingConfigMapper;
import com.mallmanagesystem.self.service.ISelfCostingConfigService;
import com.mallmanagesystem.self.vo.SelfCostingConfigVO;
import com.mallmanagesystem.entity.MerchantProduct;
import com.mallmanagesystem.mapper.MerchantProductMapper;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 自营核算方式配置 Service 实现
 *
 * 三级优先级解析：SKU级 > 类目级 > 全局 > 默认(FIFO)
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SelfCostingConfigServiceImpl extends ServiceImpl<SelfCostingConfigMapper, SelfCostingConfig>
        implements ISelfCostingConfigService {

    private final MerchantProductMapper productMapper;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 配置类型中文标签映射 */
    private static final Map<String, String> CONFIG_TYPE_LABELS = new HashMap<>();
    static {
        CONFIG_TYPE_LABELS.put("GLOBAL", "全局");
        CONFIG_TYPE_LABELS.put("CATEGORY", "类目级");
        CONFIG_TYPE_LABELS.put("SKU", "SKU级");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfCostingConfigDTO dto) {
        // 校验配置类型合法性
        if (!StringUtils.hasText(dto.getConfigType())) {
            return Result.error("配置类型不能为空");
        }
        if (!CONFIG_TYPE_LABELS.containsKey(dto.getConfigType())) {
            return Result.error("无效的配置类型: " + dto.getConfigType());
        }

        // 唯一性校验
        if ("GLOBAL".equals(dto.getConfigType())) {
            // 全局配置只允许一条
            Long count = baseMapper.selectCount(
                    new LambdaQueryWrapper<SelfCostingConfig>()
                            .eq(SelfCostingConfig::getConfigType, "GLOBAL")
            );
            if (count > 0) {
                return Result.error("全局默认配置已存在，请修改现有配置");
            }
        } else {
            // CATEGORY / SKU：校验 (config_type, target_id) 唯一
            if (dto.getTargetId() == null) {
                return Result.error(dto.getConfigType().equals("CATEGORY") ? "类目ID不能为空" : "SKU ID不能为空");
            }
            Long count = baseMapper.selectCount(
                    new LambdaQueryWrapper<SelfCostingConfig>()
                            .eq(SelfCostingConfig::getConfigType, dto.getConfigType())
                            .eq(SelfCostingConfig::getTargetId, dto.getTargetId())
            );
            if (count > 0) {
                return Result.error("该" + CONFIG_TYPE_LABELS.get(dto.getConfigType()) + "已存在核算方式配置");
            }
        }

        SelfCostingConfig entity = new SelfCostingConfig();
        BeanUtils.copyProperties(dto, entity);
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.insert(entity);
        return Result.success(entity.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> update(SelfCostingConfigDTO dto) {
        if (dto.getId() == null) {
            return Result.error("配置ID不能为空");
        }
        SelfCostingConfig existing = baseMapper.selectById(dto.getId());
        if (existing == null) {
            return Result.error("核算方式配置不存在");
        }

        // 如果修改了 configType 或 targetId，需要重新校验唯一性
        if (StringUtils.hasText(dto.getConfigType()) && !dto.getConfigType().equals(existing.getConfigType())) {
            return Result.error("不允许修改配置类型，请删除后重新创建");
        }
        if (dto.getTargetId() != null && !dto.getTargetId().equals(existing.getTargetId())) {
            Long count = baseMapper.selectCount(
                    new LambdaQueryWrapper<SelfCostingConfig>()
                            .eq(SelfCostingConfig::getConfigType, existing.getConfigType())
                            .eq(SelfCostingConfig::getTargetId, dto.getTargetId())
            );
            if (count > 0) {
                return Result.error("该" + CONFIG_TYPE_LABELS.get(existing.getConfigType()) + "已存在核算方式配置");
            }
        }

        SelfCostingConfig entity = new SelfCostingConfig();
        BeanUtils.copyProperties(dto, entity);
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(entity);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        SelfCostingConfig existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("核算方式配置不存在");
        }

        // 全局配置不允许删除
        if ("GLOBAL".equals(existing.getConfigType())) {
            return Result.error("全局默认配置不可删除");
        }

        baseMapper.deleteById(id);
        return Result.success();
    }

    @Override
    public Result<SelfCostingConfigVO> detail(Long id) {
        SelfCostingConfig config = baseMapper.selectById(id);
        if (config == null) {
            return Result.error("核算方式配置不存在");
        }
        return Result.success(convertToVO(config));
    }

    @Override
    public Result<List<SelfCostingConfigVO>> listByType(String configType) {
        LambdaQueryWrapper<SelfCostingConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SelfCostingConfig::getStatus, 1);
        if (StringUtils.hasText(configType)) {
            wrapper.eq(SelfCostingConfig::getConfigType, configType);
        }
        wrapper.orderByAsc(SelfCostingConfig::getConfigType)
               .orderByAsc(SelfCostingConfig::getTargetId);

        List<SelfCostingConfig> list = baseMapper.selectList(wrapper);
        List<SelfCostingConfigVO> voList = list.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
        return Result.success(voList);
    }

    @Override
    public Result<String> resolveCostingMethod(Long skuId, Long categoryId) {
        // 第一级：SKU级配置
        if (skuId != null) {
            SelfCostingConfig skuConfig = baseMapper.selectOne(
                    new LambdaQueryWrapper<SelfCostingConfig>()
                            .eq(SelfCostingConfig::getConfigType, "SKU")
                            .eq(SelfCostingConfig::getTargetId, skuId)
                            .eq(SelfCostingConfig::getStatus, 1)
                            .last("LIMIT 1")
            );
            if (skuConfig != null) {
                return Result.success("操作成功", skuConfig.getCostingMethod());
            }
        }

        // 第二级：类目级配置
        if (categoryId != null) {
            SelfCostingConfig categoryConfig = baseMapper.selectOne(
                    new LambdaQueryWrapper<SelfCostingConfig>()
                            .eq(SelfCostingConfig::getConfigType, "CATEGORY")
                            .eq(SelfCostingConfig::getTargetId, categoryId)
                            .eq(SelfCostingConfig::getStatus, 1)
                            .last("LIMIT 1")
            );
            if (categoryConfig != null) {
                return Result.success("操作成功", categoryConfig.getCostingMethod());
            }
        }

        // 第三级：全局配置
        SelfCostingConfig globalConfig = baseMapper.selectOne(
                new LambdaQueryWrapper<SelfCostingConfig>()
                        .eq(SelfCostingConfig::getConfigType, "GLOBAL")
                        .eq(SelfCostingConfig::getStatus, 1)
                        .last("LIMIT 1")
        );
        if (globalConfig != null) {
            return Result.success("操作成功", globalConfig.getCostingMethod());
        }

        // 兜底：默认 FIFO
        return Result.success("操作成功", "FIFO");
    }

    /**
     * 实体转 VO
     */
    private SelfCostingConfigVO convertToVO(SelfCostingConfig config) {
        SelfCostingConfigVO vo = new SelfCostingConfigVO();
        BeanUtils.copyProperties(config, vo);
        // 配置类型标签
        vo.setConfigTypeLabel(CONFIG_TYPE_LABELS.get(config.getConfigType()));
        // 目标名称
        if ("GLOBAL".equals(config.getConfigType())) {
            vo.setTargetName("全部商品");
        } else if (config.getTargetId() != null) {
            MerchantProduct product = productMapper.selectById(config.getTargetId());
            if (product != null) {
                vo.setTargetName(product.getProductName());
            }
        }
        // 格式化生效日期
        if (config.getEffectiveDate() != null) {
            vo.setEffectiveDate(config.getEffectiveDate().toString());
        }
        // 格式化创建时间
        if (config.getCreateTime() != null) {
            vo.setCreateTime(config.getCreateTime().format(FORMATTER));
        }
        return vo;
    }
}
