package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.PrintTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PrintTemplateMapper extends BaseMapper<PrintTemplate> {

    /**
     * 分页查询（不返回 template_json 大字段）
     */
    List<PrintTemplate> selectTemplatePage(
            @Param("templateKey") String templateKey,
            @Param("templateName") String templateName,
            @Param("status") Integer status,
            @Param("offset") long offset,
            @Param("size") int size
    );

    /**
     * 分页查询总数
     */
    long selectTemplateCount(
            @Param("templateKey") String templateKey,
            @Param("templateName") String templateName,
            @Param("status") Integer status
    );

    /**
     * 获取某业务类型的默认模板
     */
    PrintTemplate selectDefaultByKey(@Param("templateKey") String templateKey);
}
