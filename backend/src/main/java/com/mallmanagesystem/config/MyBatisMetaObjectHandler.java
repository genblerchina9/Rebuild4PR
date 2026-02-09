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
}
