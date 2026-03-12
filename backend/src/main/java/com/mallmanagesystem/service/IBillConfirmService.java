package com.mallmanagesystem.service;

import com.mallmanagesystem.common.Result;

import java.util.List;
import java.util.Map;

/**
 * 账单确认服务
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
public interface IBillConfirmService {

    /**
     * 商户确认账单
     *
     * @param billIds 账单ID列表
     * @return 确认结果
     */
    Result<Map<String, Object>> confirmBills(List<Long> billIds);
}
