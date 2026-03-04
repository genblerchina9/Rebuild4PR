package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.RenovationFee;

import java.util.List;

/**
 * 装修费用记录服务接口
 */
public interface IRenovationFeeService extends IService<RenovationFee> {

    /**
     * 根据开业筹备ID查询费用列表
     */
    List<RenovationFee> getByRenovationId(Long renovationId);

    /**
     * 批量保存/更新费用记录（全量替换）
     */
    void saveOrUpdateFees(Long renovationId, List<RenovationFee> fees);
}
