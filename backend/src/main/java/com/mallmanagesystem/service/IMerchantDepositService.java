package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.dto.*;
import com.mallmanagesystem.entity.MerchantDeposit;
import com.mallmanagesystem.vo.*;

import java.util.List;

/**
 * 保证金服务接口
 */
public interface IMerchantDepositService extends IService<MerchantDeposit> {

    /**
     * 分页查询
     */
    Page<DepositVO> getPage(Page<MerchantDeposit> page, Long merchantId, String depositType,
                            String status, String sourceType, String dateStart, String dateEnd);

    /**
     * 获取详情
     */
    DepositVO getDetail(Long id);

    /**
     * 新增保证金
     */
    MerchantDeposit create(DepositCreateDTO dto);

    /**
     * 更新保证金（仅待收状态可编辑）
     */
    MerchantDeposit update(Long id, DepositCreateDTO dto);

    /**
     * 删除保证金（仅待收状态可删除）
     */
    void deleteById(Long id);

    /**
     * 收款确认
     */
    MerchantDeposit receive(DepositReceiveDTO dto);

    /**
     * 发起扣款
     */
    DepositRecordVO deduct(DepositDeductDTO dto);

    /**
     * 发起退款
     */
    DepositRecordVO refund(DepositRefundDTO dto);

    /**
     * 商户申请抵扣
     */
    DepositRecordVO offsetApply(DepositOffsetDTO dto);

    /**
     * 意向金转正
     */
    MerchantDeposit convert(DepositConvertDTO dto);

    /**
     * 审批通过
     */
    void approve(DepositApprovalDTO dto);

    /**
     * 审批驳回
     */
    void reject(DepositApprovalDTO dto);

    /**
     * 执行操作（财务打款/扣款）
     */
    void execute(DepositExecuteDTO dto);

    /**
     * 取消操作记录
     */
    void cancelRecord(Long recordId, String remark);

    /**
     * 获取操作记录列表
     */
    List<DepositRecordVO> getRecords(Long depositId);

    /**
     * 获取时间线
     */
    List<DepositRecordVO> getTimeline(Long depositId);

    /**
     * 获取统计汇总
     */
    DepositSummaryVO getSummary();

    /**
     * 校验商户欠费
     */
    ArrearsCheckVO checkArrears(Long merchantId);

    /**
     * 根据合同ID查询保证金列表
     */
    List<MerchantDeposit> getByContractId(Long contractId);

    /**
     * 根据意向ID查询意向金
     */
    MerchantDeposit getByIntentionId(Long intentionId);

    /**
     * 生成保证金编号
     */
    String generateDepositNo();

    /**
     * 生成收据号
     */
    String generateReceiptNo();

    /**
     * 合同审批通过后，根据合同费用项目自动生成保证金应收记录
     * @param contractId 合同ID
     * @param contractNo 合同编号
     * @param merchantId 商户ID
     * @param merchantName 商户名称
     */
    void autoGenerateFromContract(Long contractId, String contractNo, Long merchantId, String merchantName);

    /**
     * 按费用项目分类获取保证金类型列表（给前端下拉用）
     */
    java.util.List<com.mallmanagesystem.entity.BaseFeeItem> getDepositTypes();

    /**
     * 按费用项目分类获取意向金类型列表（给前端下拉用）
     */
    java.util.List<com.mallmanagesystem.entity.BaseFeeItem> getIntentionTypes();
}
