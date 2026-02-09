package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.vo.ContractDetailVO;

/**
 * 招商合同服务接口
 *
 * @author system
 * @since 2026-02-09
 */
public interface IMerchantContractService extends IService<MerchantContract> {

    /**
     * 分页查询合同列表
     */
    PageResult<ContractDetailVO> getContractPage(Integer page, Integer size, String keyword,
                                                  String contractStatus, Long merchantId);

    /**
     * 获取合同详情
     */
    ContractDetailVO getContractDetail(Long id);

    /**
     * 创建合同
     */
    boolean createContract(MerchantContract contract);

    /**
     * 更新合同
     */
    boolean updateContract(MerchantContract contract);

    /**
     * 删除合同（逻辑删除）
     */
    boolean deleteContract(Long id);

    /**
     * 更新合同状态
     */
    boolean updateContractStatus(Long id, String contractStatus);

    /**
     * 从意向结转创建合同（核心）
     */
    ContractDetailVO createFromIntention(Long intentionId);
}
