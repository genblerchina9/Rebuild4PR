package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.dto.FeeImportResultDTO;
import com.mallmanagesystem.dto.ManualFeeDTO;
import com.mallmanagesystem.dto.BatchFeeDTO;
import com.mallmanagesystem.entity.ContractMonthlyFee;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 合同月度费用分解Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
public interface IContractMonthlyFeeService extends IService<ContractMonthlyFee> {

    /**
     * 根据合同ID获取月度费用列表
     *
     * @param contractId 合同ID
     * @return 月度费用列表
     */
    List<ContractMonthlyFee> getByContractId(Long contractId);

    /**
     * 根据合同ID和年月获取月度费用列表
     *
     * @param contractId 合同ID
     * @param yearMonth  年月
     * @return 月度费用列表
     */
    List<ContractMonthlyFee> getByContractIdAndMonth(Long contractId, String yearMonth);

    /**
     * 根据分段ID获取月度费用列表
     *
     * @param periodId 分段ID
     * @return 月度费用列表
     */
    List<ContractMonthlyFee> getByPeriodId(Long periodId);

    /**
     * 生成月度费用分解表
     *
     * @param contractId 合同ID
     * @return 是否成功
     */
    boolean generateMonthlyFee(Long contractId);

    /**
     * 删除合同的月度费用分解表
     *
     * @param contractId 合同ID
     * @return 是否成功
     */
    boolean deleteByContractId(Long contractId);

    /**
     * 获取月度费用汇总（按月份汇总）
     *
     * @param contractId 合同ID
     * @return 月度汇总数据
     */
    List<Map<String, Object>> getMonthlySummary(Long contractId);

    /**
     * 获取费用项目汇总（按费用项汇总）
     *
     * @param contractId 合同ID
     * @return 费用项汇总数据
     */
    List<Map<String, Object>> getFeeItemSummary(Long contractId);

    /**
     * 手动录入费用
     *
     * @param dto 费用录入DTO
     * @return 创建的费用记录
     */
    ContractMonthlyFee addManualFee(ManualFeeDTO dto);

    /**
     * 批量录入费用
     *
     * @param dto 批量费用DTO
     * @return 成功数量和失败数量
     */
    Map<String, Object> batchAddFee(BatchFeeDTO dto);

    /**
     * 删除手动录入的费用（仅限未关联账单的）
     *
     * @param feeId 费用ID
     * @return 是否成功
     */
    boolean deleteManualFee(Long feeId);

    /**
     * 下载费用导入模板
     *
     * @return 模板字节数组
     */
    byte[] downloadImportTemplate();

    /**
     * 校验导入数据
     *
     * @param file Excel文件
     * @return 校验结果
     */
    FeeImportResultDTO validateImportData(MultipartFile file);

    /**
     * 确认导入
     *
     * @param importId 导入ID
     * @param generateBill 是否生成账单
     * @return 导入结果
     */
    FeeImportResultDTO confirmImportData(String importId, boolean generateBill);
}
