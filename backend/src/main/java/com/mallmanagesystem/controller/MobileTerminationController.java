package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.ContractTermination;
import com.mallmanagesystem.service.IContractTerminationService;
import com.mallmanagesystem.service.IMerchantAccountService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.ContractTerminationVO;
import com.mallmanagesystem.workflow.entity.WfTask;
import com.mallmanagesystem.workflow.mapper.WfTaskMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 小程序退场协调API（商户侧）
 *
 * <p>商户通过小程序查看退场进度、费用结算、确认物品交还</p>
 */
@Slf4j
@RestController
@RequestMapping("/mobile/termination")
@RequiredArgsConstructor
public class MobileTerminationController {

    private final IContractTerminationService terminationService;
    private final IMerchantAccountService merchantAccountService;
    private final WfTaskMapper wfTaskMapper;

    /**
     * 当前商户的退场记录
     */
    @GetMapping("/my-list")
    public Result<PageResult<ContractTerminationVO>> myList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            Long merchantId = merchantAccountService.getMerchantIdByUserId(userId);
            if (merchantId == null) {
                return Result.success(PageResult.<ContractTerminationVO>of(
                        Collections.<ContractTerminationVO>emptyList(), 0, size, page));
            }

            long offset = (long) (page - 1) * size;
            List<ContractTerminationVO> list = terminationService.getTerminationPage(
                    null, status, merchantId, offset, size);
            long total = terminationService.getTerminationCount(null, status, merchantId);

            return Result.success(PageResult.of(list, total, size, page));
        } catch (Exception e) {
            log.error("查询商户退场列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 退场详情 + 审批时间线
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getDetail(@PathVariable Long id) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            Long merchantId = merchantAccountService.getMerchantIdByUserId(userId);

            ContractTerminationVO detail = terminationService.getTerminationDetail(id);
            if (detail == null) {
                return Result.error("退场记录不存在");
            }

            // 权限校验：只能查看自己商户的退场记录
            if (merchantId != null && !merchantId.equals(detail.getMerchantId())) {
                return Result.error("无权查看此退场记录");
            }

            Map<String, Object> result = new HashMap<String, Object>();
            result.put("termination", detail);

            // 查询审批时间线
            if (detail.getApprovalInstanceId() != null) {
                try {
                    List<WfTask> tasks = wfTaskMapper.selectByProcessInstanceId(detail.getApprovalInstanceId());
                    List<Map<String, Object>> timeline = new ArrayList<Map<String, Object>>();
                    for (WfTask task : tasks) {
                        Map<String, Object> node = new HashMap<String, Object>();
                        node.put("nodeName", task.getTaskName());
                        node.put("assigneeName", task.getAssigneeName());
                        node.put("action", task.getAction());
                        node.put("completeTime", task.getCompleteTime());
                        node.put("comment", task.getComment());
                        node.put("status", task.getTaskStatus());
                        timeline.add(node);
                    }
                    result.put("approvalTimeline", timeline);
                } catch (Exception e) {
                    log.warn("查询审批时间线失败, instanceId={}", detail.getApprovalInstanceId(), e);
                    result.put("approvalTimeline", Collections.emptyList());
                }
            } else {
                result.put("approvalTimeline", Collections.emptyList());
            }

            return Result.success(result);
        } catch (Exception e) {
            log.error("查询退场详情失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 费用结算明细
     */
    @GetMapping("/{id}/settlement")
    public Result<Map<String, Object>> getSettlement(@PathVariable Long id) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            Long merchantId = merchantAccountService.getMerchantIdByUserId(userId);

            ContractTermination termination = terminationService.getById(id);
            if (termination == null) {
                return Result.error("退场记录不存在");
            }
            if (merchantId != null && !merchantId.equals(termination.getMerchantId())) {
                return Result.error("无权查看此退场记录");
            }

            Map<String, Object> settlement = terminationService.calculateSettlement(id);
            return Result.success(settlement);
        } catch (Exception e) {
            log.error("查询费用结算失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 商户确认物品交还（辅助凭证，不影响主流程状态）
     */
    @PostMapping("/{id}/handover")
    public Result<Void> confirmHandover(@PathVariable Long id,
                                         @RequestBody Map<String, Object> body) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            Long merchantId = merchantAccountService.getMerchantIdByUserId(userId);

            ContractTermination termination = terminationService.getById(id);
            if (termination == null) {
                return Result.error("退场记录不存在");
            }
            if (merchantId != null && !merchantId.equals(termination.getMerchantId())) {
                return Result.error("无权操作此退场记录");
            }
            if (Integer.valueOf(1).equals(termination.getHandoverConfirmed())) {
                return Result.error("已确认交还，无需重复操作");
            }

            // 更新交还确认信息
            termination.setHandoverConfirmed(1);
            termination.setHandoverTime(LocalDateTime.now());

            Object images = body.get("images");
            if (images != null) {
                termination.setHandoverImages(images.toString());
            }
            Object remark = body.get("remark");
            if (remark != null) {
                termination.setHandoverRemark(remark.toString());
            }

            terminationService.updateById(termination);
            log.info("商户确认交还, terminationId={}, userId={}", id, userId);
            return Result.success();
        } catch (Exception e) {
            log.error("确认交还失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }
}
