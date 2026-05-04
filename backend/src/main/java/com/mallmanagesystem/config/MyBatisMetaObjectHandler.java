package com.mallmanagesystem.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.mallmanagesystem.util.SecurityUtils;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MyBatis Plus 自动填充处理器
 *
 * @author System
 * @version 1.0.0
 */
@Component
public class MyBatisMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        String username = getCurrentUsername();
        // 使用 setFieldValByName 强制设值，避免 strictInsertFill 跳过 null
        if (metaObject.hasSetter("createBy") && getFieldValByName("createBy", metaObject) == null) {
            setFieldValByName("createBy", username, metaObject);
        }
        if (metaObject.hasSetter("updateBy") && getFieldValByName("updateBy", metaObject) == null) {
            setFieldValByName("updateBy", username, metaObject);
        }
        // orgId 自动填充：仅当业务侧未显式设置且当前用户上下文有 orgId 时
        if (metaObject.hasSetter("orgId") && getFieldValByName("orgId", metaObject) == null) {
            Long currentOrgId = getCurrentOrgIdSafe();
            if (currentOrgId != null) {
                setFieldValByName("orgId", currentOrgId, metaObject);
            }
        }
        // deptId 自动填充：仅当业务侧未显式设置且当前用户上下文有 deptId 时
        if (metaObject.hasSetter("deptId") && getFieldValByName("deptId", metaObject) == null) {
            Long currentDeptId = getCurrentDeptIdSafe();
            if (currentDeptId != null) {
                setFieldValByName("deptId", currentDeptId, metaObject);
            }
        }
        this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, LocalDateTime.now());
        this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
        this.strictInsertFill(metaObject, "deleted", Integer.class, 0);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        // 更新时强制覆盖 updateBy
        setFieldValByName("updateBy", getCurrentUsername(), metaObject);
        setFieldValByName("updateTime", LocalDateTime.now(), metaObject);
    }

    private String getCurrentUsername() {
        try {
            String username = SecurityUtils.getCurrentUsername();
            return username != null ? username : "";
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 安全获取当前用户的 orgId，无登录上下文（如系统初始化、定时任务）时返回 null。
     */
    private Long getCurrentOrgIdSafe() {
        try {
            return SecurityUtils.getCurrentOrgId();
        } catch (Exception e) {
            return null;
        }
    }

    private Long getCurrentDeptIdSafe() {
        try {
            return SecurityUtils.getCurrentDeptId();
        } catch (Exception e) {
            return null;
        }
    }
}
