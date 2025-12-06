package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysUserLoginOrg;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户登录组织权限Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Mapper
public interface SysUserLoginOrgMapper extends BaseMapper<SysUserLoginOrg> {

    /**
     * 根据用户ID查询登录组织权限
     */
    List<SysUserLoginOrg> selectByUserId(@Param("userId") Long userId);

    /**
     * 根据组织ID查询有权限的用户
     */
    List<SysUserLoginOrg> selectByOrgId(@Param("orgId") Long orgId);

    /**
     * 获取用户默认登录组织
     */
    SysUserLoginOrg selectDefaultByUserId(@Param("userId") Long userId);

    /**
     * 清除用户的所有默认组织标记
     */
    int clearDefaultFlagsByUserId(@Param("userId") Long userId);

    /**
     * 设置用户默认登录组织
     */
    int setDefaultOrg(@Param("userId") Long userId, @Param("orgId") Long orgId);

    /**
     * 检查用户是否有组织权限
     */
    int countByUserIdAndOrgId(@Param("userId") Long userId, @Param("orgId") Long orgId);

    /**
     * 批量删除用户组织权限
     */
    int deleteByUserIdAndOrgIds(@Param("userId") Long userId, @Param("orgIds") List<Long> orgIds);

    /**
     * 批量插入用户组织权限
     */
    int insertBatch(@Param("list") List<SysUserLoginOrg> list);

    /**
     * 更新用户组织权限
     */
    int updateByUserIdAndOrgId(@Param("userId") Long userId, @Param("orgId") Long orgId, @Param("isDefault") Integer isDefault);

    /**
     * 查询用户在某组织的权限数量
     */
    int countUserPermissions(@Param("userId") Long userId, @Param("orgId") Long orgId);
}