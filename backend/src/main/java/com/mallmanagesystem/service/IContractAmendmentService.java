package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.ContractAmendment;

import java.util.List;

public interface IContractAmendmentService extends IService<ContractAmendment> {

    /**
     * 创建变更申请
     */
    ContractAmendment createAmendment(Long contractId);

    /**
     * 修改变更申请（更新after_data等）
     */
    boolean updateAmendment(ContractAmendment amendment);

    /**
     * 获取变更详情
     */
    ContractAmendment getAmendmentDetail(Long amendmentId);

    /**
     * 获取合同的变更记录列表
     */
    List<ContractAmendment> getAmendmentList(Long contractId);

    /**
     * 提交变更审批
     */
    boolean submitAmendment(Long amendmentId);

    /**
     * 删除变更草稿
     */
    boolean deleteAmendment(Long amendmentId);

    /**
     * 应用变更（审批通过后调用）
     */
    void applyAmendment(Long amendmentId, String operator);
}
