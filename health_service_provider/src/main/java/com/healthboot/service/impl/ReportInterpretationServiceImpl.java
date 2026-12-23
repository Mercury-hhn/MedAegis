package com.healthboot.service.impl;

import com.healthboot.dao.MemberDao;
import com.healthboot.dao.ReportDao;
import com.healthboot.dao.ReportInterpretationDao;
import com.healthboot.dao.ReportInterpretationReplyDao;
import com.healthboot.pojo.HealthReport;
import com.healthboot.pojo.Member;
import com.healthboot.pojo.ReportInterpretation;
import com.healthboot.pojo.ReportInterpretationReply;
import com.healthboot.service.ReportInterpretationService;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service(interfaceClass = ReportInterpretationService.class)
@Transactional
public class ReportInterpretationServiceImpl implements ReportInterpretationService {

    @Autowired
    private ReportDao reportDao;

    @Autowired
    private MemberDao memberDao;

    @Autowired
    private ReportInterpretationDao reportInterpretationDao;

    @Autowired
    private ReportInterpretationReplyDao reportInterpretationReplyDao;

    @Override
    public Map<String, Object> detailForManager(Integer reportId) {
        if (reportId == null) {
            throw new IllegalArgumentException("reportId不能为空");
        }
        ReportInterpretation interpretation = reportInterpretationDao.findByReportId(reportId);
        List<ReportInterpretationReply> replies = interpretation == null
                ? Collections.emptyList()
                : reportInterpretationReplyDao.findByInterpretationId(interpretation.getId());
        Map<String, Object> result = new HashMap<>();
        result.put("interpretation", interpretation);
        result.put("replies", replies == null ? Collections.emptyList() : replies);
        return result;
    }

    @Override
    public Map<String, Object> detailForMember(Integer reportId, Integer memberId) {
        if (reportId == null || memberId == null) {
            throw new IllegalArgumentException("参数不能为空");
        }
        HealthReport report = reportDao.findHealthReportByIdForMember(reportId, memberId);
        if (report == null) {
            throw new IllegalArgumentException("报告不存在或无权访问");
        }
        ReportInterpretation interpretation = reportInterpretationDao.findByReportIdForMember(reportId, memberId);
        List<ReportInterpretationReply> replies = interpretation == null
                ? Collections.emptyList()
                : reportInterpretationReplyDao.findByInterpretationId(interpretation.getId());
        Map<String, Object> result = new HashMap<>();
        result.put("interpretation", interpretation);
        result.put("replies", replies == null ? Collections.emptyList() : replies);
        return result;
    }

    @Override
    public void saveInterpretation(Integer reportId, String managerName, String content) {
        if (reportId == null) {
            throw new IllegalArgumentException("reportId不能为空");
        }
        HealthReport report = reportDao.findHealthReportById(reportId);
        if (report == null) {
            throw new IllegalArgumentException("报告不存在");
        }
        String manager = StringUtils.hasText(managerName) ? managerName.trim() : "system";
        String c = content == null ? "" : content.trim();
        if (c.length() > 2000) {
            c = c.substring(0, 2000);
        }

        ReportInterpretation exists = reportInterpretationDao.findByReportId(reportId);
        if (exists == null) {
            ReportInterpretation it = new ReportInterpretation();
            it.setReportId(reportId);
            it.setMemberId(report.getMemberId());
            it.setManagerName(manager);
            it.setContent(c);
            reportInterpretationDao.insert(it);
        } else {
            reportInterpretationDao.updateContent(reportId, manager, c);
        }
    }

    @Override
    public void addMemberReply(Integer reportId, Integer memberId, String content) {
        if (reportId == null || memberId == null) {
            throw new IllegalArgumentException("参数不能为空");
        }
        if (!StringUtils.hasText(content)) {
            throw new IllegalArgumentException("反馈内容不能为空");
        }
        HealthReport report = reportDao.findHealthReportByIdForMember(reportId, memberId);
        if (report == null) {
            throw new IllegalArgumentException("报告不存在或无权访问");
        }
        ReportInterpretation interpretation = ensureInterpretation(reportId, report.getMemberId());
        Member member = null;
        try {
            member = memberDao.findMemberById(memberId);
        } catch (Exception ignored) {
        }
        String senderName = member == null ? ("member-" + memberId) : (StringUtils.hasText(member.getName()) ? member.getName() : member.getPhoneNumber());

        ReportInterpretationReply reply = new ReportInterpretationReply();
        reply.setInterpretationId(interpretation.getId());
        reply.setSenderRole("MEMBER");
        reply.setSenderName(senderName == null ? "" : senderName);
        String c = content.trim();
        if (c.length() > 500) {
            c = c.substring(0, 500);
        }
        reply.setContent(c);
        reportInterpretationReplyDao.insert(reply);
    }

    @Override
    public void addManagerReply(Integer reportId, String managerName, String content) {
        if (reportId == null) {
            throw new IllegalArgumentException("reportId不能为空");
        }
        if (!StringUtils.hasText(content)) {
            throw new IllegalArgumentException("回复内容不能为空");
        }
        HealthReport report = reportDao.findHealthReportById(reportId);
        if (report == null) {
            throw new IllegalArgumentException("报告不存在");
        }
        String manager = StringUtils.hasText(managerName) ? managerName.trim() : "system";
        ReportInterpretation interpretation = ensureInterpretation(reportId, report.getMemberId());

        ReportInterpretationReply reply = new ReportInterpretationReply();
        reply.setInterpretationId(interpretation.getId());
        reply.setSenderRole("MANAGER");
        reply.setSenderName(manager);
        String c = content.trim();
        if (c.length() > 500) {
            c = c.substring(0, 500);
        }
        reply.setContent(c);
        reportInterpretationReplyDao.insert(reply);
    }

    private ReportInterpretation ensureInterpretation(Integer reportId, Integer memberId) {
        ReportInterpretation interpretation = reportInterpretationDao.findByReportId(reportId);
        if (interpretation != null) {
            return interpretation;
        }
        ReportInterpretation it = new ReportInterpretation();
        it.setReportId(reportId);
        it.setMemberId(memberId);
        it.setManagerName("");
        it.setContent("");
        reportInterpretationDao.insert(it);
        return it;
    }
}

