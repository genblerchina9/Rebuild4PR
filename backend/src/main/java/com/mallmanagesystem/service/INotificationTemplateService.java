package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.dto.NotificationTemplateDTO;
import com.mallmanagesystem.entity.SysNotificationTemplate;
import com.mallmanagesystem.vo.NotificationTemplateVO;

import java.util.List;

/**
 * 通知模板服务接口
 */
public interface INotificationTemplateService extends IService<SysNotificationTemplate> {

    /**
     * 分页查询模板列表
     */
    PageResult<NotificationTemplateVO> getPage(String templateKey, String templateName, String type,
                                                String bizType, Integer status, Integer page, Integer size);

    /**
     * 获取所有启用的模板
     */
    List<SysNotificationTemplate> getAllEnabled();

    /**
     * 获取模板详情
     */
    NotificationTemplateVO getDetail(Long id);

    /**
     * 创建模板
     */
    Long create(NotificationTemplateDTO dto);

    /**
     * 更新模板
     */
    boolean update(Long id, NotificationTemplateDTO dto);

    /**
     * 删除模板
     */
    boolean delete(Long id);

    /**
     * 切换状态
     */
    boolean toggleStatus(Long id);

    /**
     * 根据业务类型获取模板列表
     */
    List<NotificationTemplateVO> getByBizType(String bizType);
}
