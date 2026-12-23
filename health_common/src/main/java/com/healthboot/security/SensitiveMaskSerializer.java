package com.healthboot.security;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.ContextualSerializer;

import java.io.IOException;
import java.util.Objects;

/**
 * Jackson 字段脱敏序列化器：配合 @SensitiveMask 在序列化对外响应 JSON 时自动遮蔽手机号/身份证号/邮箱。
 */
public class SensitiveMaskSerializer extends JsonSerializer<String> implements ContextualSerializer {

    private SensitiveMask.SensitiveType type;

    public SensitiveMaskSerializer() {
    }

    public SensitiveMaskSerializer(SensitiveMask.SensitiveType type) {
        this.type = type;
    }

    @Override
    public void serialize(String value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        if (value == null) {
            gen.writeNull();
            return;
        }
        String plain = PiiCryptoHelper.decryptIfEncrypted(value);
        if (type == SensitiveMask.SensitiveType.PHONE) {
            gen.writeString(PiiCryptoHelper.maskPhone(plain));
        } else if (type == SensitiveMask.SensitiveType.ID_CARD) {
            gen.writeString(PiiCryptoHelper.maskIdCard(plain));
        } else if (type == SensitiveMask.SensitiveType.EMAIL) {
            gen.writeString(PiiCryptoHelper.maskEmail(plain));
        } else {
            gen.writeString(plain);
        }
    }

    @Override
    public JsonSerializer<?> createContextual(SerializerProvider prov, BeanProperty property) throws JsonMappingException {
        if (property != null && Objects.equals(property.getType().getRawClass(), String.class)) {
            SensitiveMask annotation = property.getAnnotation(SensitiveMask.class);
            if (annotation == null) {
                annotation = property.getContextAnnotation(SensitiveMask.class);
            }
            if (annotation != null) {
                return new SensitiveMaskSerializer(annotation.value());
            }
        }
        if (property == null) {
            return prov.findNullValueSerializer(null);
        }
        return prov.findValueSerializer(property.getType(), property);
    }
}
