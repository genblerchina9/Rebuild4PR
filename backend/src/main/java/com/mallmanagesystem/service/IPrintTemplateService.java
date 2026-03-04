package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.PrintTemplate;

public interface IPrintTemplateService extends IService<PrintTemplate> {

    /**
     * 分页查询（不含JSON大字段）
     */
    PageResult<PrintTemplate> getTemplatePage(String templateKey, String templateName,
                                               Integer status, int page, int size);

    /**
     * 获取模板详情（含JSON）
     */
    PrintTemplate getTemplateDetail(Long id);

    /**
     * 获取某业务类型的默认模板
     */
    PrintTemplate getDefaultTemplate(String templateKey);

    /**
     * 创建模板
     */
    boolean createTemplate(PrintTemplate template);

    /**
     * 更新模板
     */
    boolean updateTemplate(PrintTemplate template);

    /**
     * 删除模板
     */
    boolean deleteTemplate(Long id);

    /**
     * 设为默认模板
     */
    boolean setDefault(Long id);

    /**
     * 克隆模板
     */
    PrintTemplate cloneTemplate(Long id);
}
