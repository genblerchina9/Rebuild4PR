package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.WorkOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 工单Mapper
 *
 * @author system
 * @since 2026-03-03
 */
@Mapper
public interface WorkOrderMapper extends BaseMapper<WorkOrder> {

    /**
     * 分页查询(带关联名称)
     */
    IPage<WorkOrder> selectPageWithJoin(
            Page<WorkOrder> page,
            @Param("orderType") String orderType,
            @Param("status") String status,
            @Param("priority") String priority,
            @Param("keyword") String keyword,
            @Param("startTime") String startTime,
            @Param("endTime") String endTime,
            @Param("assignedTo") Long assignedTo,
            @Param("creatorId") Long creatorId,
            @Param("dataScopeSql") String dataScopeSql
    );

    /**
     * 查询详情(带关联名称)
     */
    WorkOrder selectDetailById(@Param("id") Long id);

    /**
     * 统计各状态数量
     */
    List<Map<String, Object>> selectStatusCounts();

    /**
     * 统计超时工单数
     */
    int selectOverdueCount();

    /**
     * 统计今日新建数
     */
    int selectTodayCreatedCount();

    /**
     * 统计今日完成数
     */
    int selectTodayCompletedCount();

    /**
     * 统计紧急工单数
     */
    int selectUrgentCount();

    /**
     * 查询指定处理人当前处理中工单数
     */
    int selectProcessingCountByUser(@Param("userId") Long userId);

    /**
     * 查询当天最大编号序号
     */
    Integer selectMaxSeqToday(@Param("prefix") String prefix);

    /**
     * 按创建者和来源分页查询
     */
    IPage<WorkOrder> selectPageByCreatorAndSource(
            Page<WorkOrder> page,
            @Param("creatorId") Long creatorId,
            @Param("sources") String sources,
            @Param("dataScopeSql") String dataScopeSql
    );
}
