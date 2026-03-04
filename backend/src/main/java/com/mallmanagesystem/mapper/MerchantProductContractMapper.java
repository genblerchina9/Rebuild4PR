package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantProductContract;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 商品-合同绑定Mapper
 */
@Mapper
public interface MerchantProductContractMapper extends BaseMapper<MerchantProductContract> {

    /**
     * 查询合同下的商品绑定列表（含商品名、编码、商户名）
     */
    List<MerchantProductContract> selectByContractId(@Param("contractId") Long contractId);

    /**
     * 查询合同的默认商品绑定
     */
    MerchantProductContract selectDefaultByContractId(@Param("contractId") Long contractId);

    /**
     * 查询商品的所有合同绑定
     */
    List<MerchantProductContract> selectByProductId(@Param("productId") Long productId);

    /**
     * 统计商品的绑定数
     */
    @Select("SELECT COUNT(1) FROM merchant_product_contract WHERE product_id = #{productId} AND deleted = 0")
    int countByProductId(@Param("productId") Long productId);
}
