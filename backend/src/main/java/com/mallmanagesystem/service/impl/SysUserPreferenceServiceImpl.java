package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.SysUserPreference;
import com.mallmanagesystem.mapper.SysUserPreferenceMapper;
import com.mallmanagesystem.service.ISysUserPreferenceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class SysUserPreferenceServiceImpl
        extends ServiceImpl<SysUserPreferenceMapper, SysUserPreference>
        implements ISysUserPreferenceService {

    @Override
    public String getPreference(Long userId, String key, String defaultValue) {
        if (userId == null || key == null) {
            return defaultValue;
        }
        QueryWrapper<SysUserPreference> qw = new QueryWrapper<>();
        qw.eq("user_id", userId).eq("pref_key", key).last("LIMIT 1");
        SysUserPreference pref = getOne(qw);
        return pref != null && pref.getPrefValue() != null ? pref.getPrefValue() : defaultValue;
    }

    @Override
    public void setPreference(Long userId, String key, String value) {
        if (userId == null || key == null) {
            throw new IllegalArgumentException("userId 与 key 不能为空");
        }
        QueryWrapper<SysUserPreference> qw = new QueryWrapper<>();
        qw.eq("user_id", userId).eq("pref_key", key).last("LIMIT 1");
        SysUserPreference existing = getOne(qw);
        if (existing == null) {
            SysUserPreference fresh = new SysUserPreference();
            fresh.setUserId(userId);
            fresh.setPrefKey(key);
            fresh.setPrefValue(value);
            save(fresh);
        } else {
            existing.setPrefValue(value);
            updateById(existing);
        }
    }
}
