package com.healthboot.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.healthboot.security.PiiCryptoHelper;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 会员实体类（支持 AES-256-GCM 透明加解密、HMAC-SHA256 盲索引与密码只写不出防护）
 */
public class Member implements Serializable {
    private Integer id;//主键
    private String fileNumber;//档案号
    private String name;//姓名
    private String sex;//性别
    private String idCard;//身份证号
    @JsonIgnore
    private String idCardHash;//身份证号盲索引（HMAC-SHA256）
    private String phoneNumber;//手机号
    @JsonIgnore
    private String phoneHash;//手机号盲索引（HMAC-SHA256）
    @DateTimeFormat(
            pattern = "yyyy-MM-dd"
    )
    @JsonFormat(
            pattern = "yyyy-MM-dd"
    )
    private Date regTime;//注册时间
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;//登录密码
    private String email;//邮箱
    @DateTimeFormat(
            pattern = "yyyy-MM-dd"
    )
    @JsonFormat(
            pattern = "yyyy-MM-dd"
    )
    private Date birthday;//出生日期
    private String remark;//备注
    private String healthmanager;//健康管理师
    private Integer age;
    private String regTimeStr;

    /**
     * 身高（cm）
     */
    private Integer heightCm;

    /**
     * 体重（kg）
     */
    private Float weightKg;

    /**
     * 血型（A/B/AB/O 等）
     */
    private String bloodType;

    public String getRegTimeStr() {
        return regTimeStr;
    }

    public void setRegTimeStr(String regTimeStr) {
        this.regTimeStr = regTimeStr;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public String getHealthmanager() {
        return healthmanager;
    }

    public void setHealthmanager(String healthmanager) {
        this.healthmanager = healthmanager;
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

    public String getIdCard() {
        return idCard;
    }

    public void setIdCard(String idCard) {
        this.idCard = idCard;
        this.idCardHash = PiiCryptoHelper.blindIndexIfConfigured(idCard);
    }

    public String getIdCardHash() {
        if (idCardHash == null && idCard != null && !idCard.trim().isEmpty()) {
            idCardHash = PiiCryptoHelper.blindIndexIfConfigured(idCard);
        }
        return idCardHash;
    }

    public void setIdCardHash(String idCardHash) {
        this.idCardHash = idCardHash;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        this.phoneHash = PiiCryptoHelper.blindIndexIfConfigured(phoneNumber);
    }

    public String getPhoneHash() {
        if (phoneHash == null && phoneNumber != null && !phoneNumber.trim().isEmpty()) {
            phoneHash = PiiCryptoHelper.blindIndexIfConfigured(phoneNumber);
        }
        return phoneHash;
    }

    public void setPhoneHash(String phoneHash) {
        this.phoneHash = phoneHash;
    }

    public Date getRegTime() {
        return regTime;
    }

    public void setRegTime(Date regtime) {
        this.regTime = regtime;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Date getBirthday() {
        return birthday;
    }

    public void setBirthday(Date birthday) {
        this.birthday = birthday;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Integer getHeightCm() {
        return heightCm;
    }

    public void setHeightCm(Integer heightCm) {
        this.heightCm = heightCm;
    }

    public Float getWeightKg() {
        return weightKg;
    }

    public void setWeightKg(Float weightKg) {
        this.weightKg = weightKg;
    }

    public String getBloodType() {
        return bloodType;
    }

    public void setBloodType(String bloodType) {
        this.bloodType = bloodType;
    }

}
