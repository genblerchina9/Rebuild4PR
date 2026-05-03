package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.vo.ContractDetailVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.util.List;

/**
 * 招商合同Mapper
 *
 * @author system
 * @since 2026-02-09
 */
@Mapper
public interface MerchantContractMapper extends BaseMapper<MerchantContract> {

    /**
     * 查询合同详情（含关联商户、铺位、品牌名称）
     */
    ContractDetailVO selectContractDetail(@Param("id") Long id);

    /**
     * 分页查询合同列表（含关联名称）
     */
    List<ContractDetailVO> selectContractPage(
            @Param("keyword") String keyword,
            @Param("contractStatus") String contractStatus,
            @Param("merchantId") Long merchantId,
            @Param("assetId") Long assetId,
            @Param("contractType") String contractType,
            @Param("assetType") String assetType,
            @Param("offset") long offset,
            @Param("size") long size,
            @Param("dataScopeSql") String dataScopeSql
    );

    /**
     * 查询合同总数（用于分页）
     */
    long selectContractCount(
            @Param("keyword") String keyword,
            @Param("contractStatus") String contractStatus,
            @Param("merchantId") Long merchantId,
            @Param("assetId") Long assetId,
            @Param("contractType") String contractType,
            @Param("assetType") String assetType,
            @Param("dataScopeSql") String dataScopeSql
    );

    /**
     * 检查合同编号是否已存在
     */
    int checkContractNoExists(@Param("contractNo") String contractNo, @Param("excludeId") Long excludeId);

    /**
     * 查询所有生效合同（用于开业筹备选铺位）
     */
    List<ContractDetailVO> selectActiveContracts(@Param("dataScopeSql") String dataScopeSql);

    /**
     * 查询生效合同（支持关键字搜索：合同号、商户名、品牌名、商铺名）
     */
    List<ContractDetailVO> selectActiveContractsByKeyword(@Param("keyword") String keyword, @Param("dataScopeSql") String dataScopeSql);

    /**
     * 根据资产ID查询有效合同
     */
    ContractDetailVO selectActiveContractByAssetId(@Param("assetId") Long assetId);

    /**
     * 回写合同开业日期
     */
    @Update("UPDATE merchant_contract SET opening_date = #{openingDate}, update_time = NOW() WHERE id = #{contractId} AND deleted = 0")
    int updateOpeningDate(@Param("contractId") Long contractId, @Param("openingDate") LocalDate openingDate);

    /**
     * 物理删除合同（草稿状态真实删除）
     */
    @Update("DELETE FROM merchant_contract WHERE id = #{id}")
    int physicalDeleteById(@Param("id") Long id);

    /**
     * 查询当日最大合同编号（包含已删除记录，避免编号冲突）
     */
    @Select("SELECT contract_no FROM merchant_contract WHERE contract_no LIKE CONCAT(#{prefix}, '%') ORDER BY contract_no DESC LIMIT 1")
    String selectMaxContractNo(@Param("prefix") String prefix);

    /**
     * 查询合同链路（同一root_contract_id的所有合同）
     */
    List<MerchantContract> selectContractChain(@Param("rootContractId") Long rootContractId);

    /**
     * 统计续签序号
     */
    int countRenewals(@Param("rootContractId") Long rootContractId);

    /**
     * 查询已到期且有生效/待生效续签合同的原合同（定时归档用）
     */
    List<MerchantContract> selectExpiredParentsWithRenewal();

    /**
     * 查询待生效的续签合同（原合同已到期，续签合同可以激活）
     */
    List<MerchantContract> selectPendingEffectiveRenewals();
}
