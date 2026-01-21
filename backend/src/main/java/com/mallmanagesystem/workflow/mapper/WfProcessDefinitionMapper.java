package com.mallmanagesystem.workflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.workflow.entity.WfProcessDefinition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 流程定义扩展Mapper接口
 *
 * @author system
 * @version 1.0.0
 */
@Mapper
public interface WfProcessDefinitionMapper extends BaseMapper<WfProcessDefinition> {

    /**
     * 根据流程标识获取最新版本的流程定义
     *
     * @param processKey 流程标识
     * @return 流程定义
     */
    WfProcessDefinition selectLatestByProcessKey(@Param("processKey") String processKey);

    /**
     * 根据业务类型获取流程定义列表
     *
     * @param businessType 业务类型
     * @return 流程定义列表
     */
    List<WfProcessDefinition> selectByBusinessType(@Param("businessType") String businessType);

    /**
     * 检查流程标识是否存在
     *
     * @param processKey 流程标识
     * @param excludeId  排除的ID
     * @return 存在数量
     */
    int checkProcessKeyExists(@Param("processKey") String processKey, @Param("excludeId") Long excludeId);
}
