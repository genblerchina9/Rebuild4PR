package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.ContractAmendment;
import com.mallmanagesystem.vo.ContractAmendmentPageVO;

import java.util.List;
import java.util.Map;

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

    /**
     * 获取合同变更页面数据（独立页面）
     */
    ContractAmendmentPageVO getAmendmentPage(Long contractId);

    /**
     * 获取变更详情（独立页面）
     */
    Map<String, Object> getAmendmentPageDetail(Long amendmentId);

    /**
     * 保存变更（完整数据）
     * @return 返回更新后的变更对象
     */
    ContractAmendment saveAmendment(Map<String, Object> params);

    /**
     * 获取合同详情（用于变更页面展示原合同信息）
     */
    Map<String, Object> getContractForAmendment(Long contractId);

    /**
     * 撤回变更审批
     */
    boolean withdrawAmendment(Long amendmentId);
}
