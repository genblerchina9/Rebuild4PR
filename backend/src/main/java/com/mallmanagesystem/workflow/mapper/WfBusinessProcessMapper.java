package com.mallmanagesystem.workflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.workflow.entity.WfBusinessProcess;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 业务流程关联Mapper接口
 *
 * @author system
 * @version 1.0.0
 */
@Mapper
public interface WfBusinessProcessMapper extends BaseMapper<WfBusinessProcess> {

    /**
     * 根据业务类型获取有效的业务流程关联配置
     *
     * @param businessType 业务类型
     * @return 业务流程关联配置列表
     */
    List<WfBusinessProcess> selectActiveByBusinessType(@Param("businessType") String businessType);

    /**
     * 根据业务类型和触发事件获取业务流程关联配置
     *
     * @param businessType 业务类型
     * @param triggerEvent 触发事件
     * @return 业务流程关联配置
     */
    WfBusinessProcess selectByBusinessTypeAndEvent(@Param("businessType") String businessType,
                                                    @Param("triggerEvent") String triggerEvent);

    /**
     * 根据流程定义ID获取关联配置列表
     *
     * @param processDefinitionId 流程定义ID
     * @return 业务流程关联配置列表
     */
    List<WfBusinessProcess> selectByProcessDefinitionId(@Param("processDefinitionId") Long processDefinitionId);

    /**
     * 检查业务类型和流程定义是否已关联
     *
     * @param businessType        业务类型
     * @param processDefinitionId 流程定义ID
     * @param excludeId           排除的ID
     * @return 存在数量
     */
    int checkBusinessProcessExists(@Param("businessType") String businessType,
                                    @Param("processDefinitionId") Long processDefinitionId,
                                    @Param("excludeId") Long excludeId);
}
