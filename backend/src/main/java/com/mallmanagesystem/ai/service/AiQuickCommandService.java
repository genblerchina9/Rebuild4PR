package com.mallmanagesystem.ai.service;

import com.mallmanagesystem.ai.dto.AiQuickCommand;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * AI快捷指令Service
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Service
public class AiQuickCommandService {

    /**
     * 获取预设快捷指令列表
     *
     * @return 快捷指令列表
     */
    public List<AiQuickCommand> getQuickCommands() {
        List<AiQuickCommand> commands = new ArrayList<>();
        commands.add(AiQuickCommand.builder().label("当前出租率").prompt("当前出租率是多少？").icon("BarChart3").build());
        commands.add(AiQuickCommand.builder().label("到期合同").prompt("下个月有哪些合同到期？").icon("FileText").build());
        commands.add(AiQuickCommand.builder().label("收租率").prompt("本月收租率多少？").icon("Coins").build());
        commands.add(AiQuickCommand.builder().label("销售排行").prompt("本月销售额TOP10商户").icon("TrendingUp").build());
        commands.add(AiQuickCommand.builder().label("逾期账单").prompt("有哪些逾期未付的账单？").icon("AlertCircle").build());
        commands.add(AiQuickCommand.builder().label("空铺位").prompt("目前有哪些空铺位？").icon("Store").build());
        return commands;
    }
}
