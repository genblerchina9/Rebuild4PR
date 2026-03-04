package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.RenovationProgress;

import java.util.List;

/**
 * 施工进度/整改记录服务接口
 */
public interface IRenovationProgressService extends IService<RenovationProgress> {

    /**
     * 根据开业筹备ID查询进度记录列表
     */
    List<RenovationProgress> getByRenovationId(Long renovationId);

    /**
     * 添加进度记录
     */
    void addProgress(RenovationProgress progress);

    /**
     * 添加整改通知
     */
    void addRectification(RenovationProgress rectification);
}
