package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 商品主数据Mapper
 */
@Mapper
public interface MerchantProductMapper extends BaseMapper<MerchantProduct> {

    /**
     * 分页查询商品主数据列表（含品类名、品牌名、绑定合同数）
     */
    List<MerchantProduct> selectProductPage(
            @Param("keyword") String keyword,
            @Param("categoryId") Long categoryId,
            @Param("productType") String productType,
            @Param("status") Integer status,
            @Param("businessMode") String businessMode,
            @Param("offset") long offset,
            @Param("size") long size
    );

    /**
     * 查询商品总数
     */
    long selectProductCount(
            @Param("keyword") String keyword,
            @Param("categoryId") Long categoryId,
            @Param("productType") String productType,
            @Param("status") Integer status,
            @Param("businessMode") String businessMode
    );

    /**
     * 统计商品被销售上报关联的次数
     */
    @Select("SELECT COUNT(1) FROM sales_record WHERE product_id = #{productId} AND deleted = 0")
    int countSalesReportByProductId(@Param("productId") Long productId);

    /**
     * 查询最大商品编码序号（全局）
     */
    @Select("SELECT product_code FROM merchant_product WHERE deleted = 0 AND product_code LIKE 'PRD-%' ORDER BY product_code DESC LIMIT 1")
    String selectMaxProductCode();
}
