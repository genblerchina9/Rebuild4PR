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

    // ==================== 合同变更相关 ====================

    /**
     * 获取生效日期所在的分段（用于变更切割）
     *
     * @param contractId    合同ID
     * @param effectiveDate 生效日期
     * @return 生效日期所在的分段（含子表数据），如果没有匹配返回null
     */
    ContractPeriod getPeriodContainingDate(Long contractId, LocalDate effectiveDate);

    /**
     * 删除指定日期之后的分段（含子表数据）
     * <p>用于合同变更时清理旧分段</p>
     *
     * @param contractId 合同ID
     * @param afterDate  生效日期（该日期之后的分段会被删除，包含该日期的分段会被切割）
     * @return 删除的分段数量
     */
    int deletePeriodsAfterDate(Long contractId, LocalDate afterDate);

    /**
     * 切割分段：将包含生效日期的分段切割为两段
     * <p>返回切割点之后的分段（需要重新配置的部分）</p>
     *
     * @param period        原分段
     * @param effectiveDate 生效日期
     * @return 切割后的新分段（生效日期开始的部分，无ID）
     */
    ContractPeriod splitPeriodAtDate(ContractPeriod period, LocalDate effectiveDate);

    /**
     * 批量保存变更后的分段（从指定日期开始）
     * <p>不删除旧数据，追加新分段</p>
     *
     * @param contractId    合同ID
     * @param periods       新分段列表（含子表数据）
     * @param startIndex    起始序号
     * @return 是否成功
     */
    boolean batchSaveAmendmentPeriods(Long contractId, List<ContractPeriod> periods, int startIndex);
}
