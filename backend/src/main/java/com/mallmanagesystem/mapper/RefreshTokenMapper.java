package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysRefreshToken;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * RefreshToken Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Mapper
public interface RefreshTokenMapper extends BaseMapper<SysRefreshToken> {

    /**
     * 根据用户ID删除RefreshToken
     *
     * @param userId 用户ID
     * @return 删除的记录数
     */
    int deleteByUserId(@Param("userId") Long userId);

    /**
     * 根据RefreshToken字符串查询
     *
     * @param refreshToken RefreshToken字符串
     * @return RefreshToken实体
     */
    SysRefreshToken selectByRefreshToken(@Param("refreshToken") String refreshToken);

    /**
     * 删除过期的RefreshToken
     *
     * @param expireTime 过期时间
     * @return 删除的记录数
     */
    int deleteExpiredTokens(@Param("expireTime") LocalDateTime expireTime);
}
