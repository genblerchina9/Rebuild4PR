package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.service.IDispatchService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 派单服务实现 - 负载最小优先算法
 *
 * @author system
 * @since 2026-03-03
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DispatchServiceImpl implements IDispatchService {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public Long autoAssign(Long orderId) {
        // 查询有 wo:process 权限的活跃用户
        List<Map<String, Object>> handlers = getAvailableHandlers(null);
        if (handlers.isEmpty()) {
            log.warn("自动派单失败: 无可用处理人, orderId={}", orderId);
            return null;
        }

        // 按处理中工单数升序，取第一个(负载最小)
        Map<String, Object> selected = handlers.get(0);
        Long userId = ((Number) selected.get("userId")).longValue();
        String realname = (String) selected.get("realname");

        log.info("自动派单: orderId={}, assignedTo={}, name={}", orderId, userId, realname);
        return userId;
    }

    @Override
    public List<Map<String, Object>> getAvailableHandlers(Long deptId) {
        // 获取当前用户的组织ID
        Long currentOrgId = SecurityUtils.getCurrentOrgId();
        log.info("获取可用处理人: deptId={}, currentOrgId={}", deptId, currentOrgId);

        // 查询有 wo:process 权限的用户(通过角色-菜单关联)
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT DISTINCT u.id AS userId, u.realname, u.username, d.dept_name AS deptName, ");
        sql.append("(SELECT COUNT(*) FROM wo_work_order wo WHERE wo.assigned_to = u.id ");
        sql.append("AND wo.status IN ('ASSIGNED','PROCESSING') AND wo.deleted = 0) AS processingCount ");
        sql.append("FROM sys_user u ");
        sql.append("LEFT JOIN sys_dept d ON u.dept_id = d.id AND d.deleted = 0 ");
        sql.append("INNER JOIN sys_user_role ur ON u.id = ur.user_id ");
        sql.append("INNER JOIN sys_role_menu rm ON ur.role_id = rm.role_id ");
        sql.append("INNER JOIN sys_menu m ON rm.menu_id = m.id AND m.perms = 'wo:process' ");
        sql.append("WHERE u.deleted = 0 AND u.status = 1 ");

        List<Object> params = new ArrayList<Object>();

        // 添加组织过滤
        if (currentOrgId != null) {
            sql.append("AND u.org_id = ? ");
            params.add(currentOrgId);
        }

        if (deptId != null) {
            sql.append("AND u.dept_id = ? ");
            params.add(deptId);
        }

        sql.append("ORDER BY processingCount ASC, u.id ASC");

        List<Map<String, Object>> result = jdbcTemplate.queryForList(sql.toString(), params.toArray());
        log.info("查询到可用处理人数量: {}", result.size());
        return result;
    }
}
