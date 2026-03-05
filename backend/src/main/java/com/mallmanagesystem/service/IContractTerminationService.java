package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.dto.ContractTerminationDTO;
import com.mallmanagesystem.entity.ContractTermination;
import com.mallmanagesystem.vo.ContractTerminationVO;

import java.util.List;
import java.util.Map;

/**
 * 合同退场服务接口
 */
public interface IContractTerminationService extends IService<ContractTermination> {

    /**
     * 创建退场申请（DRAFT），自动计算费用结算
     */
    ContractTerminationVO createTermination(ContractTerminationDTO dto);

    /**
     * 编辑退场（仅DRAFT状态可编辑）
     */
    ContractTerminationVO updateTermination(Long id, ContractTerminationDTO dto);

    /**
     * 退场详情
     */
    ContractTerminationVO getTerminationDetail(Long id);

    /**
     * 分页查询退场列表
     */
    PageResult<ContractTerminationVO> getTerminationPage(Integer page, Integer size,
                                                          String keyword, String status);

    /**
     * 删除退场（仅DRAFT）
     */
    boolean deleteTermination(Long id);

    /**
     * 提交退场审批
     */
    void submitForApproval(Long id);

    /**
     * 获取/重算费用结算明细
     */
    Map<String, Object> calculateSettlement(Long id);

    /**
     * 按合同ID查退场记录
     */
    List<ContractTerminationVO> getByContractId(Long contractId);

    /**
     * 按状态统计退场记录数
     */
    Map<String, Long> getStatistics();

    /**
     * 按商户分页查询退场列表（小程序商户侧）
     */
    List<ContractTerminationVO> getTerminationPage(String keyword, String status,
                                                     Long merchantId, long offset, int size);

    /**
     * 按商户查询退场总数（小程序商户侧）
     */
    long getTerminationCount(String keyword, String status, Long merchantId);

    /**
     * 招商确认通过时的业务逻辑
     * （铺位→PENDING_EXIT, 合同→TERMINATING, 取消未来费用, 标记退款）
     */
    void onRecruitmentConfirmed(Long terminationId);

    /**
     * 退场全部审批通过时的业务逻辑
     * （铺位→AVAILABLE, 合同→TERMINATED, 关闭意向, 关闭筹备）
     */
    void onTerminationApproved(Long terminationId);

    /**
     * 退场审批驳回/撤回时的业务逻辑（回退状态）
     */
    void onTerminationRejected(Long terminationId);
}
