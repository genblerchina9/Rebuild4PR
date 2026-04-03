package com.mallmanagesystem.voucher.adapter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ERP适配器工厂
 * 通过Spring自动注入所有ErpAdapter实现，按erpType选择对应适配器。
 */
@Slf4j
@Component
public class ErpAdapterFactory {

    private final Map<String, ErpAdapter> adapterMap = new ConcurrentHashMap<>();

    @Value("${erp.active:NC}")
    private String activeErpType;

    public ErpAdapterFactory(List<ErpAdapter> adapters) {
        for (ErpAdapter adapter : adapters) {
            adapterMap.put(adapter.getErpType().toUpperCase(), adapter);
            log.info("注册ERP适配器: {} - {}", adapter.getErpType(), adapter.getClass().getSimpleName());
        }
    }

    /**
     * 获取当前激活的适配器
     */
    public ErpAdapter getActiveAdapter() {
        return getAdapter(activeErpType);
    }

    /**
     * 根据ERP类型获取适配器
     *
     * @param erpType ERP类型编码（NC/KINGDEE/SAP）
     * @return 对应的适配器实例
     */
    public ErpAdapter getAdapter(String erpType) {
        ErpAdapter adapter = adapterMap.get(erpType != null ? erpType.toUpperCase() : activeErpType.toUpperCase());
        if (adapter == null) {
            throw new RuntimeException("未找到ERP适配器: " + erpType + "，已注册: " + adapterMap.keySet());
        }
        return adapter;
    }

    /**
     * 获取当前激活的ERP类型
     */
    public String getActiveErpType() {
        return activeErpType;
    }
}
