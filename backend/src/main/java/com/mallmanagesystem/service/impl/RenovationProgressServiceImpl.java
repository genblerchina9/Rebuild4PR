package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.RenovationProgress;
import com.mallmanagesystem.mapper.RenovationProgressMapper;
import com.mallmanagesystem.service.IRenovationProgressService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 施工进度/整改记录服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RenovationProgressServiceImpl extends ServiceImpl<RenovationProgressMapper, RenovationProgress>
        implements IRenovationProgressService {

    private final RenovationProgressMapper renovationProgressMapper;

    @Override
    public List<RenovationProgress> getByRenovationId(Long renovationId) {
        return renovationProgressMapper.selectByRenovationId(renovationId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addProgress(RenovationProgress progress) {
        if (progress.getRenovationId() == null) {
            throw BusinessException.badRequest("开业筹备ID不能为空");
        }
        progress.setType("PROGRESS");
        progress.setDeleted(0);
        this.save(progress);
        log.info("添加施工进度记录成功, renovationId={}, stage={}", progress.getRenovationId(), progress.getProgressStage());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addRectification(RenovationProgress rectification) {
        if (rectification.getRenovationId() == null) {
            throw BusinessException.badRequest("开业筹备ID不能为空");
        }
        if (!StringUtils.hasText(rectification.getDescription())) {
            throw BusinessException.badRequest("整改问题不能为空");
        }
        if (rectification.getRectificationDeadline() == null) {
            throw BusinessException.badRequest("整改期限不能为空");
        }
        rectification.setType("RECTIFICATION");
        rectification.setDeleted(0);
        this.save(rectification);
        log.info("添加整改通知成功, renovationId={}", rectification.getRenovationId());
    }
}
