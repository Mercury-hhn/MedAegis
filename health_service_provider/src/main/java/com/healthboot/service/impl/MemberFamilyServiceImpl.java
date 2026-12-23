package com.healthboot.service.impl;

import org.apache.dubbo.config.annotation.Service;
import com.healthboot.dao.MemberFamilyDao;
import com.healthboot.pojo.MemberFamily;
import com.healthboot.service.MemberFamilyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;

@Service(interfaceClass = MemberFamilyService.class)
@Transactional
public class MemberFamilyServiceImpl implements MemberFamilyService {

    @Autowired
    private MemberFamilyDao memberFamilyDao;

    private static final Pattern ID_CARD_PATTERN = Pattern.compile("^\\d{17}[0-9Xx]$");

    @Override
    public List<MemberFamily> findByMemberId(Integer memberId) {
        if (memberId == null) {
            return java.util.Collections.emptyList();
        }
        return memberFamilyDao.findByMemberId(memberId);
    }

    @Override
    public void saveOrUpdate(MemberFamily memberFamily) {
        if (memberFamily == null || memberFamily.getMemberId() == null) {
            throw new IllegalArgumentException("memberFamily or memberId must not be null");
        }
        if (!StringUtils.hasText(memberFamily.getName())) {
            throw new IllegalArgumentException("family name must not be empty");
        }
        if (!StringUtils.hasText(memberFamily.getIdCard())) {
            throw new IllegalArgumentException("family idCard must not be empty");
        }
        String idCard = memberFamily.getIdCard().trim();
        if (!ID_CARD_PATTERN.matcher(idCard).matches()) {
            throw new IllegalArgumentException("身份证号格式不正确");
        }
        memberFamily.setIdCard(idCard.toUpperCase());
        if (!StringUtils.hasText(memberFamily.getRelationship())) {
            memberFamily.setRelationship("家属");
        }
        if (!StringUtils.hasText(memberFamily.getUpdatedBy())) {
            memberFamily.setUpdatedBy("system");
        }
        memberFamily.setUpdatedTime(new Date());
        if (memberFamily.getId() == null) {
            memberFamilyDao.insert(memberFamily);
        } else {
            MemberFamily existing = memberFamilyDao.findById(memberFamily.getId());
            if (existing == null) {
                throw new IllegalArgumentException("family not found");
            }
            if (!memberFamily.getMemberId().equals(existing.getMemberId())) {
                throw new IllegalArgumentException("no permission to edit this family");
            }
            memberFamilyDao.update(memberFamily);
        }
    }

    @Override
    public void deleteById(Integer id) {
        if (id == null) {
            return;
        }
        memberFamilyDao.deleteById(id);
    }

    @Override
    public void deleteByIdForMember(Integer memberId, Integer id) {
        if (memberId == null || id == null) {
            return;
        }
        int affected = memberFamilyDao.deleteByIdForMember(id, memberId);
        if (affected <= 0) {
            throw new IllegalArgumentException("no permission to delete this family");
        }
    }
}
