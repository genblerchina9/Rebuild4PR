package com.mallmanagesystem.invoice;

import com.mallmanagesystem.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 开票平台路由器
 * <p>
 * 根据系统配置路由到具体的开票平台实现。支持运行时切换平台。
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Component
public class InvoicePlatformRouter {

    private final Map<String, InvoicePlatformService> platformMap;

    @Value("${invoice.platform:BAIWANG}")
    private String platformCode;

    public InvoicePlatformRouter(List<InvoicePlatformService> services) {
        this.platformMap = services.stream()
                .collect(Collectors.toMap(
                        InvoicePlatformService::getPlatformCode,
                        Function.identity()
                ));
        log.info("开票平台路由器初始化完成，已注册平台: {}", platformMap.keySet());
    }

    /**
     * 获取当前激活的开票平台
     *
     * @return 开票平台服务
     */
    public InvoicePlatformService getActivePlatform() {
        String platform = platformCode;
        if (platform == null || platform.trim().isEmpty()) {
            platform = "BAIWANG"; // 默认使用百旺
        }

        InvoicePlatformService service = platformMap.get(platform);
        if (service == null) {
            throw new BusinessException("未配置开票平台: " + platform + "，可用平台: " + platformMap.keySet());
        }

        log.debug("使用开票平台: {}", platform);
        return service;
    }

    /**
     * 获取指定平台的服务（用于特殊场景）
     *
     * @param platformCode 平台代码
     * @return 开票平台服务
     */
    public InvoicePlatformService getPlatform(String platformCode) {
        InvoicePlatformService service = platformMap.get(platformCode);
        if (service == null) {
            throw new BusinessException("平台不存在: " + platformCode);
        }
        return service;
    }
}
