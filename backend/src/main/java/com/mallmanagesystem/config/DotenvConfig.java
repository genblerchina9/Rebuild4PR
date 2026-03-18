package com.mallmanagesystem.config;

import io.github.cdimascio.dotenv.Dotenv;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * .env 文件加载配置
 * <p>
 * 在 Spring Boot 启动时自动加载项目根目录的 .env 文件，
 * 将其中的环境变量注入到 Spring Environment 中。
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-16
 */
@Slf4j
public class DotenvConfig implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    @Override
    public void initialize(ConfigurableApplicationContext applicationContext) {
        try {
            // 查找 .env 文件路径（项目根目录）
            String projectRoot = System.getProperty("user.dir");
            File projectDir = new File(projectRoot);
            File envFile = new File(projectDir, ".env");

            // 如果当前目录是 backend，则向上一级查找
            if (!envFile.exists() && projectDir.getName().equals("backend")) {
                envFile = new File(projectDir.getParent(), ".env");
            }

            if (!envFile.exists()) {
                log.info(".env 文件不存在，跳过加载: {}", envFile.getAbsolutePath());
                return;
            }

            log.info("加载 .env 文件: {}", envFile.getAbsolutePath());

            // 加载 .env 文件
            Dotenv dotenv = Dotenv.configure()
                    .directory(envFile.getParent())
                    .filename(".env")
                    .ignoreIfMissing()
                    .load();

            // 将 .env 中的变量添加到 Spring Environment
            ConfigurableEnvironment environment = applicationContext.getEnvironment();
            Map<String, Object> dotenvMap = new HashMap<>();

            dotenv.entries().forEach(entry -> {
                String key = entry.getKey();
                String value = entry.getValue();

                // 只有当系统环境变量中没有时才使用 .env 的值
                if (System.getenv(key) == null) {
                    dotenvMap.put(key, value);
                    log.debug("加载环境变量: {} = {}", key,
                            key.contains("SECRET") || key.contains("TOKEN") || key.contains("KEY")
                                    ? "***" : value);
                }
            });

            if (!dotenvMap.isEmpty()) {
                MapPropertySource propertySource = new MapPropertySource("dotenvProperties", dotenvMap);
                environment.getPropertySources().addFirst(propertySource);
                log.info("已加载 {} 个环境变量", dotenvMap.size());
            }

        } catch (Exception e) {
            log.warn("加载 .env 文件失败: {}", e.getMessage());
        }
    }
}
