package com.ljw.util;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 基于 Boot 4 自动装配的 {@code JsonMapper} 的序列化工具。
 *
 * <p>Jackson 3 的异常是<b>非受检</b>（{@code tools.jackson.core.JacksonException}
 * 继承 RuntimeException），所以这里不需要 try-catch 包装，只在缓存等
 * "失败可降级"的场景由调用方捕获。</p>
 *
 * <p>【强制】不要注入 {@code com.fasterxml.jackson.databind.ObjectMapper}——
 * Boot 4 用的是 {@code tools.jackson}，那个 Bean 根本不存在。</p>
 */
@Component
@RequiredArgsConstructor
public class JsonUtils {

    private final JsonMapper jsonMapper;

    /** 对象 → JSON 字符串 */
    public String toJson(Object value) {
        return jsonMapper.writeValueAsString(value);
    }

    /** JSON 字符串 → 对象 */
    public <T> T fromJson(String json, Class<T> type) {
        return jsonMapper.readValue(json, type);
    }

    /** 解析成树，用于结构不固定的入参（如导入的 JSON 数组） */
    public JsonNode readTree(String json) {
        return jsonMapper.readTree(json);
    }
}
