package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.vo.ContractDetailVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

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
            @Param("offset") long offset,
            @Param("size") long size
    );

    /**
     * 查询合同总数（用于分页）
     */
    long selectContractCount(
            @Param("keyword") String keyword,
            @Param("contractStatus") String contractStatus,
            @Param("merchantId") Long merchantId
    );

    /**
     * 检查合同编号是否已存在
     */
    int checkContractNoExists(@Param("contractNo") String contractNo, @Param("excludeId") Long excludeId);

    /**
     * 根据资产ID查询有效合同
     */
    ContractDetailVO selectActiveContractByAssetId(@Param("assetId") Long assetId);
}
