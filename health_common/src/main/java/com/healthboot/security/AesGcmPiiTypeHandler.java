package com.healthboot.security;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedJdbcTypes;
import org.apache.ibatis.type.MappedTypes;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * MyBatis 字段级透明加解密 TypeHandler（AES-256-GCM）：
 * - 写入参数时自动加密敏感字段（若未配置 DATA_ENCRYPT_KEY 则安全透传）；
 * - 读取结果集时自动解密 ENC:v1: 密文，并向后兼容存量明文数据。
 */
@MappedTypes(String.class)
@MappedJdbcTypes(JdbcType.VARCHAR)
public class AesGcmPiiTypeHandler extends BaseTypeHandler<String> {

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, String parameter, JdbcType jdbcType) throws SQLException {
        ps.setString(i, PiiCryptoHelper.encryptIfConfigured(parameter));
    }

    @Override
    public String getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return PiiCryptoHelper.decryptIfEncrypted(rs.getString(columnName));
    }

    @Override
    public String getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return PiiCryptoHelper.decryptIfEncrypted(rs.getString(columnIndex));
    }

    @Override
    public String getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return PiiCryptoHelper.decryptIfEncrypted(cs.getString(columnIndex));
    }
}
