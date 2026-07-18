package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.dto.FeeImportResultDTO;
import com.mallmanagesystem.dto.ManualFeeDTO;
import com.mallmanagesystem.dto.BatchFeeDTO;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 合同月度费用分解Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
public interface IBillService extends IService<Bill> {

    /**
     * 根据合同ID获取月度费用列表
     *
     * @param contractId 合同ID
     * @return 月度费用列表
     */
    List<Bill> getByContractId(Long contractId);

    /**
     * 根据合同ID和年月获取月度费用列表
     *
     * @param contractId 合同ID
     * @param yearMonth  年月
     * @return 月度费用列表
     */
    List<Bill> getByContractIdAndMonth(Long contractId, String yearMonth);

    /**
     * 根据合同ID和期数获取月度费用列表
     *
     * @param contractId 合同ID
     * @param periodNum  期数
     * @return 月度费用列表
     */
    List<Bill> getByContractIdAndPeriodNum(Long contractId, Integer periodNum);

    /**
     * 根据分段ID获取月度费用列表
     *
     * @param periodId 分段ID
     * @return 月度费用列表
     */
    List<Bill> getByPeriodId(Long periodId);

    /**
     * 生成月度费用分解表（全量）
     *
     * @param contractId 合同ID
     * @return 是否成功
     */
    boolean generateMonthlyFee(Long contractId);

    /**
     * 生成月度费用分解表（从指定日期开始，用于合同变更重算）。
     * <p>递增累积与期数仍从头计算（保证 periodNum 与已存在账单接续），
     * 仅对 monthStart &gt;= startDate 的月份生成费用；startDate 之前的旧数据保持不变。</p>
     *
     * @param contractId 合同ID
     * @param startDate  生效日期（含），仅生成该日期及之后的月份
     * @return 是否成功
     */
    boolean generateMonthlyFee(Long contractId, java.time.LocalDate startDate);

    /**
     * 删除合同在指定日期及之后的月度费用（物理删除，变更重算前置清理）
     *
     * @param contractId 合同ID
     * @param startDate  起始日期（含）
     * @return 是否成功
     */
    boolean deleteBillsAfterDate(Long contractId, java.time.LocalDate startDate);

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
    Bill addManualFee(ManualFeeDTO dto);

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

    /**
     * 手动费用分页查询（全局，支持关联合同信息）
     *
     * @param page         分页参数
     * @param contractNo   合同编号
     * @param merchantName 商户名称
     * @param yearMonth    年月
     * @param feeSource    费用来源
     * @param status       状态筛选
     * @return 分页结果
     */
    Page<Map<String, Object>> getManualFeePage(Page<Map<String, Object>> page,
                                                String contractNo, String merchantName,
                                                String yearMonth, String feeSource,
                                                String status);

    /**
     * 审核确认费用（DRAFT → CONFIRMED）
     *
     * @param feeIds 费用ID列表
     * @return 确认条数
     */
    int confirmFees(List<Long> feeIds);

    /**
     * 退还费用
     *
     * @param feeId        费用ID
     * @param refundAmount 退还金额
     * @param remark       退还备注
     * @return 是否成功
     */
    boolean refundFee(Long feeId, BigDecimal refundAmount, String remark);

    /**
     * 重算扣点租金费用
     *
     * @param contractId 合同ID
     * @param yearMonth  年月(YYYY-MM)
     * @return 更新的费用条数
     */
    int recalculateCommissionFees(Long contractId, String yearMonth);

    /**
     * 将选中费用关联到已有账单
     *
     * @param feeIds 费用ID列表
     * @param billId 账单ID
     */
    void linkFeesToBill(List<Long> feeIds, Long billId);

    /**
     * 从选中费用生成独立账单
     *
     * @param feeIds 费用ID列表
     * @return 生成的账单
     */
    ContractPaymentPlan generateBillFromFees(List<Long> feeIds);

    /**
     * 批量自动导入结算（按合同+月份分组匹配已有账单/结算单）
     */
    Map<String, Object> autoLinkFees(List<Long> feeIds);

    /**
     * 导出月度费用分解Excel
     *
     * @param contractId 合同ID
     * @return Excel字节数组
     */
    byte[] exportMonthlyFees(Long contractId);

    /**
     * 更新单条月度费用（行内编辑）
     *
     * @param id          费用ID
     * @param actualAmount 实际金额
     */
    void updateFeeAmount(Long id, BigDecimal actualAmount);
}
