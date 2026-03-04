package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.PrintTemplate;
import com.mallmanagesystem.mapper.PrintTemplateMapper;
import com.mallmanagesystem.service.IPrintTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrintTemplateServiceImpl extends ServiceImpl<PrintTemplateMapper, PrintTemplate>
        implements IPrintTemplateService {

    private final PrintTemplateMapper printTemplateMapper;

    @Override
    public PageResult<PrintTemplate> getTemplatePage(String templateKey, String templateName,
                                                      Integer status, int page, int size) {
        long offset = (long) (page - 1) * size;
        List<PrintTemplate> records = printTemplateMapper.selectTemplatePage(
                templateKey, templateName, status, offset, size);
        long total = printTemplateMapper.selectTemplateCount(templateKey, templateName, status);
        return PageResult.of(records, total, size, page);
    }

    @Override
    public PrintTemplate getTemplateDetail(Long id) {
        PrintTemplate template = this.getById(id);
        if (template == null || template.getDeleted() != null && template.getDeleted() == 1) {
            throw BusinessException.notFound("模板不存在");
        }
        return template;
    }

    @Override
    public PrintTemplate getDefaultTemplate(String templateKey) {
        return printTemplateMapper.selectDefaultByKey(templateKey);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createTemplate(PrintTemplate template) {
        if (!StringUtils.hasText(template.getTemplateName())) {
            throw BusinessException.badRequest("模板名称不能为空");
        }
        if (!StringUtils.hasText(template.getTemplateKey())) {
            throw BusinessException.badRequest("业务类型不能为空");
        }
        if (!StringUtils.hasText(template.getTemplateJson())) {
            throw BusinessException.badRequest("模板JSON不能为空");
        }
        if (template.getPaperType() == null) {
            template.setPaperType("A4");
        }
        if (template.getOrientation() == null) {
            template.setOrientation("PORTRAIT");
        }
        if (template.getIsDefault() == null) {
            template.setIsDefault(0);
        }
        if (template.getVersion() == null) {
            template.setVersion(1);
        }
        if (template.getStatus() == null) {
            template.setStatus(1);
        }

        // 如果设为默认，取消同类型其他默认
        if (Integer.valueOf(1).equals(template.getIsDefault())) {
            clearDefaultByKey(template.getTemplateKey());
        }
        return this.save(template);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateTemplate(PrintTemplate template) {
        PrintTemplate existing = this.getById(template.getId());
        if (existing == null) {
            throw BusinessException.notFound("模板不存在");
        }
        // 版本号递增
        template.setVersion(existing.getVersion() + 1);

        // 如果设为默认，取消同类型其他默认
        if (Integer.valueOf(1).equals(template.getIsDefault())) {
            String key = template.getTemplateKey() != null ? template.getTemplateKey() : existing.getTemplateKey();
            clearDefaultByKey(key);
        }
        return this.updateById(template);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteTemplate(Long id) {
        PrintTemplate existing = this.getById(id);
        if (existing == null) {
            throw BusinessException.notFound("模板不存在");
        }
        return this.removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean setDefault(Long id) {
        PrintTemplate template = this.getById(id);
        if (template == null) {
            throw BusinessException.notFound("模板不存在");
        }
        // 取消同类型其他默认
        clearDefaultByKey(template.getTemplateKey());
        // 设为默认
        template.setIsDefault(1);
        return this.updateById(template);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PrintTemplate cloneTemplate(Long id) {
        PrintTemplate source = this.getById(id);
        if (source == null) {
            throw BusinessException.notFound("源模板不存在");
        }
        PrintTemplate clone = new PrintTemplate();
        clone.setTemplateKey(source.getTemplateKey());
        clone.setTemplateName(source.getTemplateName() + " (副本)");
        clone.setTemplateJson(source.getTemplateJson());
        clone.setPaperType(source.getPaperType());
        clone.setOrientation(source.getOrientation());
        clone.setIsDefault(0);
        clone.setVersion(1);
        clone.setStatus(1);
        clone.setRemark(source.getRemark());
        this.save(clone);
        return clone;
    }

    /**
     * 清除同业务类型下的所有默认标记
     */
    private void clearDefaultByKey(String templateKey) {
        LambdaUpdateWrapper<PrintTemplate> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(PrintTemplate::getTemplateKey, templateKey)
               .eq(PrintTemplate::getIsDefault, 1)
               .eq(PrintTemplate::getDeleted, 0)
               .set(PrintTemplate::getIsDefault, 0);
        this.update(wrapper);
    }
}
