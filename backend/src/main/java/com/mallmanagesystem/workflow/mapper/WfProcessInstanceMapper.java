package com.mallmanagesystem.workflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.workflow.entity.WfProcessInstance;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 流程实例扩展Mapper接口
 *
 * @author system
 * @version 1.0.0
 */
@Mapper
public interface WfProcessInstanceMapper extends BaseMapper<WfProcessInstance> {

    /**
     * 根据业务类型和业务ID获取流程实例
     *
     * @param businessType 业务类型
     * @param businessId   业务ID
     * @return 流程实例
     */
    WfProcessInstance selectByBusiness(@Param("businessType") String businessType,
                                        @Param("businessId") Long businessId);

    /**
     * 分页查询发起人的流程实例
     *
     * @param page        分页参数
     * @param initiatorId 发起人ID
     * @param status      流程状态
     * @param keyword     关键词
     * @return 流程实例分页列表
     */
    IPage<WfProcessInstance> selectPageByInitiator(Page<WfProcessInstance> page,
                                                    @Param("initiatorId") Long initiatorId,
                                                    @Param("status") String status,
                                                    @Param("keyword") String keyword);

    /**
     * 统计各状态的流程实例数量
     *
     * @param initiatorId 发起人ID
     * @return 统计结果
     */
    List<java.util.Map<String, Object>> countByStatus(@Param("initiatorId") Long initiatorId);

    /**
     * 统计指定流程定义下运行中的实例数量
     *
     * @param processDefinitionId 流程定义ID
     * @return 运行中实例数量
     */
    int countRunningByProcessDefinitionId(@Param("processDefinitionId") Long processDefinitionId);
}
