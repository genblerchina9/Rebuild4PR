package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SalesSummaryDaily;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;

@Mapper
public interface SalesSummaryDailyMapper extends BaseMapper<SalesSummaryDaily> {

    /**
     * 删除某日的所有快照（用于跑批前清理，保证幂等）。
     */
    int deleteBySaleDate(@Param("saleDate") LocalDate saleDate);

    /**
     * 从 sales_record + sales_item 聚合插入指定日期的快照。
     * 实现于 SalesSummaryDailyMapper.xml。
     * @return 写入的行数
     */
    int aggregateAndInsert(@Param("saleDate") LocalDate saleDate);
}
