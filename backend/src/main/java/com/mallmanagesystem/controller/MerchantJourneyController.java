package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.service.IMerchantJourneyService;
import com.mallmanagesystem.vo.MerchantJourneyVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 商户旅程控制器
 * 展示商户全生命周期时间线
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-24
 */
@Slf4j
@RestController
@RequestMapping("/merchant/journey")
@RequiredArgsConstructor
@Validated
public class MerchantJourneyController {

    private final IMerchantJourneyService journeyService;

    /**
     * 获取商户旅程详情
     */
    @GetMapping("/{merchantId}")
    @PreAuthorize("hasAuthority('merchant:journey:view')")
    public Result<MerchantJourneyVO> getJourney(@PathVariable @NotNull Long merchantId) {
        try {
            log.info("查询商户旅程, merchantId: {}", merchantId);
            MerchantJourneyVO result = journeyService.getJourney(merchantId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询商户旅程失败, merchantId: {}", merchantId, e);
            return Result.error("查询商户旅程失败: " + e.getMessage());
        }
    }

    /**
     * 搜索商户（用于旅程页面选择商户）
     */
    @GetMapping("/search")
    @PreAuthorize("hasAuthority('merchant:journey:view')")
    public Result<List<Map<String, Object>>> searchMerchants(@RequestParam String keyword) {
        try {
            List<Map<String, Object>> result = journeyService.searchMerchants(keyword);
            return Result.success(result);
        } catch (Exception e) {
            log.error("搜索商户失败, keyword: {}", keyword, e);
            return Result.error("搜索商户失败: " + e.getMessage());
        }
    }
}
