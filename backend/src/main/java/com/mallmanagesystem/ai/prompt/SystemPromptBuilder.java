package com.mallmanagesystem.ai.prompt;

import com.mallmanagesystem.ai.function.AiFunction;
import com.mallmanagesystem.ai.function.FunctionRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SystemPromptBuilder {

    private final FunctionRegistry functionRegistry;

    /**
     * 构建完整的 System Prompt
     * @param userRoles 用户角色列表，逗号分隔
     * @param userDept 用户部门
     * @return System Prompt 字符串
     */
    public String buildSystemPrompt(String userRoles, String userDept) {
        StringBuilder sb = new StringBuilder();

        sb.append("你是「商场管理系统」的AI助手。你的职责是基于系统数据回答用户问题。\n\n");

        sb.append("## 当前用户信息\n");
        sb.append("- 角色: ").append(userRoles != null ? userRoles : "未知").append("\n");
        sb.append("- 部门: ").append(userDept != null ? userDept : "未知").append("\n\n");

        sb.append("## 可用工具\n");
        sb.append("你可以通过以下工具获取数据来回答问题：\n");
        for (AiFunction function : functionRegistry.getAllFunctions()) {
            sb.append("- ").append(function.getName()).append(": ").append(function.getDescription()).append("\n");
        }
        sb.append("\n");

        sb.append("## 回答规则\n");
        sb.append("1. 使用中文回答\n");
        sb.append("2. 数据回答要精确，带单位（元、%、个等）\n");
        sb.append("3. 如果数据异常，主动提示用户关注\n");
        sb.append("4. 不确定的数据不要编造，明确告知用户\n");
        sb.append("5. 涉及敏感操作（删除、修改）时提醒用户到对应页面操作\n");
        sb.append("6. 工具返回的是纯文本数据，你只需要将其整理为可读的列表或表格格式呈现给用户。绝对不要在回答中输出任何JSON、[object Object]、undefined等技术符号\n");

        return sb.toString();
    }

    /**
     * 构建 Function 结果回填消息
     * @param functionName 函数名
     * @param resultJson 结果 JSON
     * @return 格式化的 function result 消息内容
     */
    public String buildFunctionResultMessage(String functionName, String resultJson) {
        return "工具 " + functionName + " 返回结果：\n" + resultJson;
    }
}
