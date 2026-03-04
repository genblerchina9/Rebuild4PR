package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.WorkOrderCreateDTO;
import com.mallmanagesystem.entity.WorkOrder;
import com.mallmanagesystem.service.IWorkOrderService;
import com.mallmanagesystem.vo.WorkOrderVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 匿名工单 API (顾客扫码提交)
 *
 * @author system
 * @since 2026-03-03
 */
@Slf4j
@RestController
@RequestMapping("/public/wo")
@RequiredArgsConstructor
public class PublicWorkOrderController {

    private final IWorkOrderService workOrderService;

    /**
     * 顾客扫码提交工单
     */
    @PostMapping("/submit")
    public Result<Map<String, String>> submit(@RequestBody WorkOrderCreateDTO dto) {
        try {
            // 基本校验
            if (dto.getTitle() == null || dto.getTitle().isEmpty()) {
                return Result.error("标题不能为空");
            }

            dto.setSource("PUBLIC");
            WorkOrder order = workOrderService.createPublicOrder(dto);

            Map<String, String> result = new HashMap<String, String>();
            result.put("orderNo", order.getOrderNo());
            result.put("queryCode", order.getQueryCode());
            return Result.success(result);
        } catch (Exception e) {
            log.error("匿名提交工单失败", e);
            return Result.error("提交失败，请稍后重试");
        }
    }

    /**
     * 通过查询码查询工单状态
     */
    @GetMapping("/query")
    public Result<WorkOrderVO> queryByCode(@RequestParam String queryCode) {
        if (queryCode == null || queryCode.length() != 6) {
            return Result.error("请输入6位查询码");
        }

        WorkOrderVO vo = workOrderService.getByQueryCode(queryCode);
        if (vo == null) {
            return Result.error("未找到对应工单");
        }
        return Result.success(vo);
    }
}
