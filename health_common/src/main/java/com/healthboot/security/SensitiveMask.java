package com.healthboot.security;

import com.fasterxml.jackson.annotation.JacksonAnnotationsInside;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口 JSON 响应自动脱敏注解（基于 Jackson ContextualSerializer）。
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@JacksonAnnotationsInside
@JsonSerialize(using = SensitiveMaskSerializer.class)
public @interface SensitiveMask {

    SensitiveType value();

    enum SensitiveType {
        PHONE,
        ID_CARD,
        EMAIL
    }
}
