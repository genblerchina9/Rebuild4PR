package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.SysConfig;
import com.mallmanagesystem.mapper.SysConfigMapper;
import com.mallmanagesystem.service.ISysConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 系统配置服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysConfigServiceImpl extends ServiceImpl<SysConfigMapper, SysConfig> implements ISysConfigService {

    private final SysConfigMapper sysConfigMapper;

    @Override
    public List<SysConfig> getByGroup(String group) {
        return sysConfigMapper.selectByGroup(group);
    }

    @Override
    public List<SysConfig> listAll(String group) {
        LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysConfig::getStatus, 1);
        if (StringUtils.hasText(group)) {
            wrapper.eq(SysConfig::getConfigGroup, group);
        }
        wrapper.orderByAsc(SysConfig::getConfigGroup, SysConfig::getSortOrder);
        return list(wrapper);
    }

    @Override
    public List<String> getGroups() {
        return sysConfigMapper.selectGroups();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchUpdate(List<SysConfig> items, String operator) {
        for (SysConfig item : items) {
            // 查询原记录
            SysConfig existing = lambdaQuery()
                    .eq(SysConfig::getConfigKey, item.getConfigKey())
                    .one();
            if (existing == null) {
                log.warn("配置项不存在，跳过: {}", item.getConfigKey());
                continue;
            }
            // 只读项不允许修改
            if (existing.getIsReadonly() != null && existing.getIsReadonly() == 1) {
                log.warn("配置项为只读，跳过: {}", item.getConfigKey());
                continue;
            }
            // 更新值
            sysConfigMapper.updateValueByKey(item.getConfigKey(), item.getConfigValue(), operator);
        }
    }
}
