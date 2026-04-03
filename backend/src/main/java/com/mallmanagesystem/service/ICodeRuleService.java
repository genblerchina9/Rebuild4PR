package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.SysCodeRule;

import java.util.Map;

/**
 * 编码生成规则服务接口
 */
public interface ICodeRuleService extends IService<SysCodeRule> {

    /**
     * 根据规则编码获取规则
     */
    SysCodeRule getRule(String ruleCode);

    /**
     * 生成下一个编码（PURE_SEQ / DATE_SEQ）
     */
    String generateNextCode(String ruleCode);

    /**
     * 生成下一个编码（HIERARCHICAL，带父级编码）
     */
    String generateNextCode(String ruleCode, String parentCode);

    /**
     * 获取编码配置（供业务前端使用，如 DeptForm）
     */
    Map<String, Object> getCodeConfig(String ruleCode);

    /**
     * 校验编码格式
     *
     * @param ruleCode   规则编码
     * @param code       待校验编码
     * @param parentCode 父级编码（HIERARCHICAL 模式使用，可为 null）
     * @return 校验结果
     */
    boolean validateCode(String ruleCode, String code, String parentCode);

    /**
     * 更新规则配置
     */
    boolean updateRule(SysCodeRule rule);
}
