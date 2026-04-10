package com.mallmanagesystem.notification;

import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.SysRoleMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 角色 Key → 用户 ID 列表 的内存缓存
 * <p>
 * 通知系统在按角色发送通知时需要频繁执行
 * {@code SysRoleMapper.selectRoleByKey} + {@code SysUserMapper.selectUsersByRoleId}
 * 两次 DB 查询。对于一次通知涉及多个角色、或定时批量扫描场景，这会造成显著 DB 压力。
 * </p>
 * <p>
 * 该缓存按 roleKey 缓存 userId 列表，TTL 5 分钟；角色或用户变更时由
 * RoleServiceImpl / UserServiceImpl 主动调用 {@link #invalidateAll()} 失效。
 * 缓存条目数有上限，超过后会惰性清理过期项。
 * </p>
 * <p>
 * 返回的 userIds 列表是 {@link Collections#unmodifiableList(List) 不可变视图}，
 * 调用方不得修改，避免污染缓存。
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoleUserCache {

    /** 缓存 TTL：5 分钟 */
    private static final long TTL_MS = 5 * 60 * 1000L;

    /** 缓存条目数上限 */
    private static final int MAX_SIZE = 200;

    private final SysRoleMapper roleMapper;
    private final SysUserMapper userMapper;

    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<String, CacheEntry>();

    /**
     * 获取角色 Key 对应的用户 ID 列表。
     *
     * @param roleKey 角色 key（如 "finance_manager"），null/空时返回空列表
     * @return 不可变的用户 ID 列表，永不为 null；查询或角色不存在时返回空列表（同样会被缓存）
     */
    public List<Long> getUserIdsByRoleKey(String roleKey) {
        if (roleKey == null || roleKey.isEmpty()) {
            return Collections.emptyList();
        }
        long now = System.currentTimeMillis();
        CacheEntry entry = cache.get(roleKey);
        if (entry != null && (now - entry.timestamp) < TTL_MS) {
            return entry.userIds;
        }
        return loadAndCache(roleKey, now);
    }

    private List<Long> loadAndCache(String roleKey, long now) {
        try {
            SysRole role = roleMapper.selectRoleByKey(roleKey);
            if (role == null) {
                List<Long> empty = Collections.emptyList();
                cache.put(roleKey, new CacheEntry(now, empty));
                return empty;
            }
            List<SysUser> users = userMapper.selectUsersByRoleId(role.getId());
            List<Long> userIds = new ArrayList<Long>();
            if (users != null) {
                for (SysUser u : users) {
                    if (u != null && u.getId() != null) {
                        userIds.add(u.getId());
                    }
                }
            }
            List<Long> immutable = Collections.unmodifiableList(userIds);
            cache.put(roleKey, new CacheEntry(now, immutable));
            evictIfOverSized(now);
            return immutable;
        } catch (Exception e) {
            log.warn("解析角色收件人失败, roleKey={}", roleKey, e);
            return Collections.emptyList();
        }
    }

    private void evictIfOverSized(long now) {
        if (cache.size() <= MAX_SIZE) {
            return;
        }
        long cutoff = now - TTL_MS;
        cache.entrySet().removeIf(e -> e.getValue().timestamp < cutoff);
    }

    /**
     * 失效指定角色 key 的缓存。
     *
     * @param roleKey 要失效的角色 key；null 时等同于 {@link #invalidateAll()}
     */
    public void invalidate(String roleKey) {
        if (roleKey == null) {
            invalidateAll();
            return;
        }
        cache.remove(roleKey);
    }

    /**
     * 失效所有缓存。用于角色/用户变更场景，避免维护细粒度依赖。
     */
    public void invalidateAll() {
        int size = cache.size();
        cache.clear();
        if (size > 0) {
            log.debug("RoleUserCache 全量失效, 清理 {} 项", size);
        }
    }

    /** 仅用于监控/诊断 */
    public int size() {
        return cache.size();
    }

    private static final class CacheEntry {
        final long timestamp;
        final List<Long> userIds;

        CacheEntry(long timestamp, List<Long> userIds) {
            this.timestamp = timestamp;
            this.userIds = userIds;
        }
    }
}
