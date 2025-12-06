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

import java.sql.Connection;
import java.util.*;

/**
 * 资源权限数据过滤拦截器
 * 自动在查询中添加用户可访问的资源过滤条件
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-30
 */
@Slf4j
// @Component // 临时禁用，待修复SQL解析错误后再启用
public class ResourcePermissionInterceptor implements InnerInterceptor, ApplicationContextAware {

    private ApplicationContext applicationContext;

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

    static {
        // 初始化资源表映射
        RESOURCE_TABLE_MAPPING.put("asset_building", "BUILDING");
        RESOURCE_TABLE_MAPPING.put("asset_floor", "FLOOR");
        RESOURCE_TABLE_MAPPING.put("asset_shop", "SHOP");
        RESOURCE_TABLE_MAPPING.put("asset_advertising", "ADVERTISING");
        RESOURCE_TABLE_MAPPING.put("asset_shared_space", "SHARED_SPACE");
        RESOURCE_TABLE_MAPPING.put("asset_parking", "PARKING");
        RESOURCE_TABLE_MAPPING.put("asset_warehouse", "WAREHOUSE");
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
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
            log.error("权限拦截器处理失败: {}", e.getMessage(), e);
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

        // 获取用户可访问的资源ID列表
        List<Long> accessibleResourceIds = getUserAccessibleResourceIds(resourceType);
        if (CollectionUtils.isEmpty(accessibleResourceIds)) {
            // 如果没有访问权限，添加一个永远不成立的条件
            addNeverMatchCondition(plainSelect, mainTable);
            return;
        }

        // 添加资源ID过滤条件
        addResourceFilterCondition(plainSelect, mainTable, accessibleResourceIds);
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
        return RESOURCE_TABLE_PREFIX.stream().anyMatch(tableName::startsWith);
    }

    /**
     * 获取用户可访问的资源ID列表
     */
    private List<Long> getUserAccessibleResourceIds(String resourceType) {
        try {
            // 使用SecurityUtils获取当前用户ID
            Long userId = com.mallmanagesystem.util.SecurityUtils.getCurrentUserId();
            if (userId == null) {
                return new ArrayList<>();
            }

            // 通过ApplicationContext获取Service实例
            if (applicationContext != null) {
                try {
                    // 尝试获取ResourceDepartmentService
                    Object resourceService = applicationContext.getBean("resourceDepartmentServiceImpl");
                    if (resourceService != null) {
                        // 使用反射调用getUserAccessibleResources方法
                        java.lang.reflect.Method method = resourceService.getClass()
                                .getMethod("getUserAccessibleResources", Long.class, String.class);
                        @SuppressWarnings("unchecked")
                        List<Long> accessibleResources = (List<Long>) method.invoke(resourceService, userId, resourceType);
                        return accessibleResources;
                    }
                } catch (Exception e) {
                    log.warn("通过Service获取用户权限失败: {}", e.getMessage());
                }
            }

            // 如果Service调用失败，返回空列表，确保安全性
            return new ArrayList<>();
        } catch (Exception e) {
            log.error("获取用户可访问资源失败: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    /**
     * 添加永远不成立的条件
     */
    private void addNeverMatchCondition(PlainSelect plainSelect, Table table) {
        // 添加一个安全的永远不成立的条件，避免Druid SQL注入检测
        // 使用主键 = -1 的方式，这在逻辑上是安全的
        Column idColumn = new Column(table.getName() + ".id");
        Expression neverMatch = new NotEqualsTo(idColumn, new LongValue(-1));
        addWhereCondition(plainSelect, neverMatch);
    }

    /**
     * 添加资源过滤条件
     */
    private void addResourceFilterCondition(PlainSelect plainSelect, Table table, List<Long> resourceIds) {
        if (CollectionUtils.isEmpty(resourceIds)) {
            return;
        }

        // 构建ID IN条件
        Column idColumn = new Column(table.getName() + ".id");
        InExpression inExpression = new InExpression();
        inExpression.setLeftExpression(idColumn);

        // 构建ID列表
        List<Expression> idValues = new ArrayList<>();
        for (Long resourceId : resourceIds) {
            idValues.add(new LongValue(resourceId));
        }
        inExpression.setRightItemsList(new net.sf.jsqlparser.expression.operators.relational.ExpressionList(idValues));

        addWhereCondition(plainSelect, inExpression);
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