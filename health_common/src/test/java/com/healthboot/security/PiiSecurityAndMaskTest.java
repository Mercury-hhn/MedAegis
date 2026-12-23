package com.healthboot.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthboot.dto.MemberSafeViewDto;
import com.healthboot.pojo.Member;
import org.apache.ibatis.type.JdbcType;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Phase V3-5 医疗敏感数据安全（PII/PHI）单元测试：
 * 1. AES-256-GCM 随机 IV 认证加密、防篡改校验、历史明文无缝兼容；
 * 2. 域分离 HMAC-SHA256 盲索引确定性（支持密文库精确查寻）；
 * 3. MyBatis AesGcmPiiTypeHandler 透明读写往返；
 * 4. Jackson @SensitiveMask 响应脱敏 + Member.password 只写不出序列化防护。
 */
public class PiiSecurityAndMaskTest {

    @After
    public void tearDown() {
        System.clearProperty(PiiCryptoHelper.PROP_DATA_ENCRYPT_KEY);
    }

    @Test
    public void testAesGcmNonDeterministicEncryptDecryptAndTamperDetection() {
        String key = "unit-test-strong-secret-key-2026-health-boot";
        String phone = "13812345678";

        String c1 = PiiCryptoHelper.encrypt(phone, key);
        String c2 = PiiCryptoHelper.encrypt(phone, key);

        Assert.assertTrue(c1.startsWith(PiiCryptoHelper.CIPHER_PREFIX));
        Assert.assertTrue(c2.startsWith(PiiCryptoHelper.CIPHER_PREFIX));
        Assert.assertNotEquals("随机 IV 应保证同明文每次密文不同，防频率分析", c1, c2);
        Assert.assertEquals(phone, PiiCryptoHelper.decrypt(c1, key));
        Assert.assertEquals(phone, PiiCryptoHelper.decrypt(c2, key));

        // 历史明文兼容
        Assert.assertEquals(phone, PiiCryptoHelper.decrypt(phone, key));

        // 篡改密文应触发 GCM AuthTag 校验失败
        String tampered = c1.substring(0, c1.length() - 2) + (c1.endsWith("AA") ? "BB" : "AA");
        try {
            PiiCryptoHelper.decrypt(tampered, key);
            Assert.fail("GCM 认证标签应拒绝被篡改的密文");
        } catch (IllegalStateException expected) {
            Assert.assertTrue(expected.getMessage().contains("decrypt failed"));
        }

        // HMAC-SHA256 盲索引确定性（64 位十六进制）
        String h1 = PiiCryptoHelper.blindIndex("32010219900101123x", key);
        String h2 = PiiCryptoHelper.blindIndex("32010219900101123X", key);
        Assert.assertEquals(64, h1.length());
        Assert.assertEquals("身份证末尾 X 应归一化后产出一致盲索引", h1, h2);
    }

    @Test
    public void testMyBatisAesGcmTypeHandlerRoundtrip() throws Exception {
        System.setProperty(PiiCryptoHelper.PROP_DATA_ENCRYPT_KEY, "unit-test-typehandler-secret-2026");
        AesGcmPiiTypeHandler handler = new AesGcmPiiTypeHandler();

        final AtomicReference<String> storedCipher = new AtomicReference<>();
        PreparedStatement ps = (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (proxy, method, args) -> {
                    if ("setString".equals(method.getName())) {
                        storedCipher.set((String) args[1]);
                    }
                    return null;
                }
        );

        handler.setNonNullParameter(ps, 1, "13987654321", JdbcType.VARCHAR);
        Assert.assertNotNull(storedCipher.get());
        Assert.assertTrue("入库前应由 TypeHandler 透明加密", storedCipher.get().startsWith(PiiCryptoHelper.CIPHER_PREFIX));
        Assert.assertFalse(storedCipher.get().contains("13987654321"));

        ResultSet rs = (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (proxy, method, args) -> {
                    if ("getString".equals(method.getName())) {
                        return storedCipher.get();
                    }
                    return null;
                }
        );
        Assert.assertEquals("出库时应由 TypeHandler 自动解密为明文", "13987654321", handler.getNullableResult(rs, "phoneNumber"));
    }

    @Test
    public void testJacksonSensitiveMaskAndPasswordWriteOnly() throws Exception {
        System.setProperty(PiiCryptoHelper.PROP_DATA_ENCRYPT_KEY, "unit-test-mask-secret-2026");
        Member m = new Member();
        m.setId(82);
        m.setName("张测试");
        m.setPhoneNumber("13812345678");
        m.setIdCard("320102199001011234");
        m.setEmail("demo_member@health.test");
        m.setPassword("secret_hash_should_never_leak");

        Assert.assertNotNull("设置手机号后应自动计算盲索引", m.getPhoneHash());
        Assert.assertNotNull("设置身份证后应自动计算盲索引", m.getIdCardHash());

        ObjectMapper mapper = new ObjectMapper();
        String memberJson = mapper.writeValueAsString(m);
        Assert.assertFalse("Member 序列化绝不能泄漏 password", memberJson.contains("secret_hash_should_never_leak"));
        Assert.assertFalse("Member 序列化绝不能泄漏 phoneHash", memberJson.contains("phoneHash"));

        MemberSafeViewDto safeDto = MemberSafeViewDto.fromMember(m);
        String maskedJson = mapper.writeValueAsString(safeDto);
        Assert.assertTrue("手机号应自动脱敏为 138****5678", maskedJson.contains("138****5678"));
        Assert.assertTrue("身份证号应自动脱敏为 3201**********1234", maskedJson.contains("3201**********1234"));
        Assert.assertTrue("邮箱应自动脱敏为 de***@health.test", maskedJson.contains("de***@health.test"));
        Assert.assertFalse(maskedJson.contains("13812345678"));
        Assert.assertFalse(maskedJson.contains("320102199001011234"));
    }
}
