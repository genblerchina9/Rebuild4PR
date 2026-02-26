package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.ContractFreePeriod;

import java.util.List;

/**
 * 合同分段免租段Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
public interface IContractFreePeriodService extends IService<ContractFreePeriod> {

    /**
     * 根据合同ID获取免租段列表
     *
     * @param contractId 合同ID
     * @return 免租段列表
     */
    List<ContractFreePeriod> getByContractId(Long contractId);

    /**
     * 根据分段ID获取免租段列表
     *
     * @param periodId 分段ID
     * @return 免租段列表
     */
    List<ContractFreePeriod> getByPeriodId(Long periodId);

    /**
     * 批量保存免租段配置
     *
     * @param contractId  合同ID
     * @param periodId    分段ID（可为null）
     * @param freePeriods 免租段列表
     * @return 是否成功
     */
    boolean batchSave(Long contractId, Long periodId, List<ContractFreePeriod> freePeriods);

    /**
     * 删除合同所有免租段
     *
     * @param contractId 合同ID
     * @return 是否成功
     */
    boolean deleteByContractId(Long contractId);

    /**
     * 删除分段所有免租段
     *
     * @param periodId 分段ID
     * @return 是否成功
     */
    boolean deleteByPeriodId(Long periodId);

    /**
     * 计算免租天数
     *
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return 免租天数
     */
    int calculateFreeDays(java.time.LocalDate startDate, java.time.LocalDate endDate);

    /**
     * 物理删除合同所有免租段（绕过逻辑删除）
     *
     * @param contractId 合同ID
     * @return 是否成功
     */
    boolean physicalDeleteByContractId(Long contractId);

    /**
     * 物理删除分段所有免租段（绕过逻辑删除）
     *
     * @param periodId 分段ID
     * @return 是否成功
     */
    boolean physicalDeleteByPeriodId(Long periodId);
}
