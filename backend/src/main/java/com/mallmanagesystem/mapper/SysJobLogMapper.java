package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.SysJobLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 定时任务执行日志 Mapper
 */
@Mapper
public interface SysJobLogMapper extends BaseMapper<SysJobLog> {

    /**
     * 分页查询任务日志
     */
    IPage<SysJobLog> selectLogPage(Page<SysJobLog> page,
                                   @Param("taskName") String taskName,
                                   @Param("status") Integer status,
                                   @Param("beginTime") String beginTime,
                                   @Param("endTime") String endTime);

    /**
     * 查询所有已注册的任务名称（去重）
     */
    List<String> selectDistinctTaskNames();
}
