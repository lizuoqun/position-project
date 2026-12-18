package com.example.position.config;

import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Jackson 时间格式化配置
 * <p>
 * 统一所有接口出参中的 java.time 类型格式，避免默认的 ISO 格式（如 2026-12-18T10:05:46）：
 * <ul>
 *   <li>LocalDateTime -&gt; yyyy-MM-dd HH:mm:ss（创建时间、更新时间、告警时间等到秒字段）</li>
 *   <li>LocalDate      -&gt; yyyy-MM-dd</li>
 *   <li>LocalTime      -&gt; HH:mm:ss</li>
 * </ul>
 * 仅定制序列化（出参），不注册反序列化器，保留 JavaTimeModule 默认行为，
 * 因此请求体中的时间入参仍可按 ISO 解析，GET 查询参数走 @DateTimeFormat 也不受影响。
 */
@Configuration
public class JacksonConfig {

    public static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
    public static final String DATE_PATTERN = "yyyy-MM-dd";
    public static final String TIME_PATTERN = "HH:mm:ss";

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer jacksonTimeFormatCustomizer() {
        return builder -> {
            builder.serializerByType(LocalDateTime.class,
                    new LocalDateTimeSerializer(DateTimeFormatter.ofPattern(DATE_TIME_PATTERN)));
            builder.serializerByType(LocalDate.class,
                    new LocalDateSerializer(DateTimeFormatter.ofPattern(DATE_PATTERN)));
            builder.serializerByType(LocalTime.class,
                    new LocalTimeSerializer(DateTimeFormatter.ofPattern(TIME_PATTERN)));
        };
    }
}
