package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.SysUser;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 用户Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
public interface IUserService extends IService<SysUser> {

    /**
     * 根据用户名查询用户
     *
     * @param username 用户名
     * @return 用户信息
     */
    SysUser getByUsername(String username);

    /**
     * 创建用户
     *
     * @param user 用户信息
     * @param roleIds 角色ID列表
     * @return 是否成功
     */
    boolean createUser(SysUser user, Long[] roleIds);

    /**
     * 更新用户信息
     *
     * @param user 用户信息
     * @param roleIds 角色ID列表
     * @return 是否成功
     */
    boolean updateUser(SysUser user, Long[] roleIds);

    /**
     * 删除用户
     *
     * @param userId 用户ID
     * @return 是否成功
     */
    boolean deleteUser(Long userId);

    /**
     * 批量删除用户
     *
     * @param userIds 用户ID列表
     * @return 是否成功
     */
    boolean deleteUsers(List<Long> userIds);

    /**
     * 更新用户状态
     *
     * @param userId 用户ID
     * @param status 状态
     * @return 是否成功
     */
    boolean updateUserStatus(Long userId, Integer status);

    /**
     * 重置用户密码
     *
     * @param userId 用户ID
     * @param newPassword 新密码
     * @return 是否成功
     */
    boolean resetPassword(Long userId, String newPassword);

    /**
     * 检查用户名是否唯一
     *
     * @param username 用户名
     * @param excludeUserId 排除的用户ID
     * @return 是否唯一
     */
    boolean checkUsernameUnique(String username, Long excludeUserId);

    /**
     * 获取用户角色列表
     *
     * @param userId 用户ID
     * @return 角色ID列表
     */
    List<Long> getUserRoleIds(Long userId);

    /**
     * 分配用户角色
     *
     * @param userId 用户ID
     * @param roleIds 角色ID列表
     * @return 是否成功
     */
    boolean assignUserRoles(Long userId, Long[] roleIds);

    /**
     * 根据部门ID获取用户列表
     *
     * @param deptId 部门ID
     * @return 用户列表
     */
    List<SysUser> getUsersByDeptId(Long deptId);

    /**
     * 根据角色ID获取用户列表
     *
     * @param roleId 角色ID
     * @return 用户列表
     */
    List<SysUser> getUsersByRoleId(Long roleId);

    /**
     * 验证用户密码
     *
     * @param user 用户对象
     * @param password 待验证的密码
     * @return 验证结果
     */
    boolean validatePassword(SysUser user, String password);

    /**
     * 更新个人资料
     *
     * @param userId 用户ID
     * @param partial 部分更新字段
     * @return 是否成功
     */
    boolean updateProfile(Long userId, SysUser partial);

    /**
     * 修改密码
     *
     * @param userId 用户ID
     * @param oldPassword 旧密码
     * @param newPassword 新密码
     * @return 是否成功
     */
    boolean changePassword(Long userId, String oldPassword, String newPassword);

    // TODO: 暂时注释掉导入导出功能，待后续完善
    /*
    void generateImportTemplate(HttpServletResponse response) throws IOException;
    Map<String, Object> importUsers(MultipartFile file) throws Exception;
    Map<String, Object> confirmImportUsers(List<Map<String, Object>> userData) throws Exception;
    void exportUsers(Map<String, Object> params, HttpServletResponse response) throws Exception;
    Map<String, Object> exportUsersWithOptions(String range, List<String> fields,
                                             String filename, Boolean includePassword,
                                             Map<String, Object> params) throws Exception;
    Map<String, Object> getExportProgress(String taskId);
    boolean cancelExport(String taskId);
    */
}