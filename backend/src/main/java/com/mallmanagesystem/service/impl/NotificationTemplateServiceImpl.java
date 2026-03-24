package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.dto.NotificationTemplateDTO;
import com.mallmanagesystem.entity.SysNotificationTemplate;
import com.mallmanagesystem.mapper.SysNotificationTemplateMapper;
import com.mallmanagesystem.service.INotificationTemplateService;
import com.mallmanagesystem.vo.NotificationTemplateVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 通知模板服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationTemplateServiceImpl extends ServiceImpl<SysNotificationTemplateMapper, SysNotificationTemplate>
        implements INotificationTemplateService {

    private final SysNotificationTemplateMapper templateMapper;

    @Override
    public PageResult<NotificationTemplateVO> getPage(String templateKey, String templateName, String type,
                                                       String bizType, Integer status, Integer page, Integer size) {
        LambdaQueryWrapper<SysNotificationTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysNotificationTemplate::getDeleted, 0);
        wrapper.like(StringUtils.hasText(templateKey), SysNotificationTemplate::getTemplateKey, templateKey);
        wrapper.like(StringUtils.hasText(templateName), SysNotificationTemplate::getTemplateName, templateName);
        wrapper.eq(StringUtils.hasText(type), SysNotificationTemplate::getType, type);
        wrapper.eq(StringUtils.hasText(bizType), SysNotificationTemplate::getBizType, bizType);
        wrapper.eq(status != null, SysNotificationTemplate::getStatus, status);
        wrapper.orderByAsc(SysNotificationTemplate::getSortOrder);
        wrapper.orderByDesc(SysNotificationTemplate::getId);

        Page<SysNotificationTemplate> pageResult = templateMapper.selectPage(
                new Page<>(page, size), wrapper);

        List<NotificationTemplateVO> voList = pageResult.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        return PageResult.of(voList, pageResult.getTotal(), size, page);
    }

    @Override
    public List<SysNotificationTemplate> getAllEnabled() {
        return templateMapper.selectAllEnabled();
    }

    @Override
    public NotificationTemplateVO getDetail(Long id) {
        SysNotificationTemplate template = templateMapper.selectById(id);
        if (template == null || template.getDeleted() == 1) {
            return null;
        }
        return convertToVO(template);
    }

    @Override
    public Long create(NotificationTemplateDTO dto) {
        // 检查templateKey是否重复
        SysNotificationTemplate existing = templateMapper.selectByTemplateKey(dto.getTemplateKey());
        if (existing != null) {
            throw new RuntimeException("模板标识已存在: " + dto.getTemplateKey());
        }

        SysNotificationTemplate template = new SysNotificationTemplate();
        BeanUtils.copyProperties(dto, template);
        template.setIsSystem(false);
        template.setDeleted(0);
        if (template.getChannels() == null || template.getChannels().isEmpty()) {
            template.setChannels("IN_APP");
        }
        if (template.getSortOrder() == null) {
            template.setSortOrder(0);
        }

        templateMapper.insert(template);
        return template.getId();
    }

    @Override
    public boolean update(Long id, NotificationTemplateDTO dto) {
        SysNotificationTemplate template = templateMapper.selectById(id);
        if (template == null || template.getDeleted() == 1) {
            return false;
        }

        // 如果修改了templateKey，检查是否重复
        if (!template.getTemplateKey().equals(dto.getTemplateKey())) {
            SysNotificationTemplate existing = templateMapper.selectByTemplateKey(dto.getTemplateKey());
            if (existing != null && !existing.getId().equals(id)) {
                throw new RuntimeException("模板标识已存在: " + dto.getTemplateKey());
            }
        }

        // 系统内置模板只允许修改部分字段
        if (Boolean.TRUE.equals(template.getIsSystem())) {
            template.setTemplateName(dto.getTemplateName());
            template.setTitlePattern(dto.getTitlePattern());
            template.setContentPattern(dto.getContentPattern());
            template.setLinkPattern(dto.getLinkPattern());
            template.setRecipientRoles(dto.getRecipientRoles());
            template.setNotifyCreator(dto.getNotifyCreator());
            template.setPriority(dto.getPriority());
            template.setChannels(dto.getChannels());
            template.setDescription(dto.getDescription());
            template.setStatus(dto.getStatus());
        } else {
            BeanUtils.copyProperties(dto, template);
        }

        return templateMapper.updateById(template) > 0;
    }

    @Override
    public boolean delete(Long id) {
        SysNotificationTemplate template = templateMapper.selectById(id);
        if (template == null || template.getDeleted() == 1) {
            return false;
        }

        // 系统内置模板不允许删除
        if (Boolean.TRUE.equals(template.getIsSystem())) {
            throw new RuntimeException("系统内置模板不允许删除");
        }

        template.setDeleted(1);
        return templateMapper.updateById(template) > 0;
    }

    @Override
    public boolean toggleStatus(Long id) {
        SysNotificationTemplate template = templateMapper.selectById(id);
        if (template == null || template.getDeleted() == 1) {
            return false;
        }

        template.setStatus(template.getStatus() == 1 ? 0 : 1);
        return templateMapper.updateById(template) > 0;
    }

    @Override
    public List<NotificationTemplateVO> getByBizType(String bizType) {
        List<SysNotificationTemplate> templates;
        if (StringUtils.hasText(bizType)) {
            templates = templateMapper.selectByBizType(bizType);
        } else {
            templates = getAllEnabled();
        }
        return templates.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    private NotificationTemplateVO convertToVO(SysNotificationTemplate entity) {
        NotificationTemplateVO vo = new NotificationTemplateVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}
