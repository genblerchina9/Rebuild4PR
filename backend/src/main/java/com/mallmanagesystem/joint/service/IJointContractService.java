package com.mallmanagesystem.joint.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.joint.dto.JointContractQueryDTO;
import com.mallmanagesystem.joint.dto.JointContractDetailVO;
import com.mallmanagesystem.joint.dto.JointContractListVO;
import com.mallmanagesystem.joint.dto.JointGuaranteePeriodDTO;
import com.mallmanagesystem.joint.dto.JointCommissionRateDTO;
import com.mallmanagesystem.joint.dto.JointPaymentFeeDTO;
import com.mallmanagesystem.joint.entity.JointContract;
import com.mallmanagesystem.joint.entity.JointGuaranteePeriod;
import com.mallmanagesystem.joint.entity.JointGuaranteeMonthly;
import com.mallmanagesystem.joint.entity.JointCommissionRate;
import com.mallmanagesystem.joint.entity.JointPaymentFee;

import java.math.BigDecimal;
import java.util.List;

/**
 * 联营合同服务接口
 *
 * @author system
 * @since 2026-03-28
 */
public interface IJointContractService extends IService<JointContract> {

    // ========== 合同基础操作 ==========
    /**
     * 分页查询合同列表
     */
    PageResult<JointContractListVO> getContractPage(JointContractQueryDTO query);

    /**
     * 获取合同详情
     */
    JointContractDetailVO getContractDetail(Long id);

    /**
     * 创建合同
     */
    Long createContract(JointContractDetailVO dto);

    /**
     * 更新合同
     */
    void updateContract(JointContractDetailVO dto);

    /**
     * 删除合同（草稿状态）
     */
    void deleteContract(Long id);

    /**
     * 提交审批
     */
    void submitForApproval(Long id);

    /**
     * 撤回审批
     */
    void withdrawApproval(Long id);

    /**
     * 续签合同
     */
    Long renewContract(Long sourceId, JointContractDetailVO dto);

    /**
     * 变更合同
     */
    Long changeContract(Long sourceId, JointContractDetailVO dto);

    /**
     * 终止合同
     */
    void terminateContract(Long id, String reason);

    // ========== 关联数据操作 ==========
    /**
     * 获取合同关联的铺位列表
     */
    List<Long> getContractShops(Long contractId);

    /**
     * 保存合同铺位关联
     */
    void saveContractShops(Long contractId, List<Long> shopIds);

    /**
     * 获取保底区段列表
     */
    List<JointGuaranteePeriod> getGuaranteePeriods(Long contractId);

    /**
     * 保存保底区段
     */
    void saveGuaranteePeriods(Long contractId, List<JointGuaranteePeriodDTO> periods);

    /**
     * 生成月度分解
     */
    void generateMonthlyBreakdown(Long contractId);

    /**
     * 获取月度分解列表
     */
    List<JointGuaranteeMonthly> getMonthlyBreakdown(Long contractId);

    // ========== 扣率设置操作 ==========
    /**
     * 获取扣率设置列表
     */
    List<JointCommissionRate> getCommissionRates(Long contractId);

    /**
     * 保存扣率设置
     */
    void saveCommissionRates(Long contractId, List<JointCommissionRateDTO> rates);

    // ========== 费用管理操作 ==========
    /**
     * 获取费用项目列表
     */
    List<JointPaymentFee> getPaymentFees(Long contractId);

    /**
     * 保存费用项目
     */
    void savePaymentFees(Long contractId, List<JointPaymentFeeDTO> fees);
}
