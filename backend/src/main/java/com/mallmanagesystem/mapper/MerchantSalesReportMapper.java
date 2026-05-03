package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.MerchantSalesReport;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 销售数据上报Mapper
 *
 * @author system
 * @since 2026-02-27
 */
@Mapper
public interface MerchantSalesReportMapper extends BaseMapper<MerchantSalesReport> {

    /**
     * 分页查询销售上报记录（含关联商户、品牌、铺位、合同信息）
     *
     * @param page 分页参数
     * @param query 查询条件
     * @param keyword 关键字搜索
     * @return 分页结果
     */
    IPage<MerchantSalesReport> selectReportPage(
            Page<MerchantSalesReport> page,
            @Param("query") MerchantSalesReport query,
            @Param("keyword") String keyword,
            @Param("dataScopeSql") String dataScopeSql
    );

    /**
     * 根据ID查询销售上报详情（含关联商户、品牌、铺位、合同信息）
     *
     * @param id 记录ID
     * @return 上报详情
     */
    MerchantSalesReport selectReportDetail(@Param("id") Long id);

    /**
     * 按状态统计销售上报记录数
     *
     * @return 各状态的数量
     */
    List<Map<String, Object>> selectCountByStatus();

    /**
     * 统计指定月份未上报的商户数量
     *
     * @param reportMonth 上报月份（YYYY-MM）
     * @return 未上报商户数量
     */
    int selectCountUnreported(@Param("reportMonth") String reportMonth);
}
