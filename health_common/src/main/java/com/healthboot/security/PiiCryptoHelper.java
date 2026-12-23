package com.healthboot.security;

import com.healthboot.ai.AiEnvConfig;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

/**
 * 医疗敏感个人数据（PII/PHI）加密、盲索引与展示脱敏核心工具：
 * 1. AES-256-GCM 认证加密（12 字节随机 IV + 128-bit Auth Tag，输出 ENC:v1:<Base64>），同明文每次落库密文不同，防频率分析；
 * 2. 域分离 HMAC-SHA256 盲索引（64 位十六进制），支持密文库 O(log N) B-Tree 索引精确查询；
 * 3. 无缝兼容历史明文数据（非 ENC:v1: 前缀直接透传），密钥仅从环境变量 DATA_ENCRYPT_KEY 注入，严禁硬编码；
 * 4. 统一手机号/身份证/邮箱展示脱敏方法。
 */
public final class PiiCryptoHelper {

    public static final String CIPHER_PREFIX = "ENC:v1:";
    public static final String ENV_DATA_ENCRYPT_KEY = "DATA_ENCRYPT_KEY";
    public static final String PROP_DATA_ENCRYPT_KEY = "data.encrypt.key";

    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private PiiCryptoHelper() {
    }

    public static String resolveConfiguredKey() {
        String key = AiEnvConfig.get(ENV_DATA_ENCRYPT_KEY, PROP_DATA_ENCRYPT_KEY, "");
        return (key == null || key.trim().isEmpty()) ? null : key.trim();
    }

    public static boolean isEncryptionConfigured() {
        return resolveConfiguredKey() != null;
    }

    public static boolean isEncrypted(String value) {
        return value != null && value.startsWith(CIPHER_PREFIX);
    }

    /**
     * 当环境配置了 DATA_ENCRYPT_KEY 时执行 AES-256-GCM 加密；未配置时透传原值（便于本地无密钥平滑开发）。
     */
    public static String encryptIfConfigured(String plaintext) {
        if (plaintext == null || plaintext.isEmpty() || isEncrypted(plaintext)) {
            return plaintext;
        }
        String masterKey = resolveConfiguredKey();
        if (masterKey == null) {
            return plaintext;
        }
        return encrypt(plaintext, masterKey);
    }

    /**
     * 使用 AES-256-GCM 显式加密明文。
     */
    public static String encrypt(String plaintext, String masterKey) {
        if (plaintext == null || plaintext.isEmpty()) {
            return plaintext;
        }
        if (isEncrypted(plaintext)) {
            return plaintext;
        }
        if (masterKey == null || masterKey.trim().isEmpty()) {
            throw new IllegalArgumentException("DATA_ENCRYPT_KEY must not be empty");
        }
        try {
            byte[] keyBytes = deriveAes256Key(masterKey.trim());
            byte[] iv = new byte[GCM_IV_LENGTH];
            SECURE_RANDOM.nextBytes(iv);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(keyBytes, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            byte[] combined = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(encrypted, 0, combined, iv.length, encrypted.length);
            return CIPHER_PREFIX + Base64.getEncoder().encodeToString(combined);
        } catch (Exception ex) {
            throw new IllegalStateException("AES-256-GCM encrypt failed: " + ex.getMessage(), ex);
        }
    }

    /**
     * 自动识别密文并解密；若为历史明文或未配置密钥则安全透传，保证存量数据平滑读取。
     */
    public static String decryptIfEncrypted(String storedValue) {
        if (!isEncrypted(storedValue)) {
            return storedValue;
        }
        String masterKey = resolveConfiguredKey();
        if (masterKey == null) {
            return storedValue;
        }
        return decrypt(storedValue, masterKey);
    }

    public static String decrypt(String ciphertext, String masterKey) {
        if (!isEncrypted(ciphertext)) {
            return ciphertext;
        }
        if (masterKey == null || masterKey.trim().isEmpty()) {
            throw new IllegalArgumentException("DATA_ENCRYPT_KEY must not be empty");
        }
        try {
            byte[] combined = Base64.getDecoder().decode(ciphertext.substring(CIPHER_PREFIX.length()));
            if (combined.length <= GCM_IV_LENGTH + 16) {
                throw new IllegalArgumentException("Invalid AES-GCM ciphertext length");
            }
            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] ct = new byte[combined.length - GCM_IV_LENGTH];
            System.arraycopy(combined, 0, iv, 0, GCM_IV_LENGTH);
            System.arraycopy(combined, GCM_IV_LENGTH, ct, 0, ct.length);

            byte[] keyBytes = deriveAes256Key(masterKey.trim());
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(keyBytes, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] plainBytes = cipher.doFinal(ct);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new IllegalStateException("AES-256-GCM decrypt failed: " + ex.getMessage(), ex);
        }
    }

    /**
     * 计算域分离 HMAC-SHA256 盲索引（64 位小写十六进制），用于加密列的索引精确匹配。
     */
    public static String blindIndexIfConfigured(String rawValue) {
        String key = resolveConfiguredKey();
        if (key == null || rawValue == null || rawValue.trim().isEmpty()) {
            return null;
        }
        String plain = isEncrypted(rawValue) ? decrypt(rawValue, key) : rawValue;
        return blindIndex(plain, key);
    }

    public static String blindIndex(String plaintext, String masterKey) {
        if (plaintext == null || plaintext.trim().isEmpty() || masterKey == null || masterKey.trim().isEmpty()) {
            return null;
        }
        try {
            String normalized = plaintext.trim().toUpperCase(Locale.ROOT);
            byte[] hmacKey = MessageDigest.getInstance("SHA-256")
                    .digest(("HEALTH_BOOT_BLIND_INDEX_V1:" + masterKey.trim()).getBytes(StandardCharsets.UTF_8));
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hmacKey, "HmacSHA256"));
            byte[] digest = mac.doFinal(normalized.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(String.format("%02x", b & 0xff));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Blind index HMAC-SHA256 failed: " + ex.getMessage(), ex);
        }
    }

    public static String maskPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            return phone;
        }
        String t = phone.trim();
        if (t.length() >= 7) {
            return t.substring(0, 3) + "****" + t.substring(t.length() - 4);
        }
        return "***";
    }

    public static String maskIdCard(String idCard) {
        if (idCard == null || idCard.trim().isEmpty()) {
            return idCard;
        }
        String t = idCard.trim();
        if (t.length() >= 10) {
            int stars = Math.max(4, t.length() - 8);
            StringBuilder sb = new StringBuilder(t.substring(0, 4));
            for (int i = 0; i < stars; i++) {
                sb.append('*');
            }
            sb.append(t.substring(t.length() - 4));
            return sb.toString();
        }
        return "****";
    }

    public static String maskEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return email;
        }
        String t = email.trim();
        int at = t.indexOf('@');
        if (at <= 1) {
            return "***" + (at >= 0 ? t.substring(at) : "");
        }
        int keep = Math.min(2, at);
        return t.substring(0, keep) + "***" + t.substring(at);
    }

    private static byte[] deriveAes256Key(String masterKey) throws Exception {
        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        return sha256.digest(("HEALTH_BOOT_AES256_GCM_V1:" + masterKey).getBytes(StandardCharsets.UTF_8));
    }
}
