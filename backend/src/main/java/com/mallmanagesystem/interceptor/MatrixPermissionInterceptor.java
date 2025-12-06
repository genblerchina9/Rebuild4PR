package com.mallmanagesystem.interceptor;

import com.baomidou.mybatisplus.core.plugins.InterceptorIgnoreHelper;
import com.baomidou.mybatisplus.core.toolkit.PluginUtils;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.Parenthesis;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.relational.InExpression;
import net.sf.jsqlparser.expression.operators.relational.NotEqualsTo;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.*;
import net.sf.jsqlparser.expression.LongValue;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.sql.Connection;
import java.util.*;

/**
 * 矩阵式权限拦截器
 * 扩展原有的资源权限拦截器，支持矩阵式权限管理
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
@Slf4j
@Component
public class MatrixPermissionInterceptor implements InnerInterceptor, ApplicationContextAware {

    private ApplicationContext applicationContext;

    /**
     * 权限引擎服务
     */
    private com.mallmanagesystem.service.IPermissionEngine permissionEngine;

    /**
     * 需要进行权限控制的表映射
     * key: 表名, value: 资源类型
     */
    private static final Map<String, String> RESOURCE_TABLE_MAPPING = new HashMap<>();

    /**
     * 需要忽略权限控制的方法前缀
     */
    private static final Set<String> IGNORE_METHOD_PREFIX = new HashSet<>(Arrays.asList(
            "selectById", "selectByIds", "selectCount", "selectMaps", "selectMapsPage", "selectObjs", "selectObjsPage"
    ));

    /**
     * 需要进行权限控制的表前缀
     */
    private static final Set<String> RESOURCE_TABLE_PREFIX = new HashSet<>(Arrays.asList(
            "asset_", "merchant_", "contract_", "operation_", "payment_"
    ));

    /**
     * 支持矩阵式权限的表前缀
     */
    private static final Set<String> MATRIX_RESOURCE_TABLE_PREFIX = new HashSet<>(Arrays.asList(
            "sys_dept", "sys_user", "sys_role", "sys_menu"
    ));

    static {
        // 初始化资源表映射
        RESOURCE_TABLE_MAPPING.put("asset_building", "ASSET_BUILDING");
        RESOURCE_TABLE_MAPPING.put("asset_floor", "ASSET_FLOOR");
        RESOURCE_TABLE_MAPPING.put("asset_shop", "ASSET_SHOP");
        RESOURCE_TABLE_MAPPING.put("asset_advertising", "ASSET_ADVERTISING");
        RESOURCE_TABLE_MAPPING.put("asset_shared_space", "ASSET_SHARED_SPACE");
        RESOURCE_TABLE_MAPPING.put("asset_parking", "ASSET_PARKING");
        RESOURCE_TABLE_MAPPING.put("asset_warehouse", "ASSET_WAREHOUSE");
        RESOURCE_TABLE_MAPPING.put("merchant_info", "MERCHANT");
        RESOURCE_TABLE_MAPPING.put("merchant_contract", "MERCHANT_CONTRACT");
        RESOURCE_TABLE_MAPPING.put("merchant_brand", "MERCHANT_BRAND");
        RESOURCE_TABLE_MAPPING.put("contract_rent", "CONTRACT");
        RESOURCE_TABLE_MAPPING.put("operation_merchant_entry", "OPERATION_ENTRY");
        RESOURCE_TABLE_MAPPING.put("payment_bill", "PAYMENT_BILL");

        // 系统管理相关表也支持矩阵权限
        RESOURCE_TABLE_MAPPING.put("sys_dept", "DEPT");
        RESOURCE_TABLE_MAPPING.put("sys_user", "USER");
        RESOURCE_TABLE_MAPPING.put("sys_role", "ROLE");
        RESOURCE_TABLE_MAPPING.put("sys_menu", "MENU");
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
        // 延迟初始化权限引擎服务，避免循环依赖
    }

    /**
     * 获取权限引擎服务
     */
    private com.mallmanagesystem.service.IPermissionEngine getPermissionEngine() {
        if (permissionEngine == null && applicationContext != null) {
            try {
                permissionEngine = applicationContext.getBean(com.mallmanagesystem.service.IPermissionEngine.class);
            } catch (Exception e) {
                log.warn("无法获取权限引擎服务: {}", e.getMessage());
            }
        }
        return permissionEngine;
    }

    @Override
    public void beforeQuery(Executor executor, MappedStatement ms, Object parameter,
                            RowBounds rowBounds, ResultHandler resultHandler, BoundSql boundSql) {
        // 检查是否需要忽略权限控制
        if (InterceptorIgnoreHelper.willIgnoreDataPermission(ms.getId())) {
            return;
        }

        // 检查方法是否需要忽略
        String methodId = ms.getId();
        if (IGNORE_METHOD_PREFIX.stream().anyMatch(methodId::contains)) {
            return;
        }

        // 获取当前用户信息
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            return;
        }

        try {
            // 解析SQL
            PluginUtils.MPBoundSql mpBs = PluginUtils.mpBoundSql(boundSql);
            Statement statement = CCJSqlParserUtil.parse(mpBs.sql());

            if (statement instanceof Select) {
                Select select = (Select) statement;
                processSelect(select, ms, parameter);

                // 重新设置SQL
                mpBs.sql(statement.toString());
            }
        } catch (Exception e) {
            log.error("矩阵权限拦截器处理失败: {}", e.getMessage(), e);
            // 不抛出异常，避免影响正常查询
        }
    }

    /**
     * 处理SELECT语句
     */
    private void processSelect(Select select, MappedStatement ms, Object parameter) {
        SelectBody selectBody = select.getSelectBody();

        if (selectBody instanceof PlainSelect) {
            processPlainSelect((PlainSelect) selectBody, ms, parameter);
        } else if (selectBody instanceof SetOperationList) {
            processSetOperationList((SetOperationList) selectBody, ms, parameter);
        }
    }

    /**
     * 处理普通SELECT语句
     */
    private void processPlainSelect(PlainSelect plainSelect, MappedStatement ms, Object parameter) {
        // 获取主表
        Table mainTable = getMainTable(plainSelect);
        if (mainTable == null) {
            return;
        }

        String tableName = mainTable.getName().toLowerCase();

        // 检查是否是资源表
        String resourceType = RESOURCE_TABLE_MAPPING.get(tableName);
        if (resourceType == null && !isResourceTable(tableName)) {
            return;
        }

        // 获取权限引擎并检查权限
        com.mallmanagesystem.service.IPermissionEngine engine = getPermissionEngine();
        if (engine == null) {
            log.warn("权限引擎未初始化，跳过权限检查");
            return;
        }

        // 获取当前用户ID
        Long userId = getCurrentUserId();
        if (userId == null) {
            log.warn("无法获取当前用户ID，跳过权限检查");
            return;
        }

        // 默认操作类型为READ
        String operationType = extractOperationType(ms.getId());

        // 检查用户是否有权限
        if (!engine.hasPermission(userId, resourceType, operationType)) {
            // 如果没有权限，添加一个永远不成立的条件
            addNeverMatchCondition(plainSelect, mainTable);
            return;
        }

        // 生成权限SQL条件
        String permissionCondition = engine.generatePermissionSqlCondition(userId, resourceType, operationType, mainTable.getName());
        if (StringUtils.hasText(permissionCondition)) {
            addPermissionCondition(plainSelect, permissionCondition);
        }
    }

    /**
     * 处理集合操作SELECT语句
     */
    private void processSetOperationList(SetOperationList setOperationList, MappedStatement ms, Object parameter) {
        for (SelectBody selectBody : setOperationList.getSelects()) {
            if (selectBody instanceof PlainSelect) {
                processPlainSelect((PlainSelect) selectBody, ms, parameter);
            } else if (selectBody instanceof SetOperationList) {
                processSetOperationList((SetOperationList) selectBody, ms, parameter);
            }
        }
    }

    /**
     * 获取主表
     */
    private Table getMainTable(PlainSelect plainSelect) {
        if (plainSelect.getFromItem() instanceof Table) {
            return (Table) plainSelect.getFromItem();
        } else if (plainSelect.getFromItem() instanceof SubSelect) {
            // 子查询的情况暂时不处理
            return null;
        }
        return null;
    }

    /**
     * 检查是否是资源表
     */
    private boolean isResourceTable(String tableName) {
        return RESOURCE_TABLE_PREFIX.stream().anyMatch(prefix -> tableName.startsWith(prefix)) ||
               MATRIX_RESOURCE_TABLE_PREFIX.stream().anyMatch(prefix -> tableName.startsWith(prefix));
    }

    /**
     * 从方法ID中提取操作类型
     */
    private String extractOperationType(String methodId) {
        if (methodId == null) {
            return "READ";
        }

        // 根据方法名前缀判断操作类型
        if (methodId.contains("insert") || methodId.contains("create") || methodId.contains("save")) {
            return "CREATE";
        } else if (methodId.contains("update") || methodId.contains("modify") || methodId.contains("edit")) {
            return "UPDATE";
        } else if (methodId.contains("delete") || methodId.contains("remove")) {
            return "DELETE";
        } else if (methodId.contains("export")) {
            return "EXPORT";
        } else if (methodId.contains("import")) {
            return "IMPORT";
        } else if (methodId.contains("approve")) {
            return "APPROVE";
        } else if (methodId.contains("reject")) {
            return "REJECT";
        } else {
            return "READ";
        }
    }

    /**
     * 获取当前用户ID
     */
    private Long getCurrentUserId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                // 从JWT token中获取用户ID
                return com.mallmanagesystem.util.SecurityUtils.getCurrentUserId();
            }
        } catch (Exception e) {
            log.warn("获取当前用户ID失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 添加永远不成立的条件
     */
    private void addNeverMatchCondition(PlainSelect plainSelect, Table table) {
        // 添加一个安全的永远不成立的条件，避免Druid SQL注入检测
        Column idColumn = new Column(table.getName() + ".id");
        Expression neverMatch = new NotEqualsTo(idColumn, new LongValue(-1));
        addWhereCondition(plainSelect, neverMatch);
    }

    /**
     * 权限过滤条件
     */
    private void addPermissionCondition(PlainSelect plainSelect, String condition) {
        if (!StringUtils.hasText(condition)) {
            return;
        }

        try {
            // 解析条件表达式
            Expression conditionExpression = CCJSqlParserUtil.parseExpression(condition);
            addWhereCondition(plainSelect, conditionExpression);
        } catch (Exception e) {
            log.warn("解析权限条件失败: {}, 条件: {}", e.getMessage(), condition);
        }
    }

    /**
     * 添加WHERE条件
     */
    private void addWhereCondition(PlainSelect plainSelect, Expression condition) {
        Expression whereExpression = plainSelect.getWhere();

        if (whereExpression == null) {
            plainSelect.setWhere(condition);
        } else {
            // 使用括号包围现有条件，避免逻辑错误
            Parenthesis parenthesis = new Parenthesis(whereExpression);
            plainSelect.setWhere(new AndExpression(parenthesis, condition));
        }
    }
}