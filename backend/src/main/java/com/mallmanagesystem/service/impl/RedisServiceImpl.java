package com.mallmanagesystem.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.service.IRedisService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Redis服务实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Slf4j
@Service
public class RedisServiceImpl implements IRedisService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    // Redis Key前缀
    private static final String PREFIX = "mall:";
    private static final String REFRESH_TOKEN_PREFIX = PREFIX + "auth:refresh_token:";
    private static final String PERMISSION_PREFIX = PREFIX + "permission:user:";
    private static final String BLACKLIST_PREFIX = PREFIX + "auth:blacklist:";

    // ==================== 基础操作 ====================

    @Override
    public void set(String key, String value) {
        try {
            stringRedisTemplate.opsForValue().set(key, value);
        } catch (Exception e) {
            log.error("Redis set操作失败, key: {}", key, e);
            throw new RuntimeException("Redis操作失败", e);
        }
    }

    @Override
    public void set(String key, String value, Duration duration) {
        try {
            stringRedisTemplate.opsForValue().set(key, value, duration);
        } catch (Exception e) {
            log.error("Redis set操作失败, key: {}, duration: {}", key, duration, e);
            throw new RuntimeException("Redis操作失败", e);
        }
    }

    @Override
    public String get(String key) {
        try {
            return stringRedisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.error("Redis get操作失败, key: {}", key, e);
            return null;
        }
    }

    @Override
    public Boolean delete(String key) {
        try {
            return stringRedisTemplate.delete(key);
        } catch (Exception e) {
            log.error("Redis delete操作失败, key: {}", key, e);
            return false;
        }
    }

    @Override
    public Boolean hasKey(String key) {
        try {
            return stringRedisTemplate.hasKey(key);
        } catch (Exception e) {
            log.error("Redis hasKey操作失败, key: {}", key, e);
            return false;
        }
    }

    @Override
    public Boolean expire(String key, Duration duration) {
        try {
            return stringRedisTemplate.expire(key, duration);
        } catch (Exception e) {
            log.error("Redis expire操作失败, key: {}, duration: {}", key, duration, e);
            return false;
        }
    }

    // ==================== Hash操作 ====================

    @Override
    public void hSet(String key, String field, String value) {
        try {
            stringRedisTemplate.opsForHash().put(key, field, value);
        } catch (Exception e) {
            log.error("Redis hSet操作失败, key: {}, field: {}", key, field, e);
            throw new RuntimeException("Redis操作失败", e);
        }
    }

    @Override
    public String hGet(String key, String field) {
        try {
            Object value = stringRedisTemplate.opsForHash().get(key, field);
            return value != null ? value.toString() : null;
        } catch (Exception e) {
            log.error("Redis hGet操作失败, key: {}, field: {}", key, field, e);
            return null;
        }
    }

    @Override
    public Map<String, String> hGetAll(String key) {
        try {
            Map<Object, Object> entries = stringRedisTemplate.opsForHash().entries(key);
            return entries.entrySet().stream()
                    .collect(Collectors.toMap(
                            e -> e.getKey().toString(),
                            e -> e.getValue().toString()
                    ));
        } catch (Exception e) {
            log.error("Redis hGetAll操作失败, key: {}", key, e);
            return new HashMap<>();
        }
    }

    @Override
    public Boolean hDelete(String key, String field) {
        try {
            Long result = stringRedisTemplate.opsForHash().delete(key, field);
            return result > 0;
        } catch (Exception e) {
            log.error("Redis hDelete操作失败, key: {}, field: {}", key, field, e);
            return false;
        }
    }

    // ==================== List操作 ====================

    @Override
    public Long lPush(String key, String value) {
        try {
            return stringRedisTemplate.opsForList().rightPush(key, value);
        } catch (Exception e) {
            log.error("Redis lPush操作失败, key: {}", key, e);
            throw new RuntimeException("Redis操作失败", e);
        }
    }

    @Override
    public List<String> lRange(String key) {
        return lRange(key, 0, -1);
    }

    @Override
    public List<String> lRange(String key, long start, long end) {
        try {
            return stringRedisTemplate.opsForList().range(key, start, end);
        } catch (Exception e) {
            log.error("Redis lRange操作失败, key: {}, start: {}, end: {}", key, start, end, e);
            return new ArrayList<>();
        }
    }

    // ==================== RefreshToken操作 ====================

    @Override
    public void saveRefreshToken(Long userId, String refreshToken, Duration duration) {
        String key = REFRESH_TOKEN_PREFIX + userId;
        set(key, refreshToken, duration);
        log.debug("保存RefreshToken成功, userId: {}, ttl: {}", userId, duration.getSeconds());
    }

    @Override
    public String getRefreshToken(Long userId) {
        String key = REFRESH_TOKEN_PREFIX + userId;
        return get(key);
    }

    @Override
    public Boolean deleteRefreshToken(Long userId) {
        String key = REFRESH_TOKEN_PREFIX + userId;
        Boolean result = delete(key);
        log.debug("删除RefreshToken, userId: {}, result: {}", userId, result);
        return result;
    }

    @Override
    public Boolean validateRefreshToken(Long userId, String refreshToken) {
        String storedToken = getRefreshToken(userId);
        return storedToken != null && storedToken.equals(refreshToken);
    }

    // ==================== 权限缓存操作 ====================

    @Override
    public void cacheUserPermissions(Long userId, List<String> permissions, Duration duration) {
        String key = PERMISSION_PREFIX + userId;
        try {
            // 将List转为JSON字符串存储
            String jsonValue = objectMapper.writeValueAsString(permissions);
            set(key, jsonValue, duration);
            log.debug("缓存用户权限成功, userId: {}, permissions count: {}, ttl: {}",
                    userId, permissions.size(), duration.getSeconds());
        } catch (JsonProcessingException e) {
            log.error("序列化权限列表失败, userId: {}", userId, e);
            throw new RuntimeException("权限缓存失败", e);
        }
    }

    @Override
    public List<String> getUserPermissions(Long userId) {
        String key = PERMISSION_PREFIX + userId;
        String jsonValue = get(key);
        if (jsonValue == null) {
            log.debug("用户权限缓存未命中, userId: {}", userId);
            return null;
        }
        try {
            List<String> permissions = objectMapper.readValue(jsonValue, new TypeReference<List<String>>() {});
            log.debug("获取用户权限缓存成功, userId: {}, permissions count: {}", userId, permissions.size());
            return permissions;
        } catch (JsonProcessingException e) {
            log.error("反序列化权限列表失败, userId: {}", userId, e);
            return null;
        }
    }

    @Override
    public Boolean deleteUserPermissions(Long userId) {
        String key = PERMISSION_PREFIX + userId;
        Boolean result = delete(key);
        log.debug("删除用户权限缓存, userId: {}, result: {}", userId, result);
        return result;
    }

    // ==================== Token黑名单操作 ====================

    @Override
    public void addToBlacklist(String token, Duration duration) {
        String key = BLACKLIST_PREFIX + token;
        set(key, "1", duration);
        log.debug("将Token加入黑名单, token: {}, ttl: {}", maskToken(token), duration.getSeconds());
    }

    @Override
    public Boolean isInBlacklist(String token) {
        String key = BLACKLIST_PREFIX + token;
        Boolean exists = hasKey(key);
        log.debug("检查Token黑名单, token: {}, in blacklist: {}", maskToken(token), exists);
        return exists;
    }

    /**
     * 脱敏Token（只显示前后几位）
     */
    private String maskToken(String token) {
        if (token == null || token.length() <= 10) {
            return "***";
        }
        return token.substring(0, 5) + "..." + token.substring(token.length() - 5);
    }
}
