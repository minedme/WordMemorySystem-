package com.ljw.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.module.SimpleModule;

/**
 * Jackson 3 序列化定制（Boot 4 默认 JSON 库已是 {@code tools.jackson}）。
 *
 * <p>只做一件事：把 {@link Long} 序列化为字符串。理由——JS 的 Number 是
 * IEEE-754 双精度，超过 2^53 的 ID 在前端会丢失精度，而本系统的
 * AUTO_INCREMENT 主键是 BIGINT。</p>
 *
 * <p>注意：这里的 customizer 接口是
 * {@code org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer}，
 * 不是 Boot 3 的 {@code Jackson2ObjectMapperBuilderCustomizer}；
 * 同时<b>禁止</b>注入 {@code com.fasterxml.jackson.databind.ObjectMapper}，
 * 该 Bean 在 Boot 4 中不存在。</p>
 */
@Configuration
public class JacksonConfig {

    @Bean
    public JsonMapperBuilderCustomizer longAsStringCustomizer() {
        return builder -> {
            SimpleModule module = new SimpleModule("long-as-string");
            module.addSerializer(Long.class, new LongAsStringSerializer());
            builder.addModule(module);
        };
    }

    /** Long → 字符串，避免前端精度丢失 */
    static class LongAsStringSerializer extends ValueSerializer<Long> {

        private static final long serialVersionUID = 1L;

        @Override
        public void serialize(Long value, JsonGenerator gen, SerializationContext context)
                throws JacksonException {
            if (value == null) {
                gen.writeNull();
            } else {
                gen.writeString(String.valueOf(value));
            }
        }
    }
}
