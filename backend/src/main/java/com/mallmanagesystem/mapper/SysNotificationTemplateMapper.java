package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysNotificationTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 通知模板Mapper
 */
@Mapper
public interface SysNotificationTemplateMapper extends BaseMapper<SysNotificationTemplate> {

    /**
     * 查询所有启用的模板
     */
    @Select("SELECT * FROM sys_notification_template WHERE status = 1 AND deleted = 0 ORDER BY sort_order, id")
    List<SysNotificationTemplate> selectAllEnabled();

    /**
     * 根据模板Key查询
     */
    @Select("SELECT * FROM sys_notification_template WHERE template_key = #{templateKey} AND deleted = 0")
    SysNotificationTemplate selectByTemplateKey(@Param("templateKey") String templateKey);

    /**
     * 按业务类型查询启用的模板
     */
    @Select("SELECT * FROM sys_notification_template WHERE biz_type = #{bizType} AND status = 1 AND deleted = 0 ORDER BY sort_order, id")
    List<SysNotificationTemplate> selectByBizType(@Param("bizType") String bizType);
}
