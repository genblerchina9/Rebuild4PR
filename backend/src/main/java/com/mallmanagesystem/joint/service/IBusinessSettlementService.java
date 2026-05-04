package com.mallmanagesystem.joint.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.joint.dto.*;
import com.mallmanagesystem.joint.entity.BusinessSettlement;
import com.mallmanagesystem.joint.calculator.JointCommissionCalculator.CommissionResult;

import java.math.BigDecimal;
import java.util.List;

/**
 * 联营结算服务接口
 *
 * @author system
 * @since 2026-03-28
 */
public interface IBusinessSettlementService extends IService<BusinessSettlement> {

    /**
     * 分页查询结算单列表
     */
    PageResult<JointSettlementListVO> getSettlementPage(JointSettlementQueryDTO query);

    /**
     * 生成月度结算单
     *
     * @param yearMonth   结算月份（YYYY-MM）
     * @param contractIds 合同ID列表，为空则生成所有生效合同
     */
    void generateMonthlySettlement(String yearMonth, List<Long> contractIds);
    /**
     * 手动生成单个合同结算单
     *
     * @param contractId 合同ID
     * @param yearMonth  结算月份（YYYY-MM）
     * @return 结算单ID
     */
    Long generateSettlement(Long contractId, String yearMonth);
    /**
     * 获取结算单详情
     */
    JointSettlementDetailVO getSettlementDetail(Long id);
    /**
     * 确认结算单
     */
    void confirmSettlement(Long id);
    /**
     * 执行清算
     *
     * @param id               结算单ID
     * @param adjustmentAmount 调整金额
     * @param remark           备注
     */
    void executeSettlement(Long id, BigDecimal adjustmentAmount, String remark);
    /**
     * 标记已支付
     *
     * @param id              结算单ID
     * @param paymentVoucher 支付凭证
     */
    void markAsPaid(Long id, String paymentVoucher);
    /**
     * 获取待清算列表
     *
     * @param contractId 合同ID
     * @return 待清算结算单列表
     */
    List<BusinessSettlement> getPendingSettlements(Long contractId);
    /**
     * 录入销售数据
     *
     * @param dto 销售数据
     */
    void inputSalesData(JointSalesDataInputDTO dto);
    /**
     * 批量录入销售数据
     *
     * @param dtoList 销售数据列表
     */
    void batchInputSalesData(List<JointSalesDataInputDTO> dtoList);
    /**
     * 计算结算结果
     *
     * @param contractId 合同ID
     * @param yearMonth  结算月份
     * @return 计算结果
     */
    CommissionResult calculateSettlementResult(Long contractId, String yearMonth);

    /**
     * 修改费用收款方式（同时重算应付金额）
     *
     * @param feeId            费用明细ID
     * @param collectionMethod 收款方式 DEDUCT/CASH
     */
    void updateFeeCollectionMethod(Long feeId, String collectionMethod);

    /**
     * 将手动费用导入联营结算单
     */
    void linkFeesToSettlement(List<Long> feeIds, Long settlementId);
}
