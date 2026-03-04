package com.mallmanagesystem.workflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.workflow.entity.WfBusinessType;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作流业务类型字典Mapper接口
 *
 * @author system
 * @version 1.0.0
 */
@Mapper
public interface WfBusinessTypeMapper extends BaseMapper<WfBusinessType> {

    /**
     * 查询所有启用的业务类型（按 sort_order 排序）
     */
    List<WfBusinessType> selectAllActive();

    /**
     * 根据 typeCode 查找父级编码
     */
    String selectParentCode(@Param("typeCode") String typeCode);
}
