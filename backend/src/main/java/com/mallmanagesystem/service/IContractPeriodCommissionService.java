package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.ContractPeriodCommission;

import java.util.List;

/**
 * 合同分段阶梯扣率Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
public interface IContractPeriodCommissionService extends IService<ContractPeriodCommission> {

    /**
     * 根据分段ID获取扣率列表
     *
     * @param periodId 分段ID
     * @return 扣率列表
     */
    List<ContractPeriodCommission> getByPeriodId(Long periodId);

    /**
     * 批量保存扣率配置
     *
     * @param periodId 分段ID
     * @param tiers    扣率列表
     * @return 是否成功
     */
    boolean batchSave(Long periodId, List<ContractPeriodCommission> tiers);

    /**
     * 删除分段所有扣率配置
     *
     * @param periodId 分段ID
     * @return 是否成功
     */
    boolean deleteByPeriodId(Long periodId);

    /**
     * 物理删除分段所有扣率配置（绕过逻辑删除）
     *
     * @param periodId 分段ID
     * @return 是否成功
     */
    boolean physicalDeleteByPeriodId(Long periodId);
}
