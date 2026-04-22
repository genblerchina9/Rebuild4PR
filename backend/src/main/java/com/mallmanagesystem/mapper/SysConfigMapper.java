package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统配置Mapper接口
 */
@Mapper
public interface SysConfigMapper extends BaseMapper<SysConfig> {

    /**
     * 按分组查询启用的配置
     */
    List<SysConfig> selectByGroup(@Param("group") String group);

    /**
     * 获取所有启用的分组名
     */
    List<String> selectGroups();

    /**
     * 按配置键更新值
     */
    int updateValueByKey(@Param("configKey") String configKey,
                         @Param("configValue") String configValue,
                         @Param("updateBy") String updateBy);
}
