package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.entity.MerchantNegotiation;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.mapper.MerchantNegotiationMapper;
import com.mallmanagesystem.service.IMerchantNegotiationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 商户洽谈记录Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantNegotiationServiceImpl extends ServiceImpl<MerchantNegotiationMapper, MerchantNegotiation> implements IMerchantNegotiationService {

    private final MerchantNegotiationMapper merchantNegotiationMapper;
    private final MerchantInfoMapper merchantInfoMapper;

    @Override
    public PageResult<MerchantNegotiation> getNegotiationPage(Integer page, Integer size, String keyword, Long merchantId, Long assetId, String negotiationType, String result) {
        try {
            LambdaQueryWrapper<MerchantNegotiation> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantNegotiation::getDeleted, 0);

            // 关键词搜索
            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                        .like(MerchantNegotiation::getNegotiationContent, keyword)
                        .or()
                        .like(MerchantNegotiation::getLocation, keyword)
                );
            }

            // 商户ID过滤
            if (merchantId != null) {
                queryWrapper.eq(MerchantNegotiation::getMerchantId, merchantId);
            }

            // 铺位ID过滤
            if (assetId != null) {
                queryWrapper.eq(MerchantNegotiation::getAssetId, assetId);
            }

            // 洽谈方式过滤
            if (StringUtils.hasText(negotiationType)) {
                queryWrapper.eq(MerchantNegotiation::getNegotiationType, negotiationType);
            }

            // 洽谈结果过滤
            if (StringUtils.hasText(result)) {
                queryWrapper.eq(MerchantNegotiation::getResult, result);
            }

            // 排序
            queryWrapper.orderByAsc(MerchantNegotiation::getSortOrder)
                    .orderByDesc(MerchantNegotiation::getNegotiationDate);

            // 分页查询
            IPage<MerchantNegotiation> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            // 补充商户名称
            List<MerchantNegotiation> records = pageInfo.getRecords();
            if (!records.isEmpty()) {
                Set<Long> merchantIds = records.stream()
                        .map(MerchantNegotiation::getMerchantId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());
                if (!merchantIds.isEmpty()) {
                    Map<Long, String> nameMap = merchantInfoMapper.selectBatchIds(merchantIds)
                            .stream()
                            .collect(Collectors.toMap(MerchantInfo::getId, MerchantInfo::getMerchantName, (a, b) -> a));
                    records.forEach(r -> r.setMerchantName(nameMap.get(r.getMerchantId())));
                }
            }

            return PageResult.of(records, pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询洽谈记录列表失败", e);
            throw BusinessException.systemError("查询洽谈记录列表失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getAllNegotiations() {
        try {
            LambdaQueryWrapper<MerchantNegotiation> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(MerchantNegotiation::getDeleted, 0)
                    .orderByAsc(MerchantNegotiation::getSortOrder)
                    .orderByDesc(MerchantNegotiation::getNegotiationDate);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有洽谈记录列表失败", e);
            throw BusinessException.systemError("获取洽谈记录列表失败");
        }
    }

    @Override
    public MerchantNegotiation getNegotiationById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("洽谈ID不能为空");
            }

            MerchantNegotiation negotiation = this.getById(id);
            if (negotiation == null || negotiation.getDeleted() == 1) {
                throw BusinessException.notFound("洽谈记录不存在");
            }

            // 补充商户名称
            if (negotiation.getMerchantId() != null) {
                MerchantInfo merchant = merchantInfoMapper.selectById(negotiation.getMerchantId());
                if (merchant != null) {
                    negotiation.setMerchantName(merchant.getMerchantName());
                }
            }

            return negotiation;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取洽谈记录详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取洽谈记录详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createNegotiation(MerchantNegotiation negotiation) {
        try {
            if (negotiation == null) {
                throw BusinessException.badRequest("洽谈记录信息不能为空");
            }

            // 验证必填字段
            if (negotiation.getMerchantId() == null) {
                throw BusinessException.badRequest("商户ID不能为空");
            }

            // 设置默认值
            if (negotiation.getStatus() == null) {
                negotiation.setStatus(1);
            }
            if (negotiation.getSortOrder() == null) {
                negotiation.setSortOrder(0);
            }
            if (negotiation.getProbability() == null) {
                negotiation.setProbability(0);
            }
            if (!StringUtils.hasText(negotiation.getNegotiationType())) {
                negotiation.setNegotiationType("VISIT");
            }
            if (!StringUtils.hasText(negotiation.getResult())) {
                negotiation.setResult("CONTINUE");
            }
            if (negotiation.getNegotiationDate() == null) {
                negotiation.setNegotiationDate(LocalDateTime.now());
            }

            return this.save(negotiation);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建洽谈记录失败", e);
            throw BusinessException.systemError("创建洽谈记录失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateNegotiation(MerchantNegotiation negotiation) {
        try {
            if (negotiation == null || negotiation.getId() == null) {
                throw BusinessException.badRequest("洽谈ID不能为空");
            }

            // 检查洽谈记录是否存在
            MerchantNegotiation existingNegotiation = getNegotiationById(negotiation.getId());
            if (existingNegotiation == null) {
                throw BusinessException.notFound("洽谈记录不存在");
            }

            // 保持不能修改的字段
            negotiation.setCreateBy(existingNegotiation.getCreateBy());
            negotiation.setCreateTime(existingNegotiation.getCreateTime());

            return this.updateById(negotiation);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新洽谈记录失败", e);
            throw BusinessException.systemError("更新洽谈记录失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteNegotiation(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("洽谈ID不能为空");
            }

            // 检查洽谈记录是否存在
            MerchantNegotiation negotiation = this.getById(id);
            if (negotiation == null) {
                throw BusinessException.notFound("洽谈记录不存在");
            }

            // 使用 removeById 让 MyBatis-Plus 全局逻辑删除生效
            return this.removeById(id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除洽谈记录失败, id: {}", id, e);
            throw BusinessException.systemError("删除洽谈记录失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteNegotiations(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("洽谈ID列表不能为空");
            }

            // 使用 removeByIds 让 MyBatis-Plus 全局逻辑删除生效
            return this.removeByIds(ids);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除洽谈记录失败", e);
            throw BusinessException.systemError("批量删除洽谈记录失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateNegotiationStatus(Long id, Integer status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("洽谈ID不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            // 检查洽谈记录是否存在
            MerchantNegotiation negotiation = getNegotiationById(id);
            if (negotiation == null) {
                throw BusinessException.notFound("洽谈记录不存在");
            }

            negotiation.setStatus(status);
            negotiation.setUpdateTime(LocalDateTime.now());
            return this.updateById(negotiation);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新洽谈记录状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新洽谈记录状态失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getNegotiationsByMerchantId(Long merchantId) {
        try {
            if (merchantId == null) {
                throw BusinessException.badRequest("商户ID不能为空");
            }

            return merchantNegotiationMapper.selectNegotiationsByMerchantId(merchantId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据商户ID获取洽谈记录列表失败, merchantId: {}", merchantId, e);
            throw BusinessException.systemError("获取洽谈记录列表失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getNegotiationsByTaskId(Long taskId) {
        try {
            if (taskId == null) {
                throw BusinessException.badRequest("任务ID不能为空");
            }

            return merchantNegotiationMapper.selectNegotiationsByTaskId(taskId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据任务ID获取洽谈记录列表失败, taskId: {}", taskId, e);
            throw BusinessException.systemError("获取洽谈记录列表失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getNegotiationsByResult(String result) {
        try {
            if (!StringUtils.hasText(result)) {
                throw BusinessException.badRequest("洽谈结果不能为空");
            }

            return merchantNegotiationMapper.selectNegotiationsByResult(result);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据洽谈结果获取记录列表失败, result: {}", result, e);
            throw BusinessException.systemError("获取洽谈记录列表失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getNegotiationsByNegotiator(String negotiator) {
        try {
            if (!StringUtils.hasText(negotiator)) {
                throw BusinessException.badRequest("洽谈负责人不能为空");
            }

            return merchantNegotiationMapper.selectNegotiationsByNegotiator(negotiator);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据洽谈负责人获取记录列表失败, negotiator: {}", negotiator, e);
            throw BusinessException.systemError("获取洽谈记录列表失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getPendingFollowUps() {
        try {
            return merchantNegotiationMapper.selectPendingFollowUps();
        } catch (Exception e) {
            log.error("获取需要跟进的洽谈记录失败", e);
            throw BusinessException.systemError("获取需要跟进的洽谈记录失败");
        }
    }

    @Override
    public List<MerchantNegotiation> getRecentNegotiations(int limit) {
        try {
            return merchantNegotiationMapper.selectRecentNegotiations(limit);
        } catch (Exception e) {
            log.error("获取最近的洽谈记录失败, limit: {}", limit, e);
            throw BusinessException.systemError("获取最近洽谈记录失败");
        }
    }

    @Override
    public Map<String, Object> getNegotiationStatistics() {
        try {
            Map<String, Object> statistics = new HashMap<>();

            // 总洽谈记录数量
            long totalNegotiations = this.count();
            statistics.put("totalNegotiations", totalNegotiations);

            // 洽谈结果统计
            List<MerchantNegotiation> negotiations = this.list();
            Map<String, Long> resultStatistics = new HashMap<>();
            for (MerchantNegotiation negotiation : negotiations) {
                if (StringUtils.hasText(negotiation.getResult())) {
                    resultStatistics.merge(negotiation.getResult(), 1L, Long::sum);
                }
            }
            statistics.put("resultStatistics", resultStatistics);

            // 洽谈方式统计
            Map<String, Long> typeStatistics = new HashMap<>();
            for (MerchantNegotiation negotiation : negotiations) {
                if (StringUtils.hasText(negotiation.getNegotiationType())) {
                    typeStatistics.merge(negotiation.getNegotiationType(), 1L, Long::sum);
                }
            }
            statistics.put("typeStatistics", typeStatistics);

            // 需要跟进的洽谈数量
            LocalDate now = LocalDate.now();
            long pendingFollowUpCount = negotiations.stream()
                    .filter(n -> n.getDeleted() == 0)
                    .filter(n -> n.getFollowUpDate() != null && !n.getFollowUpDate().isBefore(now))
                    .filter(n -> "CONTINUE".equals(n.getResult()) || "NEGOTIATE".equals(n.getResult()))
                    .count();
            statistics.put("pendingFollowUpCount", pendingFollowUpCount);

            // 平均成功概率
            double avgProbability = negotiations.stream()
                    .filter(n -> n.getProbability() != null)
                    .mapToInt(MerchantNegotiation::getProbability)
                    .average()
                    .orElse(0.0);
            statistics.put("averageProbability", avgProbability);

            return statistics;
        } catch (Exception e) {
            log.error("获取洽谈记录统计信息失败", e);
            throw BusinessException.systemError("获取统计信息失败");
        }
    }
}
