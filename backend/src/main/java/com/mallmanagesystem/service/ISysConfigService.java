package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.SysConfig;

import java.util.List;

/**
 * 系统配置服务接口
 */
public interface ISysConfigService extends IService<SysConfig> {

    /**
     * 获取指定分组的配置（公开接口，仅返回 key + value）
     */
    List<SysConfig> getByGroup(String group);

    /**
     * 获取所有配置（支持按分组过滤）
     */
    List<SysConfig> listAll(String group);

    /**
     * 获取所有分组名
     */
    List<String> getGroups();

    /**
     * 批量更新配置值
     */
    void batchUpdate(List<SysConfig> items, String operator);
}
