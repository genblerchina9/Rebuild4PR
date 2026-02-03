package com.mallmanagesystem.service;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Redis服务接口
 * 提供统一的Redis操作封装，支持RefreshToken、权限缓存、Token黑名单等功能
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
public interface IRedisService {

    // ==================== 基础操作 ====================

    /**
     * 设置键值对
     *
     * @param key   键
     * @param value 值
     */
    void set(String key, String value);

    /**
     * 设置键值对（带过期时间）
     *
     * @param key      键
     * @param value    值
     * @param duration 过期时间
     */
    void set(String key, String value, Duration duration);

    /**
     * 获取值
     *
     * @param key 键
     * @return 值
     */
    String get(String key);

    /**
     * 删除键
     *
     * @param key 键
     * @return 是否删除成功
     */
    Boolean delete(String key);

    /**
     * 检查键是否存在
     *
     * @param key 键
     * @return 是否存在
     */
    Boolean hasKey(String key);

    /**
     * 设置过期时间
     *
     * @param key      键
     * @param duration 过期时间
     * @return 是否设置成功
     */
    Boolean expire(String key, Duration duration);

    // ==================== Hash操作 ====================

    /**
     * 设置Hash字段
     *
     * @param key   键
     * @param field 字段
     * @param value 值
     */
    void hSet(String key, String field, String value);

    /**
     * 获取Hash字段值
     *
     * @param key   键
     * @param field 字段
     * @return 值
     */
    String hGet(String key, String field);

    /**
     * 获取Hash所有字段
     *
     * @param key 键
     * @return 所有字段和值
     */
    Map<String, String> hGetAll(String key);

    /**
     * 删除Hash字段
     *
     * @param key   键
     * @param field 字段
     * @return 是否删除成功
     */
    Boolean hDelete(String key, String field);

    // ==================== List操作 ====================

    /**
     * 向列表右侧添加元素
     *
     * @param key   键
     * @param value 值
     * @return 列表长度
     */
    Long lPush(String key, String value);

    /**
     * 获取列表所有元素
     *
     * @param key 键
     * @return 列表元素
     */
    List<String> lRange(String key);

    /**
     * 获取列表指定范围元素
     *
     * @param key   键
     * @param start 开始位置
     * @param end   结束位置
     * @return 列表元素
     */
    List<String> lRange(String key, long start, long end);

    // ==================== RefreshToken操作 ====================

    /**
     * 保存RefreshToken
     *
     * @param userId       用户ID
     * @param refreshToken RefreshToken
     * @param duration     有效期
     */
    void saveRefreshToken(Long userId, String refreshToken, Duration duration);

    /**
     * 获取RefreshToken
     *
     * @param userId 用户ID
     * @return RefreshToken
     */
    String getRefreshToken(Long userId);

    /**
     * 删除RefreshToken
     *
     * @param userId 用户ID
     * @return 是否删除成功
     */
    Boolean deleteRefreshToken(Long userId);

    /**
     * 验证RefreshToken是否匹配
     *
     * @param userId       用户ID
     * @param refreshToken RefreshToken
     * @return 是否匹配
     */
    Boolean validateRefreshToken(Long userId, String refreshToken);

    // ==================== 权限缓存操作 ====================

    /**
     * 缓存用户权限
     *
     * @param userId      用户ID
     * @param permissions 权限列表
     * @param duration    有效期
     */
    void cacheUserPermissions(Long userId, List<String> permissions, Duration duration);

    /**
     * 获取用户权限
     *
     * @param userId 用户ID
     * @return 权限列表
     */
    List<String> getUserPermissions(Long userId);

    /**
     * 删除用户权限缓存
     *
     * @param userId 用户ID
     * @return 是否删除成功
     */
    Boolean deleteUserPermissions(Long userId);

    // ==================== Token黑名单操作 ====================

    /**
     * 将Token加入黑名单
     *
     * @param token    Token
     * @param duration Token剩余有效期
     */
    void addToBlacklist(String token, Duration duration);

    /**
     * 检查Token是否在黑名单中
     *
     * @param token Token
     * @return 是否在黑名单中
     */
    Boolean isInBlacklist(String token);
}
