package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.vo.ContractChainVO;
import com.mallmanagesystem.vo.ContractCompareVO;
import com.mallmanagesystem.vo.AssetOptionVO;
import com.mallmanagesystem.vo.ContractDetailVO;

import java.util.List;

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
                                                  String contractStatus, Long merchantId, Long assetId,
                                                  String contractType, String assetType);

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

    /**
     * 根据铺位ID查询生效合同
     */
    ContractDetailVO getActiveContractByAssetId(Long assetId);

    /**
     * 查询所有生效合同（用于开业筹备选铺位）
     */
    java.util.List<ContractDetailVO> getActiveContracts();

    /**
     * 查询生效合同（支持关键字搜索）
     */
    java.util.List<ContractDetailVO> getActiveContracts(String keyword);

    /**
     * 根据商户ID查询活跃合同实体
     *
     * @param merchantId 商户ID
     * @return 活跃合同列表
     */
    java.util.List<MerchantContract> getActiveContractsByMerchantId(Long merchantId);

    /**
     * 发起续签（基于原合同创建新合同草稿）
     */
    ContractDetailVO renewContract(Long contractId);

    /**
     * 获取续签对比数据
     */
    ContractCompareVO getRenewalCompare(Long newContractId);

    /**
     * 查询合同链路
     */
    ContractChainVO getContractChain(Long contractId);

    /**
     * 计算两个合同的结构化差异并序列化为JSON
     *
     * @param originalContractId 原合同ID
     * @param newContractId      新合同ID
     * @return JSON字符串
     */
    String buildContractDiffJson(Long originalContractId, Long newContractId);

    /**
     * 定时归档已到期且有续签合同的原合同，并激活待生效的续签合同
     *
     * @return 处理数量
     */
    int archiveExpiredParentContracts();

    /**
     * 激活待生效的续签合同（原合同已到期），返回已激活的合同ID列表
     */
    List<Long> activatePendingEffectiveRenewals();

    /**
     * 根据资产类型查询可选资产列表
     */
    List<AssetOptionVO> getAssetsByType(String assetType);
}
