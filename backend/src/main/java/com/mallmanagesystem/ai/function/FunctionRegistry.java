package com.mallmanagesystem.ai.function;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AI Function 注册中心
 * <p>
 * 通过 Spring 自动注入收集所有 {@link AiFunction} 实现，
 * 提供按名称查找、OpenAI Function Calling 格式定义生成等能力。
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Slf4j
@Component
public class FunctionRegistry {

    private final Map<String, AiFunction> functionMap = new HashMap<>();

    private final ObjectMapper objectMapper;

    @Autowired
    private List<AiFunction> functions;

    public FunctionRegistry(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() {
        if (functions != null) {
            for (AiFunction function : functions) {
                functionMap.put(function.getName(), function);
                log.info("注册 AI Function: {} - {}", function.getName(), function.getDescription());
            }
        }
        log.info("AI Function 注册完成，共 {} 个", functionMap.size());
    }

    /**
     * 按名称获取 Function
     */
    public AiFunction getFunction(String name) {
        return functionMap.get(name);
    }

    /**
     * 获取所有已注册的 Function
     */
    public Collection<AiFunction> getAllFunctions() {
        return functionMap.values();
    }

    /**
     * 生成 OpenAI Function Calling 格式的 function 列表（旧版，保留兼容）
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> buildFunctionDefinitions() {
        return functionMap.values().stream().map(f -> {
            Map<String, Object> def = new HashMap<>();
            def.put("name", f.getName());
            def.put("description", f.getDescription());
            try {
                Map<String, Object> paramMap = objectMapper.readValue(f.getParameterSchema(), Map.class);
                def.put("parameters", paramMap);
            } catch (Exception e) {
                log.warn("解析 Function [{}] 参数 Schema 失败: {}", f.getName(), e.getMessage());
                def.put("parameters", new HashMap<>());
            }
            return def;
        }).collect(Collectors.toList());
    }

    /**
     * 生成 OpenAI Tools 格式的 tools 列表（新版）
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> buildToolDefinitions() {
        return functionMap.values().stream().map(f -> {
            Map<String, Object> function = new HashMap<>();
            function.put("name", f.getName());
            function.put("description", f.getDescription());
            try {
                Map<String, Object> paramMap = objectMapper.readValue(f.getParameterSchema(), Map.class);
                function.put("parameters", paramMap);
            } catch (Exception e) {
                log.warn("解析 Function [{}] 参数 Schema 失败: {}", f.getName(), e.getMessage());
                function.put("parameters", new HashMap<>());
            }
            Map<String, Object> tool = new HashMap<>();
            tool.put("type", "function");
            tool.put("function", function);
            return tool;
        }).collect(Collectors.toList());
    }

    /**
     * 判断指定名称的 Function 是否存在
     */
    public boolean hasFunction(String name) {
        return functionMap.containsKey(name);
    }
}
