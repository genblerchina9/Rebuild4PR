package com.mallmanagesystem.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

/**
 * 数据源配置类（用于临时禁用自动配置）
 */
@Configuration
@ConditionalOnProperty(name = "spring.datasource.enabled", havingValue = "false", matchIfMissing = false)
public class DataSourceConfig {
    // 临时禁用数据源自动配置
}