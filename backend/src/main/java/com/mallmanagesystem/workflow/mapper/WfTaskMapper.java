package com.mallmanagesystem.workflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.workflow.entity.WfTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 任务Mapper接口（轻量级引擎）
 *
 * @author system
 * @version 1.0.0
 */
@Mapper
public interface WfTaskMapper extends BaseMapper<WfTask> {

    /**
     * 分页查询用户的待办任务
     *
     * @param page       分页参数
     * @param assigneeId 处理人ID
     * @param keyword    关键词
     * @return 任务分页列表
     */
    IPage<WfTask> selectTodoPage(Page<WfTask> page,
                                  @Param("assigneeId") Long assigneeId,
                                  @Param("keyword") String keyword);

    /**
     * 分页查询用户的已办任务
     *
     * @param page       分页参数
     * @param assigneeId 处理人ID
     * @param keyword    关键词
     * @return 任务分页列表
     */
    IPage<WfTask> selectDonePage(Page<WfTask> page,
                                  @Param("assigneeId") Long assigneeId,
                                  @Param("keyword") String keyword);

    /**
     * 根据流程实例ID获取任务列表
     *
     * @param processInstanceId 流程实例ID
     * @return 任务列表
     */
    List<WfTask> selectByProcessInstanceId(@Param("processInstanceId") Long processInstanceId);

    /**
     * 统计用户的待办任务数量
     *
     * @param assigneeId 处理人ID
     * @return 待办数量
     */
    int countTodoByAssignee(@Param("assigneeId") Long assigneeId);

    /**
     * 统计各业务类型的待办任务数量
     *
     * @param assigneeId 处理人ID
     * @return 统计结果
     */
    List<Map<String, Object>> countTodoByBusinessType(@Param("assigneeId") Long assigneeId);

    /**
     * 更新流程实例下所有待处理任务为已取消
     *
     * @param processInstanceId 流程实例ID
     * @return 更新数量
     */
    int cancelByProcessInstanceId(@Param("processInstanceId") Long processInstanceId);

    /**
     * 查询指定用户在指定业务上的待办任务ID
     */
    Long selectTodoTaskIdByBusiness(@Param("assigneeId") Long assigneeId,
                                     @Param("businessType") String businessType,
                                     @Param("businessId") Long businessId);

    /**
     * 根据流程实例ID和节点ID获取任务列表
     *
     * @param processInstanceId 流程实例ID
     * @param nodeId            节点ID
     * @return 任务列表
     */
    List<WfTask> selectByProcessInstanceAndNodeId(@Param("processInstanceId") Long processInstanceId,
                                                   @Param("nodeId") String nodeId);

    /**
     * 查询流程实例中最后一个完成任务的审批人ID
     *
     * @param processInstanceId 流程实例ID
     * @return 最后一个完成任务的审批人ID
     */
    Long selectLastCompletedAssigneeId(@Param("processInstanceId") Long processInstanceId);
}
