package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.ContractFeeItem;

import java.util.List;

/**
 * 合同分段费用项Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
public interface IContractFeeItemService extends IService<ContractFeeItem> {

    /**
     * 根据合同ID获取费用项列表
     *
     * @param contractId 合同ID
     * @return 费用项列表
     */
    List<ContractFeeItem> getByContractId(Long contractId);

    /**
     * 根据分段ID获取费用项列表
     *
     * @param periodId 分段ID
     * @return 费用项列表
     */
    List<ContractFeeItem> getByPeriodId(Long periodId);

    /**
     * 批量保存费用项配置
     *
     * @param contractId 合同ID
     * @param periodId   分段ID（可为null）
     * @param feeItems   费用项列表
     * @return 是否成功
     */
    boolean batchSave(Long contractId, Long periodId, List<ContractFeeItem> feeItems);

    /**
     * 删除合同所有费用项
     *
     * @param contractId 合同ID
     * @return 是否成功
     */
    boolean deleteByContractId(Long contractId);

    /**
     * 删除分段所有费用项
     *
     * @param periodId 分段ID
     * @return 是否成功
     */
    boolean deleteByPeriodId(Long periodId);

    /**
     * 物理删除合同所有费用项（绕过逻辑删除）
     *
     * @param contractId 合同ID
     * @return 是否成功
     */
    boolean physicalDeleteByContractId(Long contractId);

    /**
     * 物理删除分段所有费用项（绕过逻辑删除）
     *
     * @param periodId 分段ID
     * @return 是否成功
     */
    boolean physicalDeleteByPeriodId(Long periodId);
}
