package com.healthboot.controller;

import com.healthboot.dto.AiGovernanceStatsDto;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.Result;
import com.healthboot.pojo.AiCallLog;
import com.healthboot.pojo.HealthKbChunk;
import com.healthboot.pojo.PromptTemplate;
import com.healthboot.pojo.PromptTemplateVersion;
import com.healthboot.pojo.SensitiveWord;
import com.healthboot.service.AiGovernanceService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ai/governance")
public class AiGovernanceController {

    @Reference
    private AiGovernanceService aiGovernanceService;

    @RequestMapping("/stats")
    public Result stats(Integer days) {
        try {
            AiGovernanceStatsDto data = aiGovernanceService.getGovernanceStats(days == null ? 7 : days);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败：" + e.getMessage());
        }
    }

    @RequestMapping("/prompt/list")
    public Result promptList(Integer page,
                             Integer pageSize,
                             String keyword,
                             Integer enabled,
                             String scene) {
        try {
            PageResult data = aiGovernanceService.listPromptTemplates(page, pageSize, keyword, enabled, scene);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败：" + e.getMessage());
        }
    }

    @RequestMapping("/prompt/save")
    public Result promptSave(@RequestBody PromptTemplate template) {
        try {
            if (template != null && (template.getPublishedBy() == null || template.getPublishedBy().trim().isEmpty())) {
                template.setPublishedBy(currentOperator());
            }
            aiGovernanceService.savePromptTemplate(template);
            return new Result(true, "保存成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "保存失败：" + e.getMessage());
        }
    }

    @RequestMapping("/prompt/delete")
    public Result promptDelete(Integer id) {
        try {
            aiGovernanceService.deletePromptTemplate(id);
            return new Result(true, "删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "删除失败：" + e.getMessage());
        }
    }

    @RequestMapping("/prompt/versions")
    public Result promptVersions(String code) {
        try {
            List<PromptTemplateVersion> versions = aiGovernanceService.listPromptVersions(code);
            return new Result(true, "查询成功", versions);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败：" + e.getMessage());
        }
    }

    @RequestMapping("/prompt/publish")
    public Result promptPublish(@RequestBody PromptTemplateVersion version) {
        try {
            if (version != null && (version.getPublishedBy() == null || version.getPublishedBy().trim().isEmpty())) {
                version.setPublishedBy(currentOperator());
            }
            PromptTemplateVersion saved = aiGovernanceService.publishPromptVersion(version);
            return new Result(true, "发布成功", saved);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "发布失败：" + e.getMessage());
        }
    }

    @RequestMapping("/prompt/rollback")
    public Result promptRollback(@RequestBody Map<String, Object> payload) {
        try {
            if (payload == null || payload.get("code") == null || payload.get("version") == null) {
                return new Result(false, "code 与 version 不能为空");
            }
            String code = String.valueOf(payload.get("code"));
            Integer targetVersion = Integer.valueOf(String.valueOf(payload.get("version")));
            String changeNote = payload.get("changeNote") == null ? null : String.valueOf(payload.get("changeNote"));
            PromptTemplateVersion active = aiGovernanceService.rollbackPromptVersion(
                    code, targetVersion, currentOperator(), changeNote);
            return new Result(true, "已回滚至版本 v" + targetVersion, active);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "回滚失败：" + e.getMessage());
        }
    }

    @RequestMapping("/sensitive/list")
    public Result sensitiveList(Integer page,
                                Integer pageSize,
                                String keyword,
                                Integer enabled,
                                String level) {
        try {
            PageResult data = aiGovernanceService.listSensitiveWords(page, pageSize, keyword, enabled, level);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败：" + e.getMessage());
        }
    }

    @RequestMapping("/sensitive/save")
    public Result sensitiveSave(@RequestBody SensitiveWord word) {
        try {
            aiGovernanceService.saveSensitiveWord(word);
            return new Result(true, "保存成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "保存失败：" + e.getMessage());
        }
    }

    @RequestMapping("/sensitive/delete")
    public Result sensitiveDelete(Integer id) {
        try {
            aiGovernanceService.deleteSensitiveWord(id);
            return new Result(true, "删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "删除失败：" + e.getMessage());
        }
    }

    @RequestMapping("/log/list")
    public Result logList(Integer page,
                          Integer pageSize,
                          String scene,
                          String templateCode,
                          String status,
                          String traceId) {
        try {
            PageResult data = aiGovernanceService.listAiCallLogs(page, pageSize, scene, templateCode, status, traceId);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败：" + e.getMessage());
        }
    }

    @RequestMapping("/log/detail")
    public Result logDetail(Integer id) {
        try {
            AiCallLog log = aiGovernanceService.getAiCallLogDetail(id);
            return new Result(true, "查询成功", log);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败：" + e.getMessage());
        }
    }

    @RequestMapping("/kb/list")
    public Result kbList(Integer page,
                         Integer pageSize,
                         String keyword,
                         String category,
                         Integer enabled) {
        try {
            PageResult data = aiGovernanceService.listKbChunks(page, pageSize, keyword, category, enabled);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败：" + e.getMessage());
        }
    }

    @RequestMapping("/kb/save")
    public Result kbSave(@RequestBody HealthKbChunk chunk) {
        try {
            HealthKbChunk saved = aiGovernanceService.saveKbChunk(chunk);
            return new Result(true, "保存成功", saved);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "保存失败：" + e.getMessage());
        }
    }

    @RequestMapping("/kb/delete")
    public Result kbDelete(Integer id) {
        try {
            aiGovernanceService.deleteKbChunk(id);
            return new Result(true, "删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "删除失败：" + e.getMessage());
        }
    }

    private String currentOperator() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getName() != null && !auth.getName().trim().isEmpty()) {
                return auth.getName().trim();
            }
        } catch (Exception ignored) {
        }
        return "admin";
    }
}
