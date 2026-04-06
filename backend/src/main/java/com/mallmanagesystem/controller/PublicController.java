package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.service.ILoginService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.bind.annotation.*;

import org.springframework.context.annotation.Profile;

import javax.sql.DataSource;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 公共访问控制器 - 仅开发/测试环境可用，生产环境自动禁用
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Slf4j
@RestController
@RequestMapping("/public")
@RequiredArgsConstructor
@Profile("!prod")
public class PublicController {

    private final ILoginService loginService;
    private final JdbcTemplate jdbcTemplate;

    /**
     * 重置admin密码端点 - 重置admin用户密码为安全密码
     */
    @GetMapping("/reset-password")
    public Result<String> resetPassword() {
        try {
            if (loginService instanceof com.mallmanagesystem.service.impl.LoginServiceImpl) {
                ((com.mallmanagesystem.service.impl.LoginServiceImpl) loginService).resetAdminPassword();
                return Result.success("密码重置成功，新密码为: Mall@2024");
            }
            return Result.error("重置失败");
        } catch (Exception e) {
            log.error("密码重置失败: {}", e.getMessage());
            return Result.error("密码重置失败");
        }
    }

    /**
     * 简单测试端点
     */
    @GetMapping("/test")
    public Result<String> test() {
        return Result.success("测试成功");
    }

    /**
     * 为admin用户添加权限矩阵访问权限
     */
    @PostMapping("/add-permission-matrix-permission")
    public Result<String> addPermissionMatrixPermission() {
        try {
            // 为admin用户添加权限矩阵相关权限
            String sql = "INSERT IGNORE INTO sys_user_permission (user_id, permission_id) " +
                        "SELECT u.id, p.id " +
                        "FROM sys_user u, sys_permission p " +
                        "WHERE u.username = 'admin' AND p.permission_code IN " +
                        "('system:permission-matrix:list', 'system:permission-matrix:view', 'system:permission-matrix:create', " +
                        "'system:permission-matrix:update', 'system:permission-matrix:delete', 'system:permission-matrix:export')";

            int updated = jdbcTemplate.update(sql);
            log.info("为admin用户添加权限矩阵权限完成，影响行数: {}", updated);

            return Result.success("成功为admin用户添加权限矩阵访问权限");
        } catch (Exception e) {
            log.error("添加权限矩阵权限失败: {}", e.getMessage(), e);
            return Result.error("添加权限失败: " + e.getMessage());
        }
    }

    /**
     * 执行权限初始化SQL脚本
     */
    @PostMapping("/init-permissions")
    public Result<String> initPermissions() {
        try {
            // 读取SQL脚本文件
            Resource resource = new ClassPathResource("sql/10_init_permissions.sql");
            if (!resource.exists()) {
                // 尝试从项目根目录读取
                resource = new ClassPathResource("../../../../../database/sql/10_init_permissions.sql");
            }

            if (!resource.exists()) {
                return Result.error("SQL脚本文件不存在");
            }

            String sqlScript = FileCopyUtils.copyToString(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8));

            // 分割SQL语句
            String[] sqlStatements = sqlScript.split(";");

            int executedCount = 0;
            for (String sql : sqlStatements) {
                sql = sql.trim();
                if (!sql.isEmpty() && !sql.startsWith("--") && !sql.startsWith("/*")) {
                    try {
                        jdbcTemplate.execute(sql);
                        executedCount++;
                        log.info("执行SQL成功: {}", sql.substring(0, Math.min(50, sql.length())) + "...");
                    } catch (Exception e) {
                        log.warn("SQL执行失败: {}, 错误: {}", sql.substring(0, Math.min(50, sql.length())) + "...", e.getMessage());
                        // 继续执行其他SQL语句
                    }
                }
            }

            return Result.success("权限初始化完成，成功执行 " + executedCount + " 条SQL语句");

        } catch (Exception e) {
            log.error("权限初始化失败: {}", e.getMessage(), e);
            return Result.error("权限初始化失败: " + e.getMessage());
        }
    }

  
    /**
     * 执行状态值修复SQL脚本
     */
    @PostMapping("/fix-status-values")
    public Result<String> fixStatusValues() {
        try {
            // 读取SQL脚本文件
            Resource resource = new ClassPathResource("sql/11_fix_status_values.sql");
            if (!resource.exists()) {
                return Result.error("状态值修复脚本文件不存在");
            }

            String sqlScript = FileCopyUtils.copyToString(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8));

            // 分割SQL语句
            String[] sqlStatements = sqlScript.split(";");

            int executedCount = 0;
            for (String sql : sqlStatements) {
                sql = sql.trim();
                if (!sql.isEmpty() && !sql.startsWith("--") && !sql.startsWith("/*") && !sql.startsWith("USE")) {
                    try {
                        jdbcTemplate.execute(sql);
                        executedCount++;
                        log.info("执行SQL成功: {}", sql.substring(0, Math.min(50, sql.length())) + "...");
                    } catch (Exception e) {
                        log.warn("SQL执行失败: {}, 错误: {}", sql.substring(0, Math.min(50, sql.length())) + "...", e.getMessage());
                        // 继续执行其他SQL语句
                    }
                }
            }

            return Result.success("状态值修复完成，成功执行 " + executedCount + " 条SQL语句");

        } catch (Exception e) {
            log.error("状态值修复失败: {}", e.getMessage(), e);
            return Result.error("状态值修复失败: " + e.getMessage());
        }
    }

    /**
     * 添加用户表组织字段
     */
    @PostMapping("/add-user-org-fields")
    public Result<String> addUserOrgFields() {
        try {
            log.info("开始为sys_user表添加组织字段");

            int executedCount = 0;

            // 直接执行ALTER TABLE语句添加组织字段
            String[] alterSqls = {
                "ALTER TABLE `sys_user` ADD COLUMN `org_id` BIGINT COMMENT '所属组织ID' AFTER `dept_id`",
                "ALTER TABLE `sys_user` ADD COLUMN `org_path` VARCHAR(500) COMMENT '用户组织路径' AFTER `org_id`",
                "ALTER TABLE `sys_user` ADD COLUMN `org_level` INT COMMENT '用户组织层级' AFTER `org_path`",
                "UPDATE `sys_user` SET `org_id` = 1, `org_path` = '/1/', `org_level` = 1 WHERE `org_id` IS NULL OR `org_id` = 0",
                "UPDATE `sys_user` SET `org_id` = 1, `org_path` = '/1/', `org_level` = 1 WHERE `username` = 'admin'"
            };

            for (String sql : alterSqls) {
                try {
                    jdbcTemplate.execute(sql);
                    executedCount++;
                    log.info("执行SQL成功: {}", sql.substring(0, Math.min(50, sql.length())) + "...");
                } catch (Exception e) {
                    log.warn("SQL执行失败: {}, 错误: {}", sql.substring(0, Math.min(50, sql.length())) + "...", e.getMessage());
                    // 继续执行其他SQL语句
                }
            }

            return Result.success("用户表组织字段修复完成，成功执行 " + executedCount + " 条SQL语句");

        } catch (Exception e) {
            log.error("用户表组织字段修复失败: {}", e.getMessage(), e);
            return Result.error("用户表组织字段修复失败: " + e.getMessage());
        }
    }

    /**
     * 修复菜单权限数据
     */
    @PostMapping("/fix-menu-permissions")
    public Result<String> fixMenuPermissions() {
        try {
            StringBuilder resultInfo = new StringBuilder();

            // 1. 删除现有数据（如果存在）
            try {
                jdbcTemplate.execute("DELETE FROM sys_role_menu WHERE role_id = 1");
                resultInfo.append("已清理现有角色菜单关联数据\n");
            } catch (Exception e) {
                resultInfo.append("清理角色菜单关联数据失败（可能不存在）: ").append(e.getMessage()).append("\n");
            }

            try {
                jdbcTemplate.execute("DELETE FROM sys_user_role WHERE user_id = 1");
                resultInfo.append("已清理现有用户角色关联数据\n");
            } catch (Exception e) {
                resultInfo.append("清理用户角色关联数据失败（可能不存在）: ").append(e.getMessage()).append("\n");
            }

            // 2. 简化角色插入 - 只插入必要字段
            try {
                jdbcTemplate.execute("INSERT IGNORE INTO sys_role (id, role_name, role_key, status) VALUES (1, '超级管理员', 'admin', '1')");
                resultInfo.append("已确保超级管理员角色存在\n");
            } catch (Exception e) {
                resultInfo.append("确保角色失败: ").append(e.getMessage()).append("\n");
            }

            // 3. 确保用户角色关联
            try {
                jdbcTemplate.execute("INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (1, 1)");
                resultInfo.append("已建立用户角色关联\n");
            } catch (Exception e) {
                resultInfo.append("建立用户角色关联失败: ").append(e.getMessage()).append("\n");
            }

            // 4. 简化菜单插入 - 只插入必要字段
            try {
                jdbcTemplate.execute(
                    "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon) VALUES " +
                    "(1, '系统管理', 0, 1, 'system', NULL, 'M', '0', '1', NULL, 'system'), " +
                    "(2, '用户管理', 1, 1, 'user', 'system/user/index', 'C', '0', '1', 'system:user:list,system:user:query,system:user:add,system:user:edit,system:user:remove', 'user'), " +
                    "(3, '角色管理', 1, 2, 'role', 'system/role/index', 'C', '0', '1', 'system:role:list,system:role:query,system:role:add,system:role:edit,system:role:remove', 'peoples'), " +
                    "(4, '菜单管理', 1, 3, 'menu', 'system/menu/index', 'C', '0', '1', 'system:menu:list,system:menu:query,system:menu:add,system:menu:edit,system:menu:remove', 'tree-table')"
                );
                resultInfo.append("已确保系统管理菜单存在\n");
            } catch (Exception e) {
                resultInfo.append("确保菜单失败: ").append(e.getMessage()).append("\n");
            }

            // 5. 确保角色菜单关联
            try {
                jdbcTemplate.execute("INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 1), (1, 2), (1, 3), (1, 4)");
                resultInfo.append("已建立角色菜单关联\n");
            } catch (Exception e) {
                resultInfo.append("建立角色菜单关联失败: ").append(e.getMessage()).append("\n");
            }

            // 6. 验证数据
            try {
                Integer userRoleCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_user_role WHERE user_id = 1 AND role_id = 1", Integer.class);
                Integer roleMenuCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_role_menu WHERE role_id = 1", Integer.class);
                Integer menuCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_menu WHERE parent_id = 1 AND status = '1'", Integer.class);
                Integer menuMgmtCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_menu WHERE id = 4 AND status = '1'", Integer.class);

                resultInfo.append(String.format("验证结果 - 用户角色关联: %d, 角色菜单关联: %d, 系统管理子菜单: %d, 菜单管理菜单: %d\n",
                    userRoleCount, roleMenuCount, menuCount, menuMgmtCount));

                if (userRoleCount > 0 && roleMenuCount > 0 && menuCount > 0 && menuMgmtCount > 0) {
                    resultInfo.append("菜单权限修复成功！请重新登录查看效果。");
                    return Result.success(resultInfo.toString());
                } else {
                    resultInfo.append("修复过程中可能存在问题，请检查数据。\n");
                }
            } catch (Exception e) {
                resultInfo.append("验证数据失败: ").append(e.getMessage()).append("\n");
            }

            return Result.success("修复过程完成，请重新登录查看效果。如果菜单管理仍未显示，可能需要手动检查数据库表结构。");

        } catch (Exception e) {
            log.error("修复菜单权限失败: {}", e.getMessage(), e);
            return Result.error("修复失败: " + e.getMessage());
        }
    }

    /**
     * 调试用户权限数据
     */
    @GetMapping("/debug-user-permissions")
    public Result<String> debugUserPermissions() {
        try {
            StringBuilder debugInfo = new StringBuilder();

            // 检查admin用户基本信息
            String userInfo = jdbcTemplate.queryForObject(
                "SELECT id, username, realname, status FROM sys_user WHERE username = 'admin'",
                (rs, rowNum) -> String.format("ID: %d, Username: %s, Realname: %s, Status: %s",
                    rs.getInt("id"), rs.getString("username"), rs.getString("realname"), rs.getString("status")),
                Object.class);
            debugInfo.append("用户信息: ").append(userInfo).append("\n");

            // 检查用户角色关联
            List<String> userRoles = jdbcTemplate.queryForList(
                "SELECT ur.user_id, ur.role_id, r.role_name, r.role_key, r.status " +
                "FROM sys_user_role ur " +
                "JOIN sys_role r ON ur.role_id = r.id " +
                "WHERE ur.user_id = 1", String.class);
            debugInfo.append("用户角色关联: ").append(userRoles).append("\n");

            // 检查角色菜单关联数量
            Integer roleMenuCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_role_menu WHERE role_id = 1", Integer.class);
            debugInfo.append("角色菜单关联数量: ").append(roleMenuCount).append("\n");

            // 检查菜单权限数量
            Integer menuPermsCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_menu WHERE status = '1' AND perms IS NOT NULL AND perms != ''", Integer.class);
            debugInfo.append("有效菜单权限数量: ").append(menuPermsCount).append("\n");

            // 直接执行登录查询测试
            List<String> roles = jdbcTemplate.queryForList(
                "SELECT DISTINCT r.role_key FROM sys_role r " +
                "LEFT JOIN sys_user_role ur ON r.id = ur.role_id " +
                "WHERE ur.user_id = 1 AND r.status = '1'", String.class);
            debugInfo.append("直接查询角色: ").append(roles).append("\n");

            List<String> permissions = jdbcTemplate.queryForList(
                "SELECT DISTINCT m.perms FROM sys_menu m " +
                "LEFT JOIN sys_role_menu rm ON m.id = rm.menu_id " +
                "LEFT JOIN sys_user_role ur ON rm.role_id = ur.role_id " +
                "WHERE ur.user_id = 1 AND m.status = '1' AND m.menu_type IN ('M', 'C') " +
                "AND m.perms IS NOT NULL AND m.perms != ''", String.class);
            debugInfo.append("直接查询权限: ").append(permissions).append("\n");

            return Result.success(debugInfo.toString());

        } catch (Exception e) {
            log.error("调试用户权限失败: {}", e.getMessage(), e);
            return Result.error("调试失败: " + e.getMessage());
        }
    }

    /**
     * 为admin用户添加资源管理权限
     */
    @PostMapping("/add-resource-permissions")
    public Result<String> addResourcePermissions() {
        try {
            StringBuilder resultInfo = new StringBuilder();
            int executedCount = 0;

            // 1. 添加资源管理菜单项
            String[] menuSqls = {
                // 资源管理主菜单
                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_time, update_time) VALUES " +
                "(70, '资源管理', 0, 8, 'resource', NULL, 'M', '0', '1', NULL, 'resource', NOW(), NOW())",

                // 资源管辖管理子菜单
                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_time, update_time) VALUES " +
                "(71, '管辖关系管理', 70, 1, 'resource/jurisdiction', 'resource/jurisdiction/index', 'C', '0', '1', 'system:resource:list,system:resource:assign,system:resource:update,system:resource:cancel,system:resource:stats', 'link', NOW(), NOW())"
            };

            for (String sql : menuSqls) {
                try {
                    jdbcTemplate.execute(sql);
                    executedCount++;
                    log.info("执行菜单SQL成功: {}", sql.substring(0, Math.min(80, sql.length())));
                } catch (Exception e) {
                    log.warn("菜单SQL执行失败: {}, 错误: {}", sql.substring(0, Math.min(80, sql.length())) + "...", e.getMessage());
                }
            }

            resultInfo.append("资源管理菜单添加完成，成功执行 ").append(executedCount).append(" 条语句\n");

            // 2. 为超级管理员角色分配资源管理权限
            String[] roleMenuSqls = {
                "INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 70), (1, 71)"
            };

            for (String sql : roleMenuSqls) {
                try {
                    jdbcTemplate.execute(sql);
                    executedCount++;
                    log.info("执行角色菜单SQL成功: {}", sql.substring(0, Math.min(80, sql.length())));
                } catch (Exception e) {
                    log.warn("角色菜单SQL执行失败: {}, 错误: {}", sql.substring(0, Math.min(80, sql.length())) + "...", e.getMessage());
                }
            }

            resultInfo.append("角色菜单权限分配完成，成功执行 ").append(executedCount - 2).append(" 条语句\n");

            // 3. 验证权限
            try {
                Integer menuCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_menu WHERE parent_id = 70", Integer.class);
                Integer roleMenuCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_role_menu WHERE menu_id IN (70, 71) AND role_id = 1", Integer.class);

                resultInfo.append(String.format("验证结果 - 资源管理子菜单数: %d, 管理员角色权限数: %d\n", menuCount, roleMenuCount));

                if (menuCount > 0 && roleMenuCount > 0) {
                    resultInfo.append("资源管理权限添加成功！admin用户现在可以访问资源管理功能。\n");

                    // 4. 为测试，直接在权限表中为admin用户添加权限
                    String[] userPerms = {
                        "system:resource:list",
                        "system:resource:assign",
                        "system:resource:update",
                        "system:resource:cancel",
                        "system:resource:stats"
                    };

                    // 先删除可能存在的权限记录
                    try {
                        jdbcTemplate.execute("DELETE FROM sys_role_menu WHERE role_id = 1 AND menu_id IN (70, 71)");
                        log.info("清理现有权限记录");
                    } catch (Exception e) {
                        log.warn("清理权限记录失败: {}", e.getMessage());
                    }

                    // 重新添加权限
                    for (String perm : userPerms) {
                        try {
                            // 创建一个临时权限菜单项
                            String insertPermSql = String.format(
                                "INSERT IGNORE INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_time, update_time) " +
                                "VALUES ('%s', 70, 999, '', '', 'F', '0', '1', '%s', '', NOW(), NOW())", perm, perm);

                            jdbcTemplate.execute(insertPermSql);

                            // 获取刚插入的菜单ID
                            Integer permMenuId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Integer.class);

                            // 为角色分配权限
                            jdbcTemplate.execute("INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, " + permMenuId + ")");

                            log.info("为admin添加权限: {}", perm);
                        } catch (Exception e) {
                            log.warn("添加权限失败: {}, 错误: {}", perm, e.getMessage());
                        }
                    }

                    return Result.success(resultInfo.toString());
                } else {
                    resultInfo.append("权限添加可能存在问题，请检查数据库。\n");
                }
            } catch (Exception e) {
                resultInfo.append("验证权限失败: ").append(e.getMessage()).append("\n");
            }

            return Result.success("资源管理权限配置完成，请重新登录查看效果。");

        } catch (Exception e) {
            log.error("添加资源管理权限失败: {}", e.getMessage(), e);
            return Result.error("添加权限失败: " + e.getMessage());
        }
    }

    /**
     * 创建角色部门关联表（数据权限）
     */
    @PostMapping("/create-role-dept-table")
    public Result<String> createRoleDeptTable() {
        try {
            StringBuilder resultInfo = new StringBuilder();
            int executedCount = 0;

            // 创建角色部门关联表
            String createTableSql =
                "CREATE TABLE IF NOT EXISTS `sys_role_dept` (" +
                "    `role_id` bigint NOT NULL COMMENT '角色ID'," +
                "    `dept_id` bigint NOT NULL COMMENT '部门ID'," +
                "    PRIMARY KEY (`role_id`,`dept_id`)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色和部门关联表（数据权限）'";

            try {
                jdbcTemplate.execute(createTableSql);
                executedCount++;
                resultInfo.append("sys_role_dept表创建成功\n");
                log.info("创建sys_role_dept表成功");
            } catch (Exception e) {
                resultInfo.append("创建sys_role_dept表失败: ").append(e.getMessage()).append("\n");
                log.warn("创建sys_role_dept表失败: {}", e.getMessage());
            }

            // 更新角色数据权限字段
            String[] updateRoleSqls = {
                "ALTER TABLE `sys_role` ADD COLUMN IF NOT EXISTS `data_scope` varchar(1) DEFAULT '1' COMMENT '数据权限：1全部数据权限 2自定数据权限 3本部门数据权限 4本部门及以下数据权限'",
                "UPDATE `sys_role` SET `data_scope` = '1' WHERE `data_scope` IS NULL OR `data_scope` = ''",
                "UPDATE `sys_role` SET `data_scope` = '3' WHERE `role_key` = 'recruitment_manager'",  // 招商经理：本部门数据权限
                "UPDATE `sys_role` SET `data_scope` = '4' WHERE `role_key` = 'operations_manager'", // 营运经理：本部门及以下数据权限
                "UPDATE `sys_role` SET `data_scope` = '1' WHERE `role_key` = 'finance_manager'",     // 财务经理：全部数据权限
                "UPDATE `sys_role` SET `data_scope` = '2' WHERE `role_key` = 'employee'"              // 普通员工：自定义数据权限
            };

            for (String sql : updateRoleSqls) {
                try {
                    jdbcTemplate.execute(sql);
                    executedCount++;
                    log.info("执行角色数据权限SQL成功: {}", sql.substring(0, Math.min(80, sql.length())));
                } catch (Exception e) {
                    log.warn("角色数据权限SQL执行失败: {}, 错误: {}", sql.substring(0, Math.min(80, sql.length())) + "...", e.getMessage());
                }
            }

            resultInfo.append("角色数据权限配置完成\n");

            // 验证表是否创建成功
            try {
                Integer tableExists = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'sys_role_dept'",
                    Integer.class);

                if (tableExists > 0) {
                    resultInfo.append("sys_role_dept表验证成功\n");

                    // 为普通员工设置自定义部门权限（只能访问本部门）
                    try {
                        jdbcTemplate.execute("INSERT IGNORE INTO sys_role_dept (role_id, dept_id) SELECT r.id, 2 FROM sys_role r WHERE r.role_key = 'employee'");
                        resultInfo.append("为普通员工角色设置了部门权限\n");
                    } catch (Exception e) {
                        log.warn("设置员工部门权限失败: {}", e.getMessage());
                    }

                    return Result.success(resultInfo.toString());
                } else {
                    resultInfo.append("sys_role_dept表验证失败\n");
                }
            } catch (Exception e) {
                resultInfo.append("验证表失败: ").append(e.getMessage()).append("\n");
            }

            return Result.success("表创建完成，共执行 " + executedCount + " 条SQL语句");

        } catch (Exception e) {
            log.error("创建角色部门关联表失败: {}", e.getMessage(), e);
            return Result.error("创建失败: " + e.getMessage());
        }
    }

    /**
     * 初始化功能权限数据
     */
    @PostMapping("/init-functional-permissions")
    public Result<String> initFunctionalPermissions() {
        try {
            StringBuilder resultInfo = new StringBuilder();
            int executedCount = 0;

            // 1. 添加功能权限菜单项（menu_type = 'F'）
            String[] functionalPermissionSqls = {
                // 用户管理功能权限
                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(101, '用户查询', 2, 1, '#', '', 'F', '0', 1, 'system:user:query', '', 'admin', NOW()), " +
                "(102, '用户新增', 2, 2, '#', '', 'F', '0', 1, 'system:user:add', '', 'admin', NOW()), " +
                "(103, '用户修改', 2, 3, '#', '', 'F', '0', 1, 'system:user:edit', '', 'admin', NOW()), " +
                "(104, '用户删除', 2, 4, '#', '', 'F', '0', 1, 'system:user:remove', '', 'admin', NOW()), " +
                "(105, '用户导出', 2, 5, '#', '', 'F', '0', 1, 'system:user:export', '', 'admin', NOW()), " +
                "(106, '用户导入', 2, 6, '#', '', 'F', '0', 1, 'system:user:import', '', 'admin', NOW()), " +
                "(107, '重置密码', 2, 7, '#', '', 'F', '0', 1, 'system:user:resetPwd', '', 'admin', NOW()), " +

                // 角色管理功能权限
                "(111, '角色查询', 3, 1, '#', '', 'F', '0', 1, 'system:role:query', '', 'admin', NOW()), " +
                "(112, '角色新增', 3, 2, '#', '', 'F', '0', 1, 'system:role:add', '', 'admin', NOW()), " +
                "(113, '角色修改', 3, 3, '#', '', 'F', '0', 1, 'system:role:edit', '', 'admin', NOW()), " +
                "(114, '角色删除', 3, 4, '#', '', 'F', '0', 1, 'system:role:remove', '', 'admin', NOW()), " +
                "(115, '角色导出', 3, 5, '#', '', 'F', '0', 1, 'system:role:export', '', 'admin', NOW()), " +
                "(116, '角色导入', 3, 6, '#', '', 'F', '0', 1, 'system:role:import', '', 'admin', NOW()), " +
                "(117, '数据权限', 3, 7, '#', '', 'F', '0', 1, 'system:role:dataScope', '', 'admin', NOW()), " +

                // 菜单管理功能权限
                "(121, '菜单查询', 4, 1, '#', '', 'F', '0', 1, 'system:menu:query', '', 'admin', NOW()), " +
                "(122, '菜单新增', 4, 2, '#', '', 'F', '0', 1, 'system:menu:add', '', 'admin', NOW()), " +
                "(123, '菜单修改', 4, 3, '#', '', 'F', '0', 1, 'system:menu:edit', '', 'admin', NOW()), " +
                "(124, '菜单删除', 4, 4, '#', '', 'F', '0', 1, 'system:menu:remove', '', 'admin', NOW()), " +

                // 部门管理功能权限
                "(131, '部门查询', 5, 1, '#', '', 'F', '0', 1, 'system:dept:query', '', 'admin', NOW()), " +
                "(132, '部门新增', 5, 2, '#', '', 'F', '0', 1, 'system:dept:add', '', 'admin', NOW()), " +
                "(133, '部门修改', 5, 3, '#', '', 'F', '0', 1, 'system:dept:edit', '', 'admin', NOW()), " +
                "(134, '部门删除', 5, 4, '#', '', 'F', '0', 1, 'system:dept:remove', '', 'admin', NOW()), " +

                // 资产管理功能权限
                "(201, '资产查询', 10, 1, '#', '', 'F', '0', 1, 'asset:shop:query', '', 'admin', NOW()), " +
                "(202, '资产新增', 10, 2, '#', '', 'F', '0', 1, 'asset:shop:add', '', 'admin', NOW()), " +
                "(203, '资产修改', 10, 3, '#', '', 'F', '0', 1, 'asset:shop:edit', '', 'admin', NOW()), " +
                "(204, '资产删除', 10, 4, '#', '', 'F', '0', 1, 'asset:shop:remove', '', 'admin', NOW()), " +
                "(205, '资产导出', 10, 5, '#', '', 'F', '0', 1, 'asset:shop:export', '', 'admin', NOW()), " +

                // 招商管理功能权限
                "(211, '招商查询', 20, 1, '#', '', 'F', '0', 1, 'merchant:info:query', '', 'admin', NOW()), " +
                "(212, '招商新增', 20, 2, '#', '', 'F', '0', 1, 'merchant:info:add', '', 'admin', NOW()), " +
                "(213, '招商修改', 20, 3, '#', '', 'F', '0', 1, 'merchant:info:edit', '', 'admin', NOW()), " +
                "(214, '招商删除', 20, 4, '#', '', 'F', '0', 1, 'merchant:info:remove', '', 'admin', NOW()), " +
                "(215, '品牌新增', 20, 5, '#', '', 'F', '0', 1, 'merchant:brand:add', '', 'admin', NOW()), " +
                "(216, '洽谈记录', 20, 6, '#', '', 'F', '0', 1, 'merchant:negotiation:add', '', 'admin', NOW()), " +

                // 合同管理功能权限
                "(221, '合同查询', 30, 1, '#', '', 'F', '0', 1, 'contract:rent:query', '', 'admin', NOW()), " +
                "(222, '合同新增', 30, 2, '#', '', 'F', '0', 1, 'contract:rent:add', '', 'admin', NOW()), " +
                "(223, '合同修改', 30, 3, '#', '', 'F', '0', 1, 'contract:rent:edit', '', 'admin', NOW()), " +
                "(224, '合同删除', 30, 4, '#', '', 'F', '0', 1, 'contract:rent:remove', '', 'admin', NOW()), " +
                "(225, '合同审核', 30, 5, '#', '', 'F', '0', 1, 'contract:rent:approve', '', 'admin', NOW()), " +
                "(226, '合同终止', 30, 6, '#', '', 'F', '0', 1, 'contract:rent:terminate', '', 'admin', NOW()), " +

                // 营运管理功能权限
                "(231, '营运查询', 40, 1, '#', '', 'F', '0', 1, 'operation:merchant-entry:query', '', 'admin', NOW()), " +
                "(232, '入场申请', 40, 2, '#', '', 'F', '0', 1, 'operation:merchant-entry:add', '', 'admin', NOW()), " +
                "(233, '装修管理', 40, 3, '#', '', 'F', '0', 1, 'operation:merchant-decoration:add', '', 'admin', NOW()), " +
                "(234, '开业管理', 40, 4, '#', '', 'F', '0', 1, 'operation:merchant-opening:add', '', 'admin', NOW()), " +
                "(235, '退场管理', 40, 5, '#', '', 'F', '0', 1, 'operation:merchant-exit:add', '', 'admin', NOW()), " +

                // 缴费管理功能权限
                "(241, '缴费查询', 50, 1, '#', '', 'F', '0', 1, 'payment:bill:query', '', 'admin', NOW()), " +
                "(242, '账单生成', 50, 2, '#', '', 'F', '0', 1, 'payment:bill:add', '', 'admin', NOW()), " +
                "(243, '账单修改', 50, 3, '#', '', 'F', '0', 1, 'payment:bill:edit', '', 'admin', NOW()), " +
                "(244, '账单删除', 50, 4, '#', '', 'F', '0', 1, 'payment:bill:remove', '', 'admin', NOW()), " +
                "(245, '收款确认', 50, 5, '#', '', 'F', '0', 1, 'payment:receipt:confirm', '', 'admin', NOW()), " +
                "(246, '发票管理', 50, 6, '#', '', 'F', '0', 1, 'payment:invoice:add', '', 'admin', NOW()), " +

                // 报表查询功能权限
                "(251, '报表查看', 70, 1, '#', '', 'F', '0', 1, 'report:dashboard:view', '', 'admin', NOW()), " +
                "(252, '报表导出', 70, 2, '#', '', 'F', '0', 1, 'report:operation:export', '', 'admin', NOW()), " +
                "(253, '数据可视化', 70, 3, '#', '', 'F', '0', 1, 'report:visualization', '', 'admin', NOW())"
            };

            for (String sql : functionalPermissionSqls) {
                try {
                    jdbcTemplate.execute(sql);
                    executedCount++;
                    log.info("执行功能权限SQL成功: {}", sql.substring(0, Math.min(80, sql.length())));
                } catch (Exception e) {
                    log.warn("功能权限SQL执行失败: {}, 错误: {}", sql.substring(0, Math.min(80, sql.length())) + "...", e.getMessage());
                }
            }

            resultInfo.append("功能权限数据添加完成，成功执行 ").append(executedCount).append(" 条语句\n");

            // 2. 为超级管理员分配所有功能权限
            try {
                // 获取所有功能权限的ID
                List<Integer> functionalPermissionIds = jdbcTemplate.queryForList(
                    "SELECT id FROM sys_menu WHERE menu_type = 'F'", Integer.class);

                if (!functionalPermissionIds.isEmpty()) {
                    // 删除超级管理员现有的功能权限关联
                    jdbcTemplate.execute("DELETE FROM sys_role_menu WHERE role_id = 1 AND menu_id IN (SELECT id FROM sys_menu WHERE menu_type = 'F')");

                    // 为超级管理员分配所有功能权限
                    for (Integer permId : functionalPermissionIds) {
                        try {
                            jdbcTemplate.execute("INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, " + permId + ")");
                        } catch (Exception e) {
                            log.warn("分配功能权限失败, menuId: {}, 错误: {}", permId, e.getMessage());
                        }
                    }

                    resultInfo.append("为超级管理员分配了 ").append(functionalPermissionIds.size()).append(" 个功能权限\n");
                }
            } catch (Exception e) {
                resultInfo.append("分配功能权限失败: ").append(e.getMessage()).append("\n");
            }

            // 3. 验证功能权限数据
            try {
                Integer functionPermCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_menu WHERE menu_type = 'F'", Integer.class);
                Integer adminFunctionPermCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_role_menu rm JOIN sys_menu m ON rm.menu_id = m.id WHERE rm.role_id = 1 AND m.menu_type = 'F'", Integer.class);

                resultInfo.append(String.format("验证结果 - 功能权限总数: %d, 超级管理员功能权限数: %d\n",
                    functionPermCount, adminFunctionPermCount));

                if (functionPermCount > 0 && adminFunctionPermCount > 0) {
                    resultInfo.append("功能权限初始化成功！现在可以在角色管理中看到功能权限选项。\n");
                    return Result.success(resultInfo.toString());
                } else {
                    resultInfo.append("功能权限初始化可能存在问题，请检查数据。\n");
                }
            } catch (Exception e) {
                resultInfo.append("验证功能权限数据失败: ").append(e.getMessage()).append("\n");
            }

            return Result.success("功能权限初始化完成，请刷新页面重新查看权限配置。");

        } catch (Exception e) {
            log.error("初始化功能权限失败: {}", e.getMessage(), e);
            return Result.error("初始化失败: " + e.getMessage());
        }
    }

    /**
     * 初始化组织架构测试数据
     */
    @PostMapping("/init-organization-data")
    public Result<String> initOrganizationData() {
        try {
            StringBuilder resultInfo = new StringBuilder();
            int tableExecutedCount = 0;
            int orgExecutedCount = 0;
            int userOrgExecutedCount = 0;

            // 0. 创建组织架构相关表
            String[] createTableSqls = {
                // 创建组织架构表
                "DROP TABLE IF EXISTS `sys_organization`",
                "CREATE TABLE `sys_organization` (" +
                "    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '组织ID'," +
                "    `org_name` varchar(100) NOT NULL COMMENT '组织名称'," +
                "    `org_code` varchar(50) NOT NULL COMMENT '组织编码'," +
                "    `org_level` int NOT NULL COMMENT '组织层级：1总部 2门店/项目 3部门 4团队'," +
                "    `parent_id` bigint DEFAULT 0 COMMENT '父组织ID'," +
                "    `org_path` varchar(500) DEFAULT '' COMMENT '组织路径'," +
                "    `sort_order` int DEFAULT 0 COMMENT '显示排序'," +
                "    `leader` varchar(50) DEFAULT NULL COMMENT '负责人'," +
                "    `leader_phone` varchar(20) DEFAULT NULL COMMENT '负责人电话'," +
                "    `contact_phone` varchar(20) DEFAULT NULL COMMENT '联系电话'," +
                "    `address` varchar(200) DEFAULT NULL COMMENT '地址'," +
                "    `business_scope` varchar(500) DEFAULT NULL COMMENT '业务范围'," +
                "    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常'," +
                "    `create_by` varchar(64) DEFAULT '' COMMENT '创建者'," +
                "    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'," +
                "    `update_by` varchar(64) DEFAULT '' COMMENT '更新者'," +
                "    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'," +
                "    `remark` varchar(500) DEFAULT NULL COMMENT '备注'," +
                "    PRIMARY KEY (`id`)," +
                "    UNIQUE KEY `uk_org_code` (`org_code`)," +
                "    KEY `idx_parent_id` (`parent_id`)," +
                "    KEY `idx_org_level` (`org_level`)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='组织架构表'",

                // 创建用户登录组织权限表
                "DROP TABLE IF EXISTS `sys_user_login_org`",
                "CREATE TABLE `sys_user_login_org` (" +
                "    `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID'," +
                "    `user_id` bigint NOT NULL COMMENT '用户ID'," +
                "    `org_id` bigint NOT NULL COMMENT '可登录组织ID'," +
                "    `is_default` tinyint DEFAULT 0 COMMENT '是否默认登录组织：0否 1是'," +
                "    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'," +
                "    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'," +
                "    PRIMARY KEY (`id`)," +
                "    UNIQUE KEY `uk_user_org` (`user_id`, `org_id`)," +
                "    KEY `idx_user_id` (`user_id`)," +
                "    KEY `idx_org_id` (`org_id`)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户登录组织权限表'"
            };

            for (String sql : createTableSqls) {
                try {
                    jdbcTemplate.execute(sql);
                    tableExecutedCount++;
                    log.info("执行建表SQL成功: {}", sql.substring(0, Math.min(80, sql.length())));
                } catch (Exception e) {
                    log.warn("建表SQL执行失败: {}, 错误: {}", sql.substring(0, Math.min(80, sql.length())) + "...", e.getMessage());
                }
            }

            resultInfo.append("组织架构表创建完成，成功执行 ").append(tableExecutedCount).append(" 条语句\n");

            // 1. 创建组织架构数据
            String[] orgSqls = {
                "INSERT INTO `sys_organization` (`id`, `org_name`, `org_code`, `org_level`, `parent_id`, `sort_order`, `status`, `leader`, `leader_phone`, `contact_phone`, `address`, `remark`, `create_time`, `update_time`, `org_path`) VALUES (1, '总公司', 'HQ', 1, 0, 1, 1, '张总', '13800138000', '13800138000', '北京市朝阳区', '总部组织', NOW(), NOW(), '/1/')",
                "INSERT INTO `sys_organization` (`id`, `org_name`, `org_code`, `org_level`, `parent_id`, `sort_order`, `status`, `leader`, `leader_phone`, `contact_phone`, `address`, `remark`, `create_time`, `update_time`, `org_path`) VALUES (2, '北京分公司', 'BJ_BRANCH', 2, 1, 1, 1, '李总', '13800138001', '13800138001', '北京市海淀区', '北京分公司', NOW(), NOW(), '/1/2/')",
                "INSERT INTO `sys_organization` (`id`, `org_name`, `org_code`, `org_level`, `parent_id`, `sort_order`, `status`, `leader`, `leader_phone`, `contact_phone`, `address`, `remark`, `create_time`, `update_time`, `org_path`) VALUES (3, '上海分公司', 'SH_BRANCH', 2, 1, 2, 1, '王总', '13800138002', '13800138002', '上海市浦东新区', '上海分公司', NOW(), NOW(), '/1/3/')",
                "INSERT INTO `sys_organization` (`id`, `org_name`, `org_code`, `org_level`, `parent_id`, `sort_order`, `status`, `leader`, `leader_phone`, `contact_phone`, `address`, `remark`, `create_time`, `update_time`, `org_path`) VALUES (4, '技术部', 'TECH_DEPT', 3, 2, 1, 1, '李经理', '13800138010', '13800138010', '北京市海淀区', '技术部门', NOW(), NOW(), '/1/2/4/')",
                "INSERT INTO `sys_organization` (`id`, `org_name`, `org_code`, `org_level`, `parent_id`, `sort_order`, `status`, `leader`, `leader_phone`, `contact_phone`, `address`, `remark`, `create_time`, `update_time`, `org_path`) VALUES (5, '市场部', 'MARKET_DEPT', 3, 2, 2, 1, '赵经理', '13800138011', '13800138011', '北京市海淀区', '市场部门', NOW(), NOW(), '/1/2/5/')",
                "INSERT INTO `sys_organization` (`id`, `org_name`, `org_code`, `org_level`, `parent_id`, `sort_order`, `status`, `leader`, `leader_phone`, `contact_phone`, `address`, `remark`, `create_time`, `update_time`, `org_path`) VALUES (6, '财务部', 'FINANCE_DEPT', 3, 2, 3, 1, '钱经理', '13800138012', '13800138012', '北京市海淀区', '财务部门', NOW(), NOW(), '/1/2/6/')",
                "INSERT INTO `sys_organization` (`id`, `org_name`, `org_code`, `org_level`, `parent_id`, `sort_order`, `status`, `leader`, `leader_phone`, `contact_phone`, `address`, `remark`, `create_time`, `update_time`, `org_path`) VALUES (7, '人事部', 'HR_DEPT', 3, 2, 4, 1, '孙经理', '13800138013', '13800138013', '北京市海淀区', '人事部门', NOW(), NOW(), '/1/2/7/')",
                "INSERT INTO `sys_organization` (`id`, `org_name`, `org_code`, `org_level`, `parent_id`, `sort_order`, `status`, `leader`, `leader_phone`, `contact_phone`, `address`, `remark`, `create_time`, `update_time`, `org_path`) VALUES (8, '技术一部', 'TECH_TEAM_1', 4, 4, 1, 1, '周组长', '13800138020', '13800138020', '北京市海淀区', '技术一组', NOW(), NOW(), '/1/2/4/8/')",
                "INSERT INTO `sys_organization` (`id`, `org_name`, `org_code`, `org_level`, `parent_id`, `sort_order`, `status`, `leader`, `leader_phone`, `contact_phone`, `address`, `remark`, `create_time`, `update_time`, `org_path`) VALUES (9, '技术二部', 'TECH_TEAM_2', 4, 4, 2, 1, '吴组长', '13800138021', '13800138021', '北京市海淀区', '技术二组', NOW(), NOW(), '/1/2/4/9/')",
                "INSERT INTO `sys_organization` (`id`, `org_name`, `org_code`, `org_level`, `parent_id`, `sort_order`, `status`, `leader`, `leader_phone`, `contact_phone`, `address`, `remark`, `create_time`, `update_time`, `org_path`) VALUES (10, '运营部', 'OPERATIONS_DEPT', 3, 3, 1, 1, '郑经理', '13800138014', '13800138014', '上海市浦东新区', '运营部门', NOW(), NOW(), '/1/3/10/')",
                "INSERT INTO `sys_organization` (`id`, `org_name`, `org_code`, `org_level`, `parent_id`, `sort_order`, `status`, `leader`, `leader_phone`, `contact_phone`, `address`, `remark`, `create_time`, `update_time`, `org_path`) VALUES (11, '销售部', 'SALES_DEPT', 3, 3, 2, 1, '冯经理', '13800138015', '13800138015', '上海市浦东新区', '销售部门', NOW(), NOW(), '/1/3/11/')",
                "INSERT INTO `sys_organization` (`id`, `org_name`, `org_code`, `org_level`, `parent_id`, `sort_order`, `status`, `leader`, `leader_phone`, `contact_phone`, `address`, `remark`, `create_time`, `update_time`, `org_path`) VALUES (12, '客服部', 'CS_DEPT', 3, 3, 3, 1, '陈经理', '13800138016', '13800138016', '上海市浦东新区', '客服部门', NOW(), NOW(), '/1/3/12/')"
            };

            for (String sql : orgSqls) {
                try {
                    jdbcTemplate.execute(sql);
                    orgExecutedCount++;
                    log.info("执行组织数据SQL成功: {}", sql.substring(0, Math.min(80, sql.length())));
                } catch (Exception e) {
                    log.warn("组织数据SQL执行失败: {}, 错误: {}", sql.substring(0, Math.min(80, sql.length())) + "...", e.getMessage());
                }
            }

            resultInfo.append("组织架构数据创建完成，成功执行 ").append(orgExecutedCount).append(" 条语句\n");

            // 2. 为admin用户分配组织权限
            String[] userOrgSqls = {
                "INSERT INTO `sys_user_login_org` (`user_id`, `org_id`, `is_default`, `create_time`, `update_time`) VALUES (1, 1, 1, NOW(), NOW())",
                "INSERT INTO `sys_user_login_org` (`user_id`, `org_id`, `is_default`, `create_time`, `update_time`) VALUES (1, 2, 0, NOW(), NOW())",
                "INSERT INTO `sys_user_login_org` (`user_id`, `org_id`, `is_default`, `create_time`, `update_time`) VALUES (1, 3, 0, NOW(), NOW())",
                "INSERT INTO `sys_user_login_org` (`user_id`, `org_id`, `is_default`, `create_time`, `update_time`) VALUES (1, 4, 0, NOW(), NOW())",
                "INSERT INTO `sys_user_login_org` (`user_id`, `org_id`, `is_default`, `create_time`, `update_time`) VALUES (1, 5, 0, NOW(), NOW())",
                "INSERT INTO `sys_user_login_org` (`user_id`, `org_id`, `is_default`, `create_time`, `update_time`) VALUES (1, 6, 0, NOW(), NOW())",
                "INSERT INTO `sys_user_login_org` (`user_id`, `org_id`, `is_default`, `create_time`, `update_time`) VALUES (1, 7, 0, NOW(), NOW())",
                "INSERT INTO `sys_user_login_org` (`user_id`, `org_id`, `is_default`, `create_time`, `update_time`) VALUES (1, 8, 0, NOW(), NOW())",
                "INSERT INTO `sys_user_login_org` (`user_id`, `org_id`, `is_default`, `create_time`, `update_time`) VALUES (1, 9, 0, NOW(), NOW())",
                "INSERT INTO `sys_user_login_org` (`user_id`, `org_id`, `is_default`, `create_time`, `update_time`) VALUES (1, 10, 0, NOW(), NOW()))",
                "INSERT INTO `sys_user_login_org` (`user_id`, `org_id`, `is_default`, `create_time`, `update_time`) VALUES (1, 11, 0, NOW(), NOW()))",
                "INSERT INTO `sys_user_login_org` (`user_id`, `org_id`, `is_default`, `create_time`, `update_time`) VALUES (1, 12, 0, NOW(), NOW()))"
            };

            for (String sql : userOrgSqls) {
                try {
                    jdbcTemplate.execute(sql);
                    userOrgExecutedCount++;
                    log.info("执行用户组织权限SQL成功: {}", sql.substring(0, Math.min(80, sql.length())));
                } catch (Exception e) {
                    log.warn("用户组织权限SQL执行失败: {}, 错误: {}", sql.substring(0, Math.min(80, sql.length())) + "...", e.getMessage());
                }
            }

            resultInfo.append("用户组织权限分配完成，成功执行 ").append(userOrgExecutedCount).append(" 条语句\n");

            // 3. 验证数据
            try {
                Integer orgCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_organization", Integer.class);
                Integer userOrgCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_user_login_org WHERE user_id = 1", Integer.class);
                Integer defaultOrgCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_user_login_org WHERE user_id = 1 AND is_default = 1", Integer.class);

                resultInfo.append(String.format("验证结果 - 组织总数: %d, admin用户组织权限数: %d, 默认组织数: %d\n",
                    orgCount, userOrgCount, defaultOrgCount));

                if (orgCount > 0 && userOrgCount > 0 && defaultOrgCount > 0) {
                    resultInfo.append("组织数据初始化成功！admin用户现在可以登录多个组织。\n");
                    return Result.success(resultInfo.toString());
                } else {
                    resultInfo.append("数据初始化可能存在问题，请检查数据库连接和表结构。\n");
                }
            } catch (Exception e) {
                resultInfo.append("验证数据失败: ").append(e.getMessage()).append("\n");
            }

            return Result.success(resultInfo.toString());

        } catch (Exception e) {
            log.error("初始化组织数据失败: {}", e.getMessage(), e);
            return Result.error("初始化失败: " + e.getMessage());
        }
    }

    /**
     * 补充缺失的菜单配置 - 将前端已有页面但数据库缺少的菜单添加进来
     */
    @PostMapping("/add-missing-menus")
    public Result<String> addMissingMenus() {
        try {
            StringBuilder resultInfo = new StringBuilder();
            int addedCount = 0;

            String[] menuSqls = {
                // ===== 系统管理(parent_id=1)下缺失的菜单 =====
                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(6, '权限分配', 1, 5, 'permission-assign', 'system/permission-assign/index', 'C', 1, 1, 'system:permission:assign', 'Lock', 'admin', NOW())",

                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(7, '权限矩阵', 1, 6, 'permission-matrix', 'system/permission-matrix/index', 'C', 1, 1, 'system:permission:matrix', 'Grid', 'admin', NOW())",

                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(8, '系统日志', 1, 7, 'logs', 'system/logs/index', 'C', 1, 1, 'system:log:list', 'Document', 'admin', NOW())",

                // ===== 资产管理(parent_id=10)下补充楼栋管理 =====
                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(14, '楼栋管理', 10, 4, 'building', 'asset/building/index', 'C', 1, 1, 'asset:building:list', 'OfficeBuilding', 'admin', NOW())",

                // ===== 商场管理(新模块) =====
                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(70, '商场管理', 0, 8, 'mall', NULL, 'M', 1, 1, NULL, 'Shop', 'admin', NOW())",

                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(71, '商场概览', 70, 1, 'overview', 'mall/overview/index', 'C', 1, 1, 'mall:overview:list', 'DataAnalysis', 'admin', NOW())",

                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(72, '楼层管理', 70, 2, 'floors', 'mall/floors/index', 'C', 1, 1, 'mall:floor:list', 'Grid', 'admin', NOW())",

                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(73, '商铺管理', 70, 3, 'shops', 'mall/shops/index', 'C', 1, 1, 'mall:shop:list', 'House', 'admin', NOW())",

                // ===== 租户管理(新模块) =====
                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(80, '租户管理', 0, 9, 'tenant', NULL, 'M', 1, 1, NULL, 'UserFilled', 'admin', NOW())",

                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(81, '租户合同', 80, 1, 'contracts', 'tenant/contracts/index', 'C', 1, 1, 'tenant:contract:list', 'Document', 'admin', NOW())",

                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(82, '租户缴费', 80, 2, 'payments', 'tenant/payments/index', 'C', 1, 1, 'tenant:payment:list', 'Money', 'admin', NOW())",

                // ===== 营销管理(新模块) =====
                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(90, '营销管理', 0, 10, 'marketing', NULL, 'M', 1, 1, NULL, 'Promotion', 'admin', NOW())",

                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(91, '营销活动', 90, 1, 'campaigns', 'marketing/campaigns/index', 'C', 1, 1, 'marketing:campaign:list', 'Bell', 'admin', NOW())",

                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(92, '优惠券管理', 90, 2, 'coupons', 'marketing/coupons/index', 'C', 1, 1, 'marketing:coupon:list', 'Ticket', 'admin', NOW())",

                // ===== 报表查询(parent_id=60)补充子菜单 =====
                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(62, '销售报表', 60, 2, 'sales', 'reports/sales/index', 'C', 1, 1, 'report:sales:view', 'Histogram', 'admin', NOW())",

                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(63, '流量报表', 60, 3, 'traffic', 'reports/traffic/index', 'C', 1, 1, 'report:traffic:view', 'TrendCharts', 'admin', NOW())",

                // ===== 能源管理(新模块) =====
                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(100, '能源管理', 0, 11, 'energy', NULL, 'M', 1, 1, NULL, 'Histogram', 'admin', NOW())",

                "INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES " +
                "(101, '设备管理', 100, 1, 'device', 'energy/device/index', 'C', 1, 1, 'energy:device:list', 'Monitor', 'admin', NOW())"
            };

            for (String sql : menuSqls) {
                try {
                    jdbcTemplate.execute(sql);
                    addedCount++;
                } catch (Exception e) {
                    log.warn("添加菜单失败: {}", e.getMessage());
                }
            }
            resultInfo.append("菜单添加完成，成功执行 ").append(addedCount).append(" 条\n");

            // 为admin角色(role_id=1)分配新增菜单的权限
            int[] newMenuIds = {6, 7, 8, 14, 70, 71, 72, 73, 80, 81, 82, 90, 91, 92, 62, 63, 100, 101};
            int permCount = 0;
            for (int menuId : newMenuIds) {
                try {
                    jdbcTemplate.execute("INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, " + menuId + ")");
                    permCount++;
                } catch (Exception e) {
                    log.warn("分配菜单权限失败: menuId={}, {}", menuId, e.getMessage());
                }
            }
            resultInfo.append("为admin角色分配了 ").append(permCount).append(" 个菜单权限\n");

            // 统计最终菜单数量
            try {
                Integer totalMenus = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_menu WHERE menu_type IN ('M', 'C')", Integer.class);
                resultInfo.append("当前目录/菜单总数: ").append(totalMenus).append("\n");
            } catch (Exception e) {
                log.warn("统计菜单数量失败: {}", e.getMessage());
            }

            resultInfo.append("请重新登录查看效果。");
            return Result.success(resultInfo.toString());

        } catch (Exception e) {
            log.error("补充缺失菜单失败: {}", e.getMessage(), e);
            return Result.error("补充菜单失败: " + e.getMessage());
        }
    }

    /**
     * 修复菜单可见性 - 将所有目录和菜单类型的visible设置为1
     */
    @PostMapping("/fix-menu-visibility")
    public Result<String> fixMenuVisibility() {
        try {
            StringBuilder resultInfo = new StringBuilder();

            // 查询当前visible=0的M和C类型菜单数量
            Integer hiddenCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_menu WHERE visible = 0 AND menu_type IN ('M', 'C')", Integer.class);
            resultInfo.append("当前隐藏的目录/菜单数量: ").append(hiddenCount).append("\n");

            // 将所有M和C类型菜单的visible设置为1
            jdbcTemplate.execute("UPDATE sys_menu SET visible = 1 WHERE menu_type IN ('M', 'C') AND visible = 0");

            // 验证更新结果
            Integer remainingHidden = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_menu WHERE visible = 0 AND menu_type IN ('M', 'C')", Integer.class);
            Integer totalVisible = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_menu WHERE visible = 1 AND menu_type IN ('M', 'C')", Integer.class);

            resultInfo.append("更新后仍隐藏的数量: ").append(remainingHidden).append("\n");
            resultInfo.append("当前可见的目录/菜单总数: ").append(totalVisible).append("\n");
            resultInfo.append("菜单可见性修复完成！请重新登录查看效果。");

            log.info("菜单可见性修复完成: 修复了{}个菜单", hiddenCount);
            return Result.success(resultInfo.toString());

        } catch (Exception e) {
            log.error("修复菜单可见性失败: {}", e.getMessage(), e);
            return Result.error("修复失败: " + e.getMessage());
        }
    }

    /**
     * 初始化权限矩阵表结构和数据
     */
    @PostMapping("/init-permission-matrix")
    public Result<String> initPermissionMatrix() {
        try {
            log.info("开始初始化权限矩阵表结构和数据");
            StringBuilder resultInfo = new StringBuilder();

            // 执行权限矩阵扩展表结构脚本
            resultInfo.append(executeSqlScript("13_permission_matrix_extension.sql", "权限矩阵表结构"));

            // 执行权限矩阵初始化数据脚本
            resultInfo.append(executeSqlScript("14_init_permission_matrix_data.sql", "权限矩阵初始数据"));

            log.info("权限矩阵初始化完成");
            return Result.success(resultInfo.toString());

        } catch (Exception e) {
            log.error("初始化权限矩阵失败: {}", e.getMessage(), e);
            return Result.error("初始化失败: " + e.getMessage());
        }
    }

    /**
     * 执行SQL脚本的通用方法
     */
    private String executeSqlScript(String scriptFileName, String scriptDescription) {
        try {
            StringBuilder resultInfo = new StringBuilder();

            // 尝试从项目目录读取SQL脚本
            String[] scriptPaths = {
                "sql/" + scriptFileName,
                "../../../../../database/sql/" + scriptFileName,
                "../../../database/sql/" + scriptFileName,
                "D:/Rebuild4PR/database/sql/" + scriptFileName
            };

            String sqlScript = null;
            for (String path : scriptPaths) {
                try {
                    // 首先尝试类路径
                    Resource resource = new ClassPathResource(path);
                    if (resource.exists()) {
                        sqlScript = FileCopyUtils.copyToString(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8));
                        log.info("从类路径读取脚本成功: {}", path);
                        break;
                    }
                } catch (Exception e) {
                    log.debug("从类路径读取脚本失败: {}, {}", path, e.getMessage());
                }

                // 如果类路径没有，尝试文件系统路径
                try {
                    java.io.File file = new java.io.File(path);
                    if (file.exists() && file.isFile()) {
                        sqlScript = new String(java.nio.file.Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
                        log.info("从文件系统读取脚本成功: {}", path);
                        break;
                    }
                } catch (Exception e) {
                    log.debug("从文件系统读取脚本失败: {}, {}", path, e.getMessage());
                }
            }

            if (sqlScript == null) {
                resultInfo.append(scriptDescription).append("脚本文件不存在: ").append(scriptFileName).append("\n");
                return resultInfo.toString();
            }

            // 分割SQL语句
            String[] sqlStatements = sqlScript.split(";");

            int executedCount = 0;
            int errorCount = 0;

            for (String sql : sqlStatements) {
                sql = sql.trim();
                if (!sql.isEmpty() && !sql.startsWith("--") && !sql.startsWith("/*") && !sql.startsWith("USE ")) {
                    try {
                        jdbcTemplate.execute(sql);
                        executedCount++;
                        log.info("执行SQL成功: {}", sql.substring(0, Math.min(50, sql.length())) + "...");
                    } catch (Exception e) {
                        errorCount++;
                        log.warn("SQL执行失败: {}, 错误: {}", sql.substring(0, Math.min(50, sql.length())) + "...", e.getMessage());
                        // 继续执行其他SQL语句
                    }
                }
            }

            resultInfo.append(scriptDescription).append("执行完成: 成功").append(executedCount).append("条, 失败").append(errorCount).append("条\n");
            return resultInfo.toString();

        } catch (Exception e) {
            log.error("执行SQL脚本失败: {}", e.getMessage(), e);
            return scriptDescription + "执行失败: " + e.getMessage() + "\n";
        }
    }
}