package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.SysCodeRule;
import com.mallmanagesystem.entity.SysCodeSequence;
import com.mallmanagesystem.exception.BusinessException;
import com.mallmanagesystem.mapper.SysCodeRuleMapper;
import com.mallmanagesystem.mapper.SysCodeSequenceMapper;
import com.mallmanagesystem.service.ICodeRuleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 编码生成规则服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CodeRuleServiceImpl extends ServiceImpl<SysCodeRuleMapper, SysCodeRule> implements ICodeRuleService {

    private final SysCodeRuleMapper ruleMapper;
    private final SysCodeSequenceMapper sequenceMapper;

    /**
     * 应用启动时自动注册/修正编码规则
     * 全层级无分隔符格式: {组织}BLD{2位}{F}{2位}{资产前缀}{4位}
     * 示例: BJ001BLD01F01SP0001
     */
    @PostConstruct
    public void initAssetCodeRules() {
        // 修正建筑规则：PURE_SEQ + 无分隔符 + 2位流水号
        fixBuildingFloorRule("BUILDING", "BLD", 2,
                "组织编码+BLD+2位流水号", "BJ001BLD01");
        // 修正楼层规则：PURE_SEQ + 无分隔符 + 2位流水号
        fixBuildingFloorRule("FLOOR", "F", 2,
                "建筑编码+F+2位流水号", "BJ001BLD01F01");

        // 注册6种资产编码规则（无分隔符，4位流水号）
        String[][] rules = {
            {"SHOP",          "铺位编码",    "SP"},
            {"ADVERTISING",   "广告位编码",  "AD"},
            {"SHARED_SPACE",  "共享空间编码", "SS"},
            {"WAREHOUSE",     "仓库编码",    "WH"},
            {"PARKING",       "车位编码",    "PK"},
            {"OFFICE_SPACE",  "写字间编码",  "OF"}
        };

        for (String[] r : rules) {
            String ruleCode = r[0];
            LambdaQueryWrapper<SysCodeRule> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysCodeRule::getRuleCode, ruleCode);
            SysCodeRule existing = ruleMapper.selectOne(wrapper);
            if (existing == null) {
                SysCodeRule rule = new SysCodeRule();
                rule.setRuleCode(ruleCode);
                rule.setRuleName(r[1]);
                rule.setBizType("ASSET");
                rule.setGenMode("AUTO");
                rule.setCodePattern("PURE_SEQ");
                rule.setPrefix(r[2]);
                rule.setSeparator("");
                rule.setSeqLength(4);
                rule.setResetCycle("NEVER");
                rule.setPatternDesc("楼层编码+" + r[2] + "+4位流水号");
                rule.setExample("BJ001BLD01F01" + r[2] + "0001");
                rule.setStatus(1);
                rule.setIsSystem(0);
                ruleMapper.insert(rule);
                log.info("已自动注册资产编码规则: {} ({})", ruleCode, r[1]);
            } else {
                // 确保已有规则的配置正确（无分隔符、4位流水号）
                boolean changed = false;
                if (!"".equals(existing.getSeparator())) {
                    existing.setSeparator("");
                    changed = true;
                }
                if (existing.getSeqLength() == null || existing.getSeqLength() != 4) {
                    existing.setSeqLength(4);
                    changed = true;
                }
                if (changed) {
                    ruleMapper.updateById(existing);
                    log.info("已修正资产编码规则: {} -> separator='', seqLength=4", ruleCode);
                }
            }
        }
    }

    /**
     * 修正建筑/楼层规则：切换到PURE_SEQ、无分隔符
     */
    private void fixBuildingFloorRule(String ruleCode, String prefix, int seqLength,
                                       String patternDesc, String example) {
        LambdaQueryWrapper<SysCodeRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysCodeRule::getRuleCode, ruleCode);
        SysCodeRule rule = ruleMapper.selectOne(wrapper);
        if (rule != null) {
            boolean changed = false;
            if (!"PURE_SEQ".equals(rule.getCodePattern())) {
                rule.setCodePattern("PURE_SEQ");
                changed = true;
            }
            if (!"".equals(rule.getSeparator())) {
                rule.setSeparator("");
                changed = true;
            }
            if (rule.getSeqLength() == null || rule.getSeqLength() != seqLength) {
                rule.setSeqLength(seqLength);
                changed = true;
            }
            if (changed) {
                ruleMapper.updateById(rule);
                log.info("已修正编码规则: {} -> PURE_SEQ, separator='', seqLength={}", ruleCode, seqLength);
            }
        }
    }

    @Override
    public SysCodeRule getRule(String ruleCode) {
        LambdaQueryWrapper<SysCodeRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysCodeRule::getRuleCode, ruleCode)
                .eq(SysCodeRule::getStatus, 1);
        SysCodeRule rule = ruleMapper.selectOne(wrapper);
        if (rule == null) {
            throw new BusinessException("编码规则不存在或已停用: " + ruleCode);
        }
        return rule;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String generateNextCode(String ruleCode) {
        SysCodeRule rule = getRule(ruleCode);
        String pattern = rule.getCodePattern();

        if ("HIERARCHICAL".equals(pattern)) {
            throw new BusinessException("层级编码请使用 generateNextCode(ruleCode, parentCode)");
        }
        if ("MANUAL".equals(rule.getGenMode())) {
            throw new BusinessException("该规则为手动生成模式，");
        }

        if ("PURE_SEQ".equals(pattern)) {
            return generatePureSeqCode(rule, null);
        } else if ("DATE_SEQ".equals(pattern)) {
            return generateDateSeqCode(rule, null);
        }

        throw new BusinessException("不支持的编码模式: " + pattern);
    }

    @Override
    public String generateNextCode(String ruleCode, String parentCode) {
        SysCodeRule rule = getRule(ruleCode);
        String pattern = rule.getCodePattern();

        if ("HIERARCHICAL".equals(pattern)) {
            // 层级编码由前端拼接，后端仅做校验
            if (parentCode == null) {
                parentCode = "";
            }
            int[] levelLengths = parseLevelLengths(rule.getLevelLengths());
            int level = parentCode.isEmpty() ? 1 : calculateLevel(parentCode, levelLengths) + 1;
            int maxLevel = rule.getMaxLevel() != null ? rule.getMaxLevel() : levelLengths.length;
            if (level > maxLevel) {
                throw new BusinessException("超过最大层级限制(" + maxLevel + "级)");
            }
            return null;
        }
        if ("MANUAL".equals(rule.getGenMode())) {
            throw new BusinessException("该规则为手动生成模式，");
        }

        if ("PURE_SEQ".equals(pattern)) {
            return generatePureSeqCode(rule, parentCode);
        } else if ("DATE_SEQ".equals(pattern)) {
            return generateDateSeqCode(rule, parentCode);
        }

        throw new BusinessException("不支持的编码模式: " + pattern);
    }

    @Override
    public boolean validateCode(String ruleCode, String code, String parentCode) {
        if (code == null || code.isEmpty()) {
            return false;
        }
        SysCodeRule rule = getRule(ruleCode);
        String pattern = rule.getCodePattern();

        if ("HIERARCHICAL".equals(pattern)) {
            return validateHierarchicalCode(code, parentCode, rule);
        } else if ("PURE_SEQ".equals(pattern) || "DATE_SEQ".equals(pattern)) {
            return validateSeqCode(code, rule, pattern);
        }
        return true;
    }

    @Override
    public Map<String, Object> getCodeConfig(String ruleCode) {
        SysCodeRule rule = getRule(ruleCode);
        Map<String, Object> config = new HashMap<>();
        config.put("ruleCode", rule.getRuleCode());
        config.put("ruleName", rule.getRuleName());
        config.put("codePattern", rule.getCodePattern());
        config.put("genMode", rule.getGenMode());
        config.put("prefix", rule.getPrefix());
        config.put("separator", rule.getSeparator());

        if ("HIERARCHICAL".equals(rule.getCodePattern())) {
            int[] lengths = parseLevelLengths(rule.getLevelLengths());
            List<Integer> levelLengthList = new ArrayList<>();
            for (int len : lengths) {
                levelLengthList.add(len);
            }
            config.put("levelLengths", levelLengthList);
            config.put("maxLevel", rule.getMaxLevel() != null ? rule.getMaxLevel() : lengths.length);
        } else {
            config.put("dateFormat", rule.getDateFormat());
            config.put("seqLength", rule.getSeqLength());
            config.put("resetCycle", rule.getResetCycle());
        }

        config.put("example", rule.getExample());
        config.put("patternDesc", rule.getPatternDesc());
        return config;
    }

    @Override
    public boolean updateRule(SysCodeRule rule) {
        if (rule == null || rule.getId() == null) {
            throw new BusinessException("参数不能为空");
        }
        SysCodeRule existing = ruleMapper.selectById(rule.getId());
        if (existing == null) {
            throw new BusinessException("规则不存在");
        }
        // 系统内置规则只允许修改部分参数
        if (existing.getIsSystem() != null && existing.getIsSystem() == 1) {
            // 不允许修改 ruleCode、codePattern
            rule.setRuleCode(null);
            rule.setCodePattern(null);
            rule.setBizType(null);
        }
        return ruleMapper.updateById(rule) > 0;
    }

    // ==================== 私有方法 ====================

    /**
     * 生成纯序列编码
     */
    private String generatePureSeqCode(SysCodeRule rule, String parentCode) {
        String prefix = rule.getPrefix();
        String sep = rule.getSeparator() != null ? rule.getSeparator() : "";

        String actualPrefix = prefix;
        if (parentCode != null && !parentCode.isEmpty()) {
            actualPrefix = parentCode + sep + prefix;
        }

        String seqKey = actualPrefix;
        int nextSeq = incrementSequence(rule.getId(), seqKey);
        String seqPart = formatSeq(nextSeq, rule.getSeqLength());

        if (parentCode != null && !parentCode.isEmpty()) {
            // 层级编码：父编码 + 分隔符 + 前缀 + 序号（如 BJ001-BLD01-F10-SP001）
            return parentCode + sep + prefix + seqPart;
        } else {
            // 独立编码：前缀 + 分隔符 + 序号（如 SP-001）
            return prefix + sep + seqPart;
        }
    }

    /**
     * 生成日期序列编码
     */
    private String generateDateSeqCode(SysCodeRule rule, String parentCode) {
        String dateFormat = rule.getDateFormat();
        String datePart = "";
        if (dateFormat != null && !dateFormat.isEmpty()) {
            datePart = LocalDate.now().format(DateTimeFormatter.ofPattern(dateFormat));
        }
        String prefix = rule.getPrefix();
        String sep = rule.getSeparator() != null ? rule.getSeparator() : "";

        // 构建实际前缀：如果传入了parentCode，则组合成更长的前缀
        String actualPrefix = prefix;
        if (parentCode != null && !parentCode.isEmpty()) {
            actualPrefix = parentCode + sep + prefix;
        }

        // 序列键 = 实际前缀 + 日期（用于年度重置）
        String seqKey = actualPrefix + datePart;
        int nextSeq = incrementSequence(rule.getId(), seqKey);
        String seqPart = formatSeq(nextSeq, rule.getSeqLength());

        // 返回格式：{parentCode}{sep}{prefix}{datePart}{seq}
        if (parentCode != null && !parentCode.isEmpty()) {
            return parentCode + sep + prefix + datePart + seqPart;
        } else {
            return prefix + sep + datePart + seqPart;
        }
    }

    /**
     * 原子自增序列值
     */
    private int incrementSequence(Long ruleId, String sequenceKey) {
        // 先尝试更新已有记录
        int affected = sequenceMapper.incrementAndGet(ruleId, sequenceKey);
        if (affected == 0) {
            // 不存在则插入新记录（初始值为1）
            SysCodeSequence seq = new SysCodeSequence();
            seq.setRuleId(ruleId);
            seq.setSequenceKey(sequenceKey);
            seq.setCurrentVal(1);
            try {
                sequenceMapper.insert(seq);
            } catch (Exception e) {
                // 并发插入冲突，再次自增
                affected = sequenceMapper.incrementAndGet(ruleId, sequenceKey);
                if (affected > 0) {
                    return getCurrentVal(ruleId, sequenceKey);
                }
                throw new BusinessException("生成编码序列号失败");
            }
            return 1;
        }
        return getCurrentVal(ruleId, sequenceKey);
    }

    private int getCurrentVal(Long ruleId, String sequenceKey) {
        LambdaQueryWrapper<SysCodeSequence> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysCodeSequence::getRuleId, ruleId)
               .eq(SysCodeSequence::getSequenceKey, sequenceKey);
        SysCodeSequence seq = sequenceMapper.selectOne(wrapper);
        return seq != null ? seq.getCurrentVal() : 0;
    }

    /**
     * 格式化序列号
     */
    private String formatSeq(int seq, Integer seqLength) {
        int len = seqLength != null ? seqLength : 4;
        return String.format("%0" + len + "d", seq);
    }

    /**
     * 解析各级位数
     */
    private int[] parseLevelLengths(String levelLengths) {
        if (levelLengths == null || levelLengths.isEmpty()) {
            return new int[]{2, 2, 2, 2, 2, 3};
        }
        String[] parts = levelLengths.split(",");
        int[] result = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            result[i] = Integer.parseInt(parts[i].trim());
        }
        return result;
    }

    /**
     * 根据父编码计算当前层级
     */
    private int calculateLevel(String parentCode, int[] levelLengths) {
        int level = 0;
        int pos = 0;
        for (int i = 0; i < levelLengths.length && pos < parentCode.length(); i++) {
            pos += levelLengths[i];
            if (pos <= parentCode.length()) {
                level = i + 1;
            }
        }
        return level;
    }

    /**
     * 校验层级编码
     */
    private boolean validateHierarchicalCode(String code, String parentCode, SysCodeRule rule) {
        if (!code.matches("\\d+")) {
            // 非纯数字编码不做严格校验（兼容旧版）
            return true;
        }
        int[] levelLengths = parseLevelLengths(rule.getLevelLengths());
        int maxLevel = rule.getMaxLevel() != null ? rule.getMaxLevel() : levelLengths.length;

        // 计算期望总长度
        int level;
        if (parentCode == null || parentCode.isEmpty()) {
            level = 1;
        } else {
            level = calculateLevel(parentCode, levelLengths) + 1;
        }

        if (level > maxLevel) {
            return false;
        }

        int expectedLength = 0;
        for (int i = 0; i < level && i < levelLengths.length; i++) {
            expectedLength += levelLengths[i];
        }

        if (code.length() != expectedLength) {
            return false;
        }

        // 校验前缀
        if (parentCode != null && !parentCode.isEmpty() && !code.startsWith(parentCode)) {
            return false;
        }

        return true;
    }

    /**
     * 校验序列编码
     */
    private boolean validateSeqCode(String code, SysCodeRule rule, String pattern) {
        String prefix = rule.getPrefix() != null ? rule.getPrefix() : "";
        if (!code.startsWith(prefix)) {
            return false;
        }
        return true;
    }
}
