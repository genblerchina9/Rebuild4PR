package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.dto.BillAdjustDTO;
import com.mallmanagesystem.dto.ManualPlanDTO;
import com.mallmanagesystem.dto.PaymentRegisterDTO;
import com.mallmanagesystem.entity.ContractPaymentPlan;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 应收应付计划Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
public interface IContractPaymentPlanService extends IService<ContractPaymentPlan> {

    /**
     * 根据合同ID获取计划列表
     *
     * @param contractId 合同ID
     * @return 计划列表
     */
    List<ContractPaymentPlan> getByContractId(Long contractId);

    /**
     * 根据状态获取计划列表
     *
     * @param status 状态
     * @return 计划列表
     */
    List<ContractPaymentPlan> getByStatus(String status);

    /**
     * 获取逾期计划列表
     *
     * @return 逾期计划列表
     */
    List<ContractPaymentPlan> getOverduePlans();

    /**
     * 生成收付计划
     *
     * @param contractId 合同ID
     * @return 是否成功
     */
    boolean generatePaymentPlan(Long contractId);

    /**
     * 生成首期账单（合同生效时调用）
     *
     * @param contractId 合同ID
     * @return 是否成功
     */
    boolean generateFirstPeriodPlan(Long contractId);

    /**
     * 手动生成账单
     *
     * @param dto 手动生成账单DTO
     * @return 生成的账单
     */
    ContractPaymentPlan generateManualPlan(ManualPlanDTO dto);

    /**
     * 登记收款
     *
     * @param id          计划ID
     * @param paidAmount  实收金额
     * @param lateFeeAmount 滞纳金
     * @return 是否成功
     */
    boolean registerPayment(Long id, BigDecimal paidAmount, BigDecimal lateFeeAmount);

    /**
     * 登记收款（使用DTO）
     *
     * @param dto 收款登记DTO
     * @return 是否成功
     */
    boolean registerPayment(PaymentRegisterDTO dto);

    /**
     * 删除合同的收付计划
     *
     * @param contractId 合同ID
     * @return 是否成功
     */
    boolean deleteByContractId(Long contractId);

    /**
     * 更新逾期状态
     *
     * @return 更新的记录数
     */
    int updateOverdueStatus();

    /**
     * 计算滞纳金
     *
     * @param plan 计划
     * @return 滞纳金金额
     */
    BigDecimal calculateLateFee(ContractPaymentPlan plan);

    /**
     * 获取计划汇总
     *
     * @param contractId 合同ID
     * @return 汇总数据
     */
    Map<String, Object> getPlanSummary(Long contractId);

    /**
     * 全局账单分页查询
     *
     * @param page         分页参数
     * @param status       状态
     * @param contractNo   合同编号
     * @param merchantName 商户名称
     * @param dueDateStart 应付日期开始
     * @param dueDateEnd   应付日期结束
     * @param invoiceStatusFilter 开票状态过滤（NONE=可开票）
     * @param billable     是否只查询可开票账单
     * @return 分页结果
     */
    Page<ContractPaymentPlan> getGlobalPlanPage(Page<ContractPaymentPlan> page, String status, String contractNo, String merchantName, Long merchantId, String dueDateStart, String dueDateEnd, String invoiceStatusFilter, Boolean billable);

    /**
     * 从计划记录生成正式账单
     *
     * @param planId 计划记录ID
     * @return 生成的正式账单
     */
    ContractPaymentPlan generateBillFromPlan(Long planId);

    /**
     * 获取全局逾期汇总
     *
     * @return 汇总数据
     */
    Map<String, Object> getGlobalOverdueSummary();

    /**
     * 调整账单金额
     *
     * @param id  账单ID
     * @param dto 调整参数
     * @return 更新后的账单
     */
    ContractPaymentPlan adjustBillAmount(Long id, BillAdjustDTO dto);

    /**
     * 向已有账单中添加临时费用
     *
     * @param billId      账单ID
     * @param feeItemId   费用项目ID
     * @param feeItemName 费用项目名称
     * @param amount      金额
     * @param yearMonth   年月
     * @param remark      备注
     * @return 更新后的账单
     */
    ContractPaymentPlan addFeeToBill(Long billId, Long feeItemId, String feeItemName,
                                     BigDecimal amount, String yearMonth, String remark);

    /**
     * 重新生成账单（重新汇总关联费用）
     *
     * @param id 账单ID
     * @return 更新后的账单
     */
    ContractPaymentPlan regenerateBill(Long id);

    /**
     * 确认账单（PENDING → CONFIRMED，锁定不可修改）
     *
     * @param id 账单ID
     * @return 更新后的账单
     */
    ContractPaymentPlan confirmBill(Long id);

    /**
     * 批量生成或重新生成账单
     * <p>无billNo的计划 → 生成新账单；有billNo且状态为PENDING/PARTIAL/OVERDUE → 重新关联费用并重算金额</p>
     *
     * @param planIds 计划ID列表（上限50条）
     * @return 处理后的计划列表
     */
    List<ContractPaymentPlan> batchGenerateOrRegenerateBill(List<Long> planIds);

    /**
     * 获取已锁定的分段ID列表（已产生账单的分段）
     *
     * @param contractId 合同ID
     * @return 锁定的分段ID列表
     */
    List<Long> getLockedPeriodIds(Long contractId);

    /**
     * 删除合同在指定日期及之后的未支付收付计划（用于合同变更重算）。
     * <p>仅删除状态为 PENDING/OVERDUE 的计划，CONFIRMED/PAID/PARTIAL 不动。</p>
     *
     * @param contractId 合同ID
     * @param startDate  起始日期（含）
     * @return 删除的记录数
     */
    int deleteUnpaidPlansAfterDate(Long contractId, java.time.LocalDate startDate);

    /**
     * 从指定日期重新生成收付计划（合同变更应用后调用）。
     * <p>流程：删除生效日后未支付计划 → 重算该区间月度费用 → 按期数+收费主体重新汇总生成计划。
     * 源头校验已保证该区间无 CONFIRMED/PAID 账单。</p>
     *
     * @param contractId 合同ID
     * @param startDate  生效日期（含）
     * @return 是否成功
     */
    boolean regeneratePlansFromDate(Long contractId, java.time.LocalDate startDate);

    /**
     * 批量收款登记
     *
     * @param dto 批量收款登记DTO
     * @return 是否成功
     */
    boolean batchRegisterPayment(com.mallmanagesystem.dto.BatchPaymentRegisterDTO dto);

    /**
     * 按商户ID查询待收账单
     *
     * @param merchantId 商户ID
     * @return 待收账单列表
     */
    java.util.List<ContractPaymentPlan> getPendingByMerchantId(Long merchantId);
}
