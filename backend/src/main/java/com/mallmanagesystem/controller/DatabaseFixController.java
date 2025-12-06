package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 数据库修复控制器（临时使用）
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Slf4j
@RestController
@RequestMapping("/database-fix")
public class DatabaseFixController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 修复用户表缺少的组织字段
     */
    @PostMapping("/add-org-fields")
    public Result<String> addOrgFields() {
        try {
            log.info("开始为sys_user表添加组织字段");

            // 检查字段是否已存在
            List<String> columns = jdbcTemplate.queryForList(
                "SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_NAME = 'sys_user' AND TABLE_SCHEMA = DATABASE()",
                String.class
            );

            // 添加org_id字段
            if (!columns.contains("org_id")) {
                jdbcTemplate.execute("ALTER TABLE `sys_user` ADD COLUMN `org_id` BIGINT COMMENT '所属组织ID' AFTER `dept_id`");
                log.info("添加org_id字段成功");
            } else {
                log.info("org_id字段已存在，跳过");
            }

            // 添加org_path字段
            if (!columns.contains("org_path")) {
                jdbcTemplate.execute("ALTER TABLE `sys_user` ADD COLUMN `org_path` VARCHAR(500) COMMENT '用户组织路径' AFTER `org_id`");
                log.info("添加org_path字段成功");
            } else {
                log.info("org_path字段已存在，跳过");
            }

            // 添加org_level字段
            if (!columns.contains("org_level")) {
                jdbcTemplate.execute("ALTER TABLE `sys_user` ADD COLUMN `org_level` INT COMMENT '用户组织层级' AFTER `org_path`");
                log.info("添加org_level字段成功");
            } else {
                log.info("org_level字段已存在，跳过");
            }

            // 为现有用户设置默认组织信息
            int updatedUsers = jdbcTemplate.update(
                "UPDATE `sys_user` SET `org_id` = 1, `org_path` = '/1/', `org_level` = 1 WHERE `org_id` IS NULL OR `org_id` = 0"
            );
            log.info("更新{}个用户的默认组织信息", updatedUsers);

            // 为admin用户设置特殊值
            int updatedAdmin = jdbcTemplate.update(
                "UPDATE `sys_user` SET `org_id` = 1, `org_path` = '/1/', `org_level` = 1 WHERE `username` = 'admin'"
            );
            log.info("更新admin用户的组织信息", updatedAdmin);

            return Result.success("数据库修复成功！添加了组织字段并更新了用户数据");
        } catch (Exception e) {
            log.error("数据库修复失败", e);
            return Result.error("数据库修复失败：" + e.getMessage());
        }
    }
}