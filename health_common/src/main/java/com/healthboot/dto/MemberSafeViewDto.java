package com.healthboot.dto;

import com.healthboot.pojo.Member;
import com.healthboot.security.SensitiveMask;

import java.io.Serializable;

/**
 * 对外展示安全脱敏会员视图 DTO（Dubbo 白名单包 com.healthboot.dto，自动脱敏手机号/身份证/邮箱）。
 */
public class MemberSafeViewDto implements Serializable {
    private static final long serialVersionUID = 1L;

    private Integer id;
    private String fileNumber;
    private String name;
    private String sex;

    @SensitiveMask(SensitiveMask.SensitiveType.PHONE)
    private String phoneNumber;

    @SensitiveMask(SensitiveMask.SensitiveType.ID_CARD)
    private String idCard;

    @SensitiveMask(SensitiveMask.SensitiveType.EMAIL)
    private String email;

    public static MemberSafeViewDto fromMember(Member m) {
        if (m == null) {
            return null;
        }
        MemberSafeViewDto dto = new MemberSafeViewDto();
        dto.setId(m.getId());
        dto.setFileNumber(m.getFileNumber());
        dto.setName(m.getName());
        dto.setSex(m.getSex());
        dto.setPhoneNumber(m.getPhoneNumber());
        dto.setIdCard(m.getIdCard());
        dto.setEmail(m.getEmail());
        return dto;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getFileNumber() {
        return fileNumber;
    }

    public void setFileNumber(String fileNumber) {
        this.fileNumber = fileNumber;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSex() {
        return sex;
    }

    public void setSex(String sex) {
        this.sex = sex;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getIdCard() {
        return idCard;
    }

    public void setIdCard(String idCard) {
        this.idCard = idCard;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
