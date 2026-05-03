package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.MerchantRenovation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 装修管理Mapper
 *
 * @author system
 * @since 2026-02-15
 */
@Mapper
public interface MerchantRenovationMapper extends BaseMapper<MerchantRenovation> {

    /**
     * 分页查询装修记录（含关联商户、品牌、铺位、合同信息）
     *
     * @param page 分页参数
     * @param query 查询条件
     * @param keyword 关键字搜索
     * @return 分页结果
     */
    IPage<MerchantRenovation> selectRenovationPage(
            Page<MerchantRenovation> page,
            @Param("query") MerchantRenovation query,
            @Param("keyword") String keyword,
            @Param("dataScopeSql") String dataScopeSql
    );

    /**
     * 根据ID查询装修记录（含关联商户、品牌、铺位、合同信息）
     *
     * @param id 记录ID
     * @return 装修记录（含关联信息）
     */
    MerchantRenovation selectRenovationById(@Param("id") Long id);

    /**
     * 按状态统计装修记录数
     *
     * @return 各状态的数量
     */
    List<Map<String, Object>> selectCountByStatus();
}
