package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.MerchantRenovation;
import com.mallmanagesystem.mapper.MerchantRenovationMapper;
import com.mallmanagesystem.service.IRenovationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * 装修管理服务实现
 *
 * @author system
 * @since 2026-02-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RenovationServiceImpl extends ServiceImpl<MerchantRenovationMapper, MerchantRenovation>
        implements IRenovationService {

    private final MerchantRenovationMapper renovationMapper;

    @Override
    public IPage<MerchantRenovation> selectPage(Page<MerchantRenovation> page, MerchantRenovation query, String keyword) {
        return renovationMapper.selectRenovationPage(page, query, keyword);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createRenovation(MerchantRenovation renovation) {
        try {
            if (renovation.getShopId() == null) {
                throw BusinessException.badRequest("铺位不能为空");
            }

            // 设置默认值
            if (renovation.getStatus() == null) {
                renovation.setStatus("APPLIED");
            }
            if (renovation.getStatusFlag() == null) {
                renovation.setStatusFlag(1);
            }
            if (renovation.getApplyDate() == null) {
                renovation.setApplyDate(LocalDate.now());
            }

            boolean result = this.save(renovation);
            if (!result) {
                throw BusinessException.systemError("创建装修申请失败");
            }

            log.info("创建装修申请成功, id={}, shopId={}", renovation.getId(), renovation.getShopId());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建装修申请失败", e);
            throw BusinessException.systemError("创建装修申请失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void permit(Long id, String permitBy) {
        try {
            MerchantRenovation renovation = this.getById(id);
            if (renovation == null) {
                throw BusinessException.notFound("装修记录不存在");
            }

            validateStatusTransition(renovation.getStatus(), "PERMITTED");

            renovation.setStatus("PERMITTED");
            renovation.setPermitDate(LocalDate.now());
            renovation.setPermitBy(permitBy);

            boolean result = this.updateById(renovation);
            if (!result) {
                throw BusinessException.systemError("许可装修失败");
            }

            log.info("装修许可成功, id={}, permitBy={}", id, permitBy);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("许可装修失败, id={}", id, e);
            throw BusinessException.systemError("许可装修失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void startWork(Long id) {
        try {
            MerchantRenovation renovation = this.getById(id);
            if (renovation == null) {
                throw BusinessException.notFound("装修记录不存在");
            }

            validateStatusTransition(renovation.getStatus(), "IN_PROGRESS");

            renovation.setStatus("IN_PROGRESS");
            renovation.setActualStartDate(LocalDate.now());

            boolean result = this.updateById(renovation);
            if (!result) {
                throw BusinessException.systemError("开始施工失败");
            }

            log.info("开始施工成功, id={}", id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("开始施工失败, id={}", id, e);
            throw BusinessException.systemError("开始施工失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeWork(Long id) {
        try {
            MerchantRenovation renovation = this.getById(id);
            if (renovation == null) {
                throw BusinessException.notFound("装修记录不存在");
            }

            validateStatusTransition(renovation.getStatus(), "COMPLETED");

            renovation.setStatus("COMPLETED");
            renovation.setActualEndDate(LocalDate.now());

            boolean result = this.updateById(renovation);
            if (!result) {
                throw BusinessException.systemError("完成施工失败");
            }

            log.info("完成施工成功, id={}", id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("完成施工失败, id={}", id, e);
            throw BusinessException.systemError("完成施工失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void accept(Long id, String acceptanceBy, String result, String remark) {
        try {
            MerchantRenovation renovation = this.getById(id);
            if (renovation == null) {
                throw BusinessException.notFound("装修记录不存在");
            }

            if (!"PASSED".equals(result) && !"FAILED".equals(result)) {
                throw BusinessException.badRequest("验收结果必须为 PASSED 或 FAILED");
            }

            // COMPLETED -> ACCEPTED (if PASSED) or REJECTED (if FAILED)
            String targetStatus = "PASSED".equals(result) ? "ACCEPTED" : "REJECTED";
            validateStatusTransition(renovation.getStatus(), targetStatus);

            renovation.setStatus(targetStatus);
            renovation.setAcceptanceDate(LocalDate.now());
            renovation.setAcceptanceBy(acceptanceBy);
            renovation.setAcceptanceResult(result);
            renovation.setAcceptanceRemark(remark);

            boolean updateResult = this.updateById(renovation);
            if (!updateResult) {
                throw BusinessException.systemError("验收操作失败");
            }

            log.info("装修验收完成, id={}, result={}, acceptanceBy={}", id, result, acceptanceBy);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("验收操作失败, id={}", id, e);
            throw BusinessException.systemError("验收操作失败");
        }
    }

    @Override
    public Map<String, Long> getStatistics() {
        List<Map<String, Object>> rawData = renovationMapper.selectCountByStatus();

        // 初始化所有状态
        Map<String, Long> statistics = new LinkedHashMap<>();
        statistics.put("APPLIED", 0L);
        statistics.put("PERMITTED", 0L);
        statistics.put("IN_PROGRESS", 0L);
        statistics.put("COMPLETED", 0L);
        statistics.put("ACCEPTED", 0L);
        statistics.put("REJECTED", 0L);

        // 填充实际数据
        for (Map<String, Object> row : rawData) {
            String status = (String) row.get("status");
            Number count = (Number) row.get("count");
            if (status != null && count != null) {
                statistics.put(status, count.longValue());
            }
        }

        return statistics;
    }

    /**
     * 校验状态流转是否合法
     *
     * 合法流转路径：
     *   APPLIED -> PERMITTED
     *   PERMITTED -> IN_PROGRESS
     *   IN_PROGRESS -> COMPLETED
     *   COMPLETED -> ACCEPTED
     *   COMPLETED -> REJECTED
     */
    private void validateStatusTransition(String currentStatus, String targetStatus) {
        Map<String, List<String>> allowedTransitions = new HashMap<>();
        allowedTransitions.put("APPLIED", Collections.singletonList("PERMITTED"));
        allowedTransitions.put("PERMITTED", Collections.singletonList("IN_PROGRESS"));
        allowedTransitions.put("IN_PROGRESS", Collections.singletonList("COMPLETED"));
        allowedTransitions.put("COMPLETED", Arrays.asList("ACCEPTED", "REJECTED"));

        List<String> allowed = allowedTransitions.get(currentStatus);
        if (allowed == null || !allowed.contains(targetStatus)) {
            throw BusinessException.badRequest(
                    String.format("状态不允许从 %s 变更为 %s", currentStatus, targetStatus));
        }
    }
}
