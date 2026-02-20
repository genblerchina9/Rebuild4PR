package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.ContractPeriod;

import java.time.LocalDate;
import java.util.List;

/**
 * 合同分段Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
public interface IContractPeriodService extends IService<ContractPeriod> {

    /**
     * 根据合同ID获取分段列表（含子表数据）
     *
     * @param contractId 合同ID
     * @return 分段列表
     */
    List<ContractPeriod> getPeriodsByContractId(Long contractId);

    /**
     * 根据ID获取分段详情（含子表数据）
     *
     * @param id 分段ID
     * @return 分段详情
     */
    ContractPeriod getPeriodById(Long id);

    /**
     * 批量保存分段配置（含子表数据）
     *
     * @param contractId 合同ID
     * @param periods    分段列表
     * @return 是否成功
     */
    boolean batchSavePeriods(Long contractId, List<ContractPeriod> periods);

    /**
     * 创建分段
     *
     * @param period 分段
     * @return 是否成功
     */
    boolean createPeriod(ContractPeriod period);

    /**
     * 更新分段
     *
     * @param period 分段
     * @return 是否成功
     */
    boolean updatePeriod(ContractPeriod period);

    /**
     * 删除分段（含子表数据）
     *
     * @param id 分段ID
     * @return 是否成功
     */
    boolean deletePeriod(Long id);

    /**
     * 删除合同所有分段（含子表数据）
     *
     * @param contractId 合同ID
     * @return 是否成功
     */
    boolean deleteByContractId(Long contractId);

    /**
     * 自动分段（按自然年）
     *
     * @param contractId 合同ID
     * @param startDate  开始日期
     * @param endDate    结束日期
     * @return 分段列表
     */
    List<ContractPeriod> autoSplitByNaturalYear(Long contractId, LocalDate startDate, LocalDate endDate);

    /**
     * 自动分段（按合同年）
     *
     * @param contractId 合同ID
     * @param startDate  开始日期
     * @param endDate    结束日期
     * @return 分段列表
     */
    List<ContractPeriod> autoSplitByContractYear(Long contractId, LocalDate startDate, LocalDate endDate);
}
