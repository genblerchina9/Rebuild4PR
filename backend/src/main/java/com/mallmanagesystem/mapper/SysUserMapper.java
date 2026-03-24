package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统用户Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-25
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 根据用户名查询用户
     *
     * @param username 用户名
     * @return 用户信息
     */
    SysUser selectUserByUsername(@Param("username") String username);

    /**
     * 根据用户ID查询用户
     *
     * @param userId 用户ID
     * @return 用户信息
     */
    SysUser selectUserById(@Param("userId") Long userId);

    /**
     * 分页查询用户列表（带关联信息）
     *
     * @param page 分页参数
     * @param username 用户名
     * @param status 状态
     * @param deptId 部门ID
     * @param orgId 组织ID
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 用户分页列表
     */
    IPage<SysUser> selectUserPage(Page<SysUser> page,
                                  @Param("username") String username,
                                  @Param("status") Integer status,
                                  @Param("deptId") Long deptId,
                                  @Param("orgId") Long orgId,
                                  @Param("beginTime") String beginTime,
                                  @Param("endTime") String endTime);

    /**
     * 根据用户ID查询用户权限
     *
     * @param userId 用户ID
     * @return 权限列表
     */
    List<String> selectPermissionsByUserId(@Param("userId") Long userId);

    /**
     * 根据用户ID查询用户角色
     *
     * @param userId 用户ID
     * @return 角色列表
     */
    List<String> selectRolesByUserId(@Param("userId") Long userId);

    /**
     * 根据用户ID查询用户角色ID列表
     *
     * @param userId 用户ID
     * @return 角色ID列表
     */
    List<Long> selectRoleIdsByUserId(@Param("userId") Long userId);

    /**
     * 查询系统所有权限标识（用于admin角色全权限加载）
     *
     * @return 所有权限标识列表
     */
    List<String> selectAllPermissions();

    /**
     * 根据角色ID查询用户列表
     *
     * @param roleId 角色ID
     * @return 用户列表
     */
    List<SysUser> selectUsersByRoleId(@Param("roleId") Long roleId);

    /**
     * 检查用户名是否存在
     *
     * @param username 用户名
     * @param excludeUserId 排除的用户ID
     * @return 数量
     */
    int checkUsernameExists(@Param("username") String username, @Param("excludeUserId") Long excludeUserId);

    /**
     * 更新用户最后登录信息
     *
     * @param userId 用户ID
     * @param loginIp 登录IP
     * @return 更新结果
     */
    int updateUserLoginInfo(@Param("userId") Long userId, @Param("loginIp") String loginIp);

    /**
     * 重置用户密码
     *
     * @param username 用户名
     * @param newPassword 新密码哈希
     * @return 更新结果
     */
    int resetPassword(@Param("username") String username, @Param("newPassword") String newPassword);

    /**
     * 批量更新用户状态
     *
     * @param userIds 用户ID列表
     * @param status 状态
     * @return 更新数量
     */
    int batchUpdateStatus(@Param("userIds") List<Long> userIds, @Param("status") Integer status);

    /**
     * 获取用户总数（按状态统计）
     *
     * @param status 状态
     * @return 用户数量
     */
    int countUsersByStatus(@Param("status") Integer status);

    /**
     * 获取部门用户数量
     *
     * @param deptId 部门ID
     * @return 用户数量
     */
    int countUsersByDeptId(@Param("deptId") Long deptId);

    /**
     * 插入用户角色关联
     *
     * @param userId 用户ID
     * @param roleId 角色ID
     * @return 插入结果
     */
    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    /**
     * 删除用户角色关联
     *
     * @param userId 用户ID
     * @return 删除数量
     */
    int deleteUserRoles(@Param("userId") Long userId);

    /**
     * 批量插入用户角色关联
     *
     * @param userId 用户ID
     * @param roleIds 角色ID列表
     * @return 插入数量
     */
    int batchInsertUserRoles(@Param("userId") Long userId, @Param("roleIds") List<Long> roleIds);

    /**
     * 根据微信openid查询用户
     *
     * @param wxOpenid 微信小程序openid
     * @return 用户信息
     */
    SysUser selectUserByWxOpenid(@Param("wxOpenid") String wxOpenid);

    /**
     * 根据商户ID查询关联用户列表
     *
     * @param merchantId 商户ID
     * @return 用户列表
     */
    List<SysUser> selectUsersByMerchantId(@Param("merchantId") Long merchantId);
}