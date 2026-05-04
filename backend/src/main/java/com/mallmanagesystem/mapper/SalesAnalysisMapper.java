package com.mallmanagesystem.mapper;

import com.mallmanagesystem.vo.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface SalesAnalysisMapper {

    List<SalesDailyReportVO> selectR1Daily(@Param("p") Map<String, Object> params);

    List<SalesDailyReportVO> selectR2Monthly(@Param("p") Map<String, Object> params);

    List<Map<String, Object>> selectR3Detail(@Param("p") Map<String, Object> params);

    List<SalesRankingVO> selectR4Ranking(@Param("p") Map<String, Object> params);

    List<SalesStructureVO> selectR5Structure(@Param("p") Map<String, Object> params);

    List<SalesCustomerVO> selectR6Customer(@Param("p") Map<String, Object> params);

    List<SalesReturnVO> selectR7Return(@Param("p") Map<String, Object> params);

    List<SalesTrendVO> selectR8Trend(@Param("p") Map<String, Object> params);

    /** R2 同比：查去年同期的汇总 */
    BigDecimal selectR2YoyAmount(@Param("p") Map<String, Object> params);

    /** R2 环比：查上月的汇总 */
    BigDecimal selectR2MomAmount(@Param("p") Map<String, Object> params);

    /** R4 排行贡献度：查总销售额 */
    BigDecimal selectR4TotalSales(@Param("p") Map<String, Object> params);
}
