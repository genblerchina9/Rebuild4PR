package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.SysUserPreference;

public interface ISysUserPreferenceService extends IService<SysUserPreference> {

    /**
     * 读取用户某项偏好；不存在返回 defaultValue。
     */
    String getPreference(Long userId, String key, String defaultValue);

    /**
     * 设置用户某项偏好（存在则更新，不存在则新建）。
     */
    void setPreference(Long userId, String key, String value);
}
