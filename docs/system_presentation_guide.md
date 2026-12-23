# Health Boot 系统讲解与代码讲解稿（全模块代码版）

本文档用于系统演示、答辩讲解和代码说明。  
重点目标有三个：

1. 先把系统讲清楚：它做什么、有哪些角色、前端是什么形态。
2. 再把功能讲清楚：每个角色能做什么、系统页面在哪。
3. 最后把代码讲清楚：五个模块都要有代码，尤其是 AI 相关代码要能讲到方法级别。

本文档已经合并两份讲稿思路：

- 一份偏“系统整体、角色、功能演示、答辩话术”。
- 一份偏“全模块代码结构、AI 代码、接口与实现”。

所以这份文档不是简单拼接，而是把两份文档融合成一份“能讲系统、能讲流程、能讲代码、能讲 AI”的主稿。

---

## 1. 系统整体怎么讲

### 1.1 系统是什么

Health Boot 是一个体检预约与健康报告管理系统。  
它实现的不是单一页面，而是完整业务闭环：

1. 用户浏览套餐并预约体检。
2. 后台维护检查项、检查组、套餐、预约容量和会员信息。
3. 到诊后形成健康报告。
4. 健康管理师做报告解读、随访和干预。
5. 用户继续查看报告、PDF、趋势、消息、家属报告和咨询内容。

一句话概括：

> 这是一个覆盖预约、报告、健康服务、消息通知和 AI 辅助能力的多角色体检管理系统。

### 1.2 前端是什么

这个系统前端不是微信小程序，而是两套网页：

- 后台管理端：PC Web
- 用户端：移动 H5

代码证据：

- 后台页面：`health_backend/src/main/resources/static/pages/`
- 移动页面：`health_mobile/src/main/resources/static/pages/`

文件位置：`health_mobile/src/main/resources/static/pages/order_detail.html`

```html
<link rel="stylesheet" href="../css/page-health-orderDetail.css"/>
<link rel="stylesheet" href="../css/mobile-theme.css"/>
<script src="../plugins/vue/vue.js"></script>
<script src="../plugins/vue/axios-0.18.0.js"></script>
<script src="../plugins/healthmobile.js"></script>
```

讲解口径：

- 有 `html/css/js`，说明是网页。
- 有 `vue.js` 和 `axios`，说明交互方式是 H5 页面。
- 页面放在 Spring Boot 的 `static/pages` 目录下，说明由后端直接提供。

### 1.3 系统分为几个角色

当前系统讲解时建议按三个角色展开：

| 角色 | 使用端 | 主要职责 |
|---|---|---|
| 管理员 | `health_backend` | 配置基础数据、权限、预约设置、报表和系统治理 |
| 健康管理师 | `health_backend` | 报告解读、随访、干预、咨询处理 |
| 用户/会员 | `health_mobile` | 浏览套餐、预约、查看报告、消息、家属、咨询、AI 助手 |

### 1.4 系统启动与端口

依赖环境：

- MySQL
- Redis
- Zookeeper

模块与端口：

| 模块 | 作用 | 默认端口 |
|---|---|---|
| `health_service_provider` | 核心 Provider 业务服务 | `81` |
| `health_backend` | 后台管理端 | `82` |
| `health_mobile` | 移动端 H5 | `84` |

推荐启动顺序：

1. MySQL / Redis / Zookeeper
2. `health_service_provider`
3. `health_backend`
4. `health_mobile`

---

## 2. 五个模块分别写了什么代码

### 2.1 模块职责总表

| 模块 | 代码职责 | 最适合拿来讲的文件 |
|---|---|---|
| `health_common` | 公共实体、DTO、工具类、常量 | `AiCallLog.java`、`Order.java`、`MemberMessage.java` |
| `health_interface` | Dubbo 服务接口定义 | `OrderService.java`、`AiAssistantService.java`、`AiGovernanceService.java` |
| `health_service_provider` | 业务实现、DAO、AI 调用、审计、敏感词、降级逻辑 | `OrderServiceImpl.java`、`AiAssistantServiceImpl.java`、`AiGovernanceServiceImpl.java`、`AiSchedulingClient.java` |
| `health_backend` | 后台端 Controller 和页面 | `AiGovernanceController.java`、`ReportController.java`、`ai_governance.html` |
| `health_mobile` | 移动端 Controller 和页面 | `OrderController.java`、`HealthReportController.java`、`AiAssistantController.java`、`ai_assistant.html` |

### 2.2 为什么项目要拆成五个模块

这个问题答辩时非常常见，可以直接这样回答：

> 我把系统拆成五个模块，是为了让公共模型、接口定义、业务实现、后台端、移动端职责清晰。`health_common` 保证数据结构统一，`health_interface` 保证服务能力统一，`health_service_provider` 负责真正业务逻辑，后台和移动端分别负责不同角色的页面与请求入口。

---

## 3. 每个模块的代码怎么讲

### 3.1 `health_common`：公共实体怎么讲

这一层主要放“多个模块都要共用”的对象。  
最适合讲的是 AI 审计日志实体，因为它能把 AI 调用的关键信息全部串起来。

文件位置：`health_common/src/main/java/com/healthboot/pojo/AiCallLog.java:1`

```java
public class AiCallLog implements Serializable {
    private Integer id;
    private String scene;
    private String templateCode;
    private String model;
    private String status;
    private Integer blocked;
    private Integer masked;
    private Integer durationMs;
    private Integer requestChars;
    private Integer responseChars;
    private String requestText;
    private String responseText;
    private String errorMessage;
    private Date createdTime;
```

这段代码的讲法：

- `scene`：AI 调用场景，比如健康问答、随访话术、AI 排班。
- `templateCode`：用的是哪一个提示词模板。
- `model`：实际使用的 AI 模型。
- `status`：调用成功、失败还是被拦截。
- `blocked` / `masked`：是否因为敏感词被拦截或脱敏。
- `requestText` / `responseText`：保留审计文本。
- `durationMs`：记录调用耗时。

现场答法：

> 这个实体说明我的 AI 不是一个黑盒，而是有完整审计记录的。后台可以看到一次 AI 调用的场景、模板、状态、耗时和请求响应摘要。

### 3.2 `health_interface`：接口层怎么讲

接口层不写业务细节，它定义的是“系统能提供什么能力”。

文件位置：`health_interface/src/main/java/com/healthboot/service/AiAssistantService.java:1`

```java
public interface AiAssistantService {

    String healthChat(String question);

    String generateFollowupScript(String memberName, String goal, String reportSummary);
}
```

文件位置：`health_interface/src/main/java/com/healthboot/service/AiGovernanceService.java:8`

```java
public interface AiGovernanceService {

    PageResult listPromptTemplates(Integer page, Integer pageSize, String keyword, Integer enabled, String scene);

    void savePromptTemplate(PromptTemplate template);

    void deletePromptTemplate(Integer id);

    PageResult listSensitiveWords(Integer page, Integer pageSize, String keyword, Integer enabled, String level);

    void saveSensitiveWord(SensitiveWord word);

    void deleteSensitiveWord(Integer id);

    PageResult listAiCallLogs(Integer page, Integer pageSize, String scene, String templateCode, String status);

    AiCallLog getAiCallLogDetail(Integer id);
}
```

这部分可以这样讲：

- `AiAssistantService` 定义 AI 生成能力。
- `AiGovernanceService` 定义 AI 治理能力。
- 一个负责“生成内容”，一个负责“管理规则和审计”，职责不同。

### 3.3 `health_mobile`：移动端 Controller 怎么讲

移动端 Controller 负责接收 H5 页面请求、校验登录态、再调用 Dubbo 服务。

文件位置：`health_mobile/src/main/java/com/healthboot/controller/AiAssistantController.java:16`

```java
@RestController
@RequestMapping("/ai")
public class AiAssistantController {

    @Reference
    private AiAssistantService aiAssistantService;

    @Reference
    private ReportService reportService;
```

文件位置：`health_mobile/src/main/java/com/healthboot/controller/AiAssistantController.java:26`

```java
@RequestMapping("/chat")
public Result chat(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
    Member member = getCurrentMember(request);
    if (member == null) {
        return new Result(false, "登录已过期，请重新登录");
    }
    if (payload == null || payload.get("question") == null) {
        return new Result(false, "question不能为空");
    }
    try {
        String question = String.valueOf(payload.get("question"));
        String answer = aiAssistantService.healthChat(question);
        return new Result(true, "生成成功", answer);
    } catch (Exception e) {
        e.printStackTrace();
        return new Result(false, "生成失败");
    }
}
```

文件位置：`health_mobile/src/main/java/com/healthboot/controller/AiAssistantController.java:45`

```java
@RequestMapping("/followup")
public Result followup(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
    Member member = getCurrentMember(request);
    if (member == null) {
        return new Result(false, "登录已过期，请重新登录");
    }
    if (payload == null) {
        return new Result(false, "参数不能为空");
    }
    try {
        String goal = payload.get("goal") == null ? "" : String.valueOf(payload.get("goal"));
        Integer reportId = payload.get("reportId") == null ? null : Integer.valueOf(String.valueOf(payload.get("reportId")));

        String summary = "";
        if (reportId != null) {
            HealthReport report = reportService.getHealthReportDetail(reportId, member.getId(), false);
            if (report != null) {
                summary = "风险等级：" + (report.getRiskLevel() == null ? "-" : report.getRiskLevel()) + "\n"
                        + "关键指标：" + (report.getKeyIndicators() == null ? "" : report.getKeyIndicators()) + "\n"
                        + "总评：" + (report.getOverallSummary() == null ? "" : report.getOverallSummary()) + "\n"
                        + "异常摘要：" + (report.getAbnormalSummary() == null ? "" : report.getAbnormalSummary());
            }
        }

        String script = aiAssistantService.generateFollowupScript(member.getName(), goal, summary);
        return new Result(true, "生成成功", script);
    } catch (Exception e) {
        e.printStackTrace();
        return new Result(false, "生成失败");
    }
}
```

移动端 AI Controller 可以这样讲：

- `/ai/chat`：接用户问题，调用 `aiAssistantService.healthChat(question)`。
- `/ai/followup`：先调用 `reportService.getHealthReportDetail(...)` 取报告摘要，再调用 `generateFollowupScript(...)`。
- 这说明 AI 不是脱离业务的聊天，而是和报告数据联动的。

### 3.4 `health_mobile`：移动端 AI 页面怎么讲

文件位置：`health_mobile/src/main/resources/static/pages/ai_assistant.html:1`

```html
<title>AI 辅助工作台</title>
<script src="../plugins/healthmobile.js"></script>
<script src="../plugins/vue/vue.js"></script>
<script src="../plugins/vue/axios-0.18.0.js"></script>
<link rel="stylesheet" href="../css/mobile-rebuild.css"/>
<link rel="stylesheet" href="../css/member-workbench.css?v=20260321b"/>
```

文件位置：`health_mobile/src/main/resources/static/pages/ai_assistant.html:120`

```html
<div v-if="tab === 'chat'" class="wb-workbench-grid">
    <div class="wb-form-grid is-single">
        <label class="wb-field-shell">
            <span>健康问题</span>
            <textarea v-model="chat.question" placeholder="例如：这份报告里最需要优先处理的风险是什么？接下来该怎么调整生活方式？"></textarea>
        </label>
    </div>
    <div class="wb-card-actions">
        <button class="wb-button" type="button" @click="sendChat" :disabled="loading">{{ loading ? '生成中...' : '生成回答' }}</button>
    </div>
</div>
```

这一段页面代码可以这样讲：

- 移动端 AI 页面仍然是 `Vue2 + axios`。
- `tab === 'chat'` 和 `tab === 'followup'` 分成健康问答和随访话术两个模式。
- `v-model="chat.question"` 表示用户输入直接绑定到数据模型。
- `@click="sendChat"` 表示按钮触发 AI 问答接口。

### 3.5 `health_backend`：后台 AI 治理 Controller 怎么讲

后台这层负责让管理员管理 AI 模板、敏感词和调用日志。

文件位置：`health_backend/src/main/java/com/healthboot/controller/AiGovernanceController.java:14`

```java
@RestController
@RequestMapping("/ai/governance")
public class AiGovernanceController {

    @Reference
    private AiGovernanceService aiGovernanceService;
```

文件位置：`health_backend/src/main/java/com/healthboot/controller/AiGovernanceController.java:21`

```java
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
```

文件位置：`health_backend/src/main/java/com/healthboot/controller/AiGovernanceController.java:95`

```java
@RequestMapping("/log/list")
public Result logList(Integer page,
                      Integer pageSize,
                      String scene,
                      String templateCode,
                      String status) {
    try {
        PageResult data = aiGovernanceService.listAiCallLogs(page, pageSize, scene, templateCode, status);
        return new Result(true, "查询成功", data);
    } catch (Exception e) {
        e.printStackTrace();
        return new Result(false, "查询失败：" + e.getMessage());
    }
}
```

后台 AI 治理这部分要这样讲：

- `prompt/list`：查提示词模板。
- `sensitive/list`：查敏感词规则。
- `log/list`：查 AI 调用审计日志。
- 这说明后台不只是“能调用 AI”，而且“能治理 AI”。

### 3.6 `health_backend`：后台 AI 页面怎么讲

文件位置：`health_backend/src/main/resources/static/pages/ai_governance.html:35`

```html
<el-tabs v-model="activeTab">
    <el-tab-pane label="提示词模板" name="prompt">
        ...
    </el-tab-pane>

    <el-tab-pane label="敏感词" name="sensitive">
        ...
    </el-tab-pane>

    <el-tab-pane label="审计日志" name="audit">
        ...
    </el-tab-pane>
</el-tabs>
```

文件位置：`health_backend/src/main/resources/static/pages/ai_governance.html:137`

```html
<el-tab-pane label="审计日志" name="audit">
    <div class="panel">
        <el-select v-model="logFilters.scene" placeholder="场景" style="width: 160px;">
            <el-option label="全部" value=""></el-option>
            <el-option label="健康问答" value="HEALTH_CHAT"></el-option>
            <el-option label="随访话术" value="FOLLOWUP_SCRIPT"></el-option>
            <el-option label="AI排班" value="DOCTOR_SCHEDULE"></el-option>
        </el-select>
        <el-input v-model="logFilters.templateCode" placeholder="模板编码" style="width: 200px;"></el-input>
        <el-select v-model="logFilters.status" placeholder="状态" style="width: 140px;">
            <el-option label="全部" value=""></el-option>
            <el-option label="SUCCESS" value="SUCCESS"></el-option>
            <el-option label="FAILED" value="FAILED"></el-option>
            <el-option label="BLOCKED" value="BLOCKED"></el-option>
        </el-select>
        <el-button type="primary" icon="el-icon-search" @click="loadLogs(1)">查询</el-button>
    </div>
</el-tab-pane>
```

这一段说明：

- 后台 AI 页面分为三个标签页：模板、敏感词、审计日志。
- 管理员可以筛选 AI 场景、模板编码和调用状态。
- 这就是 AI 治理中心的前端承载页面。

### 3.7 `health_service_provider`：AI 助手主服务怎么讲

Provider 是整个系统的核心业务层。  
AI 相关最值得讲的是 `AiAssistantServiceImpl`，因为这里真正实现了：

- 健康问答
- 随访话术生成
- 敏感词检查
- 外部大模型调用
- 本地降级
- 审计日志记录

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/AiAssistantServiceImpl.java:24`

```java
@Service(interfaceClass = AiAssistantService.class)
public class AiAssistantServiceImpl implements AiAssistantService {

    private static final String DEFAULT_API_URL = "https://api.deepseek.com/v1/chat/completions";
    private static final String DEFAULT_MODEL = "deepseek-chat";
    private static final int MAX_AUDIT_TEXT = 4000;
```

这一段先说明：

- 它实现的是 `AiAssistantService`。
- 默认接的是 DeepSeek Chat 接口。
- `MAX_AUDIT_TEXT` 说明 AI 请求响应不会无限制落库，而是做了审计截断。

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/AiAssistantServiceImpl.java:40`

```java
@Override
public String healthChat(String question) {
    String raw = question == null ? "" : question.trim();
    if (raw.isEmpty()) {
        return "问题不能为空";
    }

    String checked = applySensitivePolicy(raw);
    if (checked == null) {
        writeBlockedLog("HEALTH_CHAT", "AI_HEALTH_CHAT", raw.length());
        return "内容包含敏感词，已拦截。";
    }
    boolean masked = !checked.equals(raw);

    PromptTemplate tpl = getEnabledPrompt("AI_HEALTH_CHAT");
    String system = tpl == null
            ? "你是体检预约与报告管理系统的 AI 助手。你可以用通俗中文解释健康体检报告相关概念，给出一般性健康建议。"
            + "注意：不要进行诊断或给出处方；需要时提醒用户去正规医院就诊。回答尽量结构化（要点/建议/注意事项）。"
            : tpl.getSystemTpl();
    String user = tpl == null
            ? "用户问题：" + checked
            : applyVars(tpl.getUserTpl(), varsOf("question", checked));
    return callDeepseekWithAudit("HEALTH_CHAT", "AI_HEALTH_CHAT", system, user, masked);
}
```

这段代码要这样讲：

1. 先清洗用户问题。
2. 调用 `applySensitivePolicy(raw)` 做敏感词检查。
3. 如果命中 BLOCK 策略，就调用 `writeBlockedLog(...)` 记日志并拦截。
4. 如果没有模板，就用默认 system prompt；如果有模板，就从库里取模板。
5. 最后统一调用 `callDeepseekWithAudit(...)` 执行 AI 调用并写审计日志。

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/AiAssistantServiceImpl.java:65`

```java
@Override
public String generateFollowupScript(String memberName, String goal, String reportSummary) {
    String name = memberName == null || memberName.trim().isEmpty() ? "用户" : memberName.trim();
    String g = goal == null ? "" : goal.trim();
    String summary = reportSummary == null ? "" : reportSummary.trim();

    String checkedGoal = applySensitivePolicy(g);
    String checkedSummary = applySensitivePolicy(summary);
    if (checkedGoal == null || checkedSummary == null) {
        writeBlockedLog("FOLLOWUP_SCRIPT", "AI_FOLLOWUP_SCRIPT", g.length() + summary.length());
        return "内容包含敏感词，已拦截。";
    }
    boolean masked = !checkedGoal.equals(g) || !checkedSummary.equals(summary);

    PromptTemplate tpl = getEnabledPrompt("AI_FOLLOWUP_SCRIPT");
    String system = tpl == null
            ? "你是一名健康管理师助手，请根据用户目标与报告摘要生成一段可直接发送给用户的随访话术。"
            + "要求：语气友好、不过度恐吓、包含行动建议与复查建议；明确说明仅为健康管理建议，不替代医生诊断。"
            : tpl.getSystemTpl();
```

这段说明 AI 随访话术不是瞎生成，而是：

- 带着用户姓名、目标和报告摘要生成。
- 先经过敏感词检查。
- 再经过模板控制。
- 最终输出更贴近健康管理场景。

### 3.8 `health_service_provider`：AI 审计调用怎么讲

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/AiAssistantServiceImpl.java:96`

```java
private String callDeepseekWithAudit(String scene,
                                     String templateCode,
                                     String systemContent,
                                     String userContent,
                                     boolean masked) {
    long start = System.currentTimeMillis();
    try {
        if (!hasApiKey()) {
            String fallback = buildLocalFallback(scene, userContent);
            long duration = Math.max(0L, System.currentTimeMillis() - start);
            String req = buildRequestText(systemContent, userContent);
            writeCallLog(scene, templateCode, "SUCCESS", 0, masked ? 1 : 0, (int) Math.min(duration, Integer.MAX_VALUE),
                    req, fallback, "LOCAL_FALLBACK", req.length(), safeLength(fallback));
            return fallback;
        }
        String resp = callDeepseek(systemContent, userContent);
        long duration = Math.max(0L, System.currentTimeMillis() - start);
        String req = buildRequestText(systemContent, userContent);
        writeCallLog(scene, templateCode, "SUCCESS", 0, masked ? 1 : 0, (int) Math.min(duration, Integer.MAX_VALUE),
                req, resp, null, req.length(), safeLength(resp));
        return resp;
    } catch (Exception e) {
        long duration = Math.max(0L, System.currentTimeMillis() - start);
        String msg = e.getMessage() == null ? "unknown error" : e.getMessage();
        String req = buildRequestText(systemContent, userContent);
        writeCallLog(scene, templateCode, "FAILED", 0, masked ? 1 : 0, (int) Math.min(duration, Integer.MAX_VALUE),
                req, null, msg, req.length(), 0);
        return "AI 服务暂不可用：" + msg;
    }
}
```

这是 AI 部分最关键的一段，建议重点讲：

- `hasApiKey()`：判断当前环境是否配置了真实外部模型。
- 没有 API Key 时，调用 `buildLocalFallback(...)` 走本地演示模式。
- 有 API Key 时，调用 `callDeepseek(...)` 访问外部大模型。
- 无论成功、失败还是降级，都调用 `writeCallLog(...)` 写审计日志。

这一段最能证明：

> 我不是只把 AI 接口接上了，而是把“真实调用、降级容错、审计留痕”一起做了。

### 3.9 `health_service_provider`：AI 审计日志落库怎么讲

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/AiAssistantServiceImpl.java:304`

```java
private void writeBlockedLog(String scene, String templateCode, int requestChars) {
    writeCallLog(scene, templateCode, "BLOCKED", 1, 0, 0, "[BLOCKED]", null, "SENSITIVE_BLOCK", requestChars, 0);
}

private void writeCallLog(String scene,
                          String templateCode,
                          String status,
                          int blocked,
                          int masked,
                          int durationMs,
                          String requestText,
                          String responseText,
                          String errorMessage,
                          Integer rawRequestChars,
                          Integer rawResponseChars) {
    if (aiCallLogDao == null) {
        return;
    }
    try {
        AiCallLog log = new AiCallLog();
        log.setScene(scene);
        log.setTemplateCode(templateCode);
        log.setModel(getModel());
        log.setStatus(status);
        log.setBlocked(blocked);
        log.setMasked(masked);
        log.setDurationMs(durationMs);
        log.setRequestChars(rawRequestChars == null ? safeLength(requestText) : rawRequestChars);
        log.setResponseChars(rawResponseChars == null ? safeLength(responseText) : rawResponseChars);
        log.setRequestText(limitText(requestText, MAX_AUDIT_TEXT));
        log.setResponseText(limitText(responseText, MAX_AUDIT_TEXT));
        log.setErrorMessage(limitText(errorMessage, 255));
        aiCallLogDao.insert(log);
    } catch (Exception ignored) {
    }
}
```

这段讲法：

- `writeBlockedLog(...)`：专门记录敏感词拦截。
- `writeCallLog(...)`：统一记录成功、失败、脱敏、耗时和请求响应摘要。
- `limitText(...)`：控制审计文本长度，避免日志表无限膨胀。
- `aiCallLogDao.insert(log)`：最终把审计记录落库。

### 3.10 `health_service_provider`：敏感词策略怎么讲

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/AiAssistantServiceImpl.java:414`

```java
private String applySensitivePolicy(String text) {
    String s = text == null ? "" : text;
    if (sensitiveWordDao == null) {
        return s;
    }
    try {
        for (SensitiveWord w : sensitiveWordDao.findAllEnabled()) {
            if (w == null || !StringUtils.hasText(w.getWord())) {
                continue;
            }
            String word = w.getWord().trim();
            if (word.isEmpty()) {
                continue;
            }
```

这段可以这样讲：

- Provider 会从 `SensitiveWordDao.findAllEnabled()` 读取当前启用的敏感词。
- 如果策略是 BLOCK，就返回 `null`，上层直接拦截。
- 如果策略是 MASK，就把命中词替换后继续发送给 AI。

这部分对应后台 AI 治理中心里的“敏感词管理”。

### 3.11 `health_service_provider`：AI 治理服务怎么讲

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/AiGovernanceServiceImpl.java:21`

```java
@Service(interfaceClass = AiGovernanceService.class)
@Transactional
public class AiGovernanceServiceImpl implements AiGovernanceService {
```

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/AiGovernanceServiceImpl.java:48`

```java
@Override
public void savePromptTemplate(PromptTemplate template) {
    if (promptTemplateDao == null) {
        throw new IllegalStateException("promptTemplateDao not configured");
    }
    if (template == null) {
        throw new IllegalArgumentException("template不能为空");
    }
    String code = trim(template.getCode());
    if (!StringUtils.hasText(code)) {
        throw new IllegalArgumentException("code不能为空");
    }
    template.setCode(code);
    template.setName(StringUtils.hasText(template.getName()) ? template.getName().trim() : code);
    template.setScene(StringUtils.hasText(template.getScene()) ? template.getScene().trim() : "AI");
```

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/AiGovernanceServiceImpl.java:153`

```java
@Override
public PageResult listAiCallLogs(Integer page, Integer pageSize, String scene, String templateCode, String status) {
    if (aiCallLogDao == null) {
        return new PageResult(0L, Collections.emptyList());
    }
    int currentPage = page == null || page < 1 ? 1 : page;
    int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
    PageHelper.startPage(currentPage, size);
    Page<AiCallLog> pageData = aiCallLogDao.findByPage(trim(scene), trim(templateCode), trim(status));
    List rows = pageData == null ? Collections.emptyList() : pageData.getResult();
    long total = pageData == null ? 0L : pageData.getTotal();
    return new PageResult(total, rows);
}
```

AI 治理服务这部分说明：

- 模板保存会做空值、编码唯一性、启用状态校验。
- 审计日志查询走分页，方便后台按场景、模板、状态筛选。
- 这就是后台治理页面和数据库之间的业务承接层。

### 3.12 `health_service_provider`：AI 排班怎么讲

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/AiSchedulingClient.java:45`

```java
DoctorScheduleResponse call(DoctorScheduleRequest request) throws IOException {
    long start = System.currentTimeMillis();
    String requestText = null;
    int maskedFlag = 0;
    try {
        String apiKey = getEnvOrDefault("DEEPSEEK_API_KEY", "deepseek.api.key", "");
        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalStateException("DEEPSEEK_API_KEY not configured");
        }
        HttpURLConnection connection = (HttpURLConnection) new URL(getApiUrl()).openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("Authorization", "Bearer " + apiKey);
        connection.setDoOutput(true);
```

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/AiSchedulingClient.java:66`

```java
PromptTemplate tpl = getEnabledPrompt("AI_DOCTOR_SCHEDULE");
String rawPreference = request.getPreference();
String safePreference = rawPreference == null ? "" : applySensitivePolicy(rawPreference);
maskedFlag = rawPreference != null && !safePreference.equals(rawPreference) ? 1 : 0;

Map<String, Object> vars = varsOf(
        "doctors", JSON.toJSONString(request.getDoctors()),
        "dates", JSON.toJSONString(request.getDates()),
        "slotsPerDay", request.getSlotsPerDay(),
        "department", request.getDepartment() == null ? "" : request.getDepartment(),
        "preference", safePreference);
```

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/AiSchedulingClient.java:163`

```java
private void writeCallLog(String scene,
                          String templateCode,
                          String status,
                          int blocked,
                          int masked,
                          int durationMs,
                          String requestText,
                          String responseText,
                          String errorMessage) {
    if (aiCallLogDao == null) {
        return;
    }
    try {
        AiCallLog log = new AiCallLog();
        log.setScene(scene);
        log.setTemplateCode(templateCode);
        log.setModel(getModel());
        log.setStatus(status);
        log.setBlocked(blocked);
        log.setMasked(masked);
```

AI 排班这部分能说明两个点：

1. AI 能力不只用于对话，还能用于业务决策辅助。
2. AI 排班也走同一套模板、敏感词、审计日志体系。

### 3.13 `health_service_provider`：AI 运行时配置怎么讲

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/AiRuntimeConfig.java:21`

```java
static String get(String envKey, String propertyKey, String defaultValue) {
    String value = clean(System.getenv(envKey));
    if (value != null) {
        return value;
    }

    value = clean(System.getProperty(propertyKey));
    if (value != null) {
        return value;
    }

    value = clean(getLocalEnv().get(envKey));
    if (value != null) {
        return value;
    }
    return defaultValue;
}
```

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/AiRuntimeConfig.java:59`

```java
private static Map<String, String> loadLocalEnv() {
    Map<String, String> values = new LinkedHashMap<>();
    Path[] candidates = new Path[] {
            Paths.get(".env.health.local").toAbsolutePath().normalize(),
            Paths.get("..", ".env.health.local").toAbsolutePath().normalize()
    };
```

这部分讲法：

- AI 配置优先从环境变量读取。
- 没有环境变量时，再看 JVM 参数。
- 还不行就从 `.env.health.local` 读取。

这说明系统在本地演示环境和正式环境都能灵活切换配置。

---

## 4. AI 代码完整链路怎么讲

### 4.1 AI 健康问答链路

1. 用户在 `ai_assistant.html` 页面输入健康问题。
2. 页面点击按钮后调用移动端 `/ai/chat`。
3. `AiAssistantController.chat()` 先校验登录，再调用 `aiAssistantService.healthChat(question)`。
4. `AiAssistantServiceImpl.healthChat()` 先做敏感词检查，再取模板，再调用 `callDeepseekWithAudit()`。
5. `callDeepseekWithAudit()` 决定是访问真实模型还是本地降级。
6. `writeCallLog()` 把调用结果写到 `AiCallLog`。
7. 后台 `AiGovernanceController.logList()` 可以查询这次调用记录。

### 4.2 AI 随访话术链路

1. 用户或健康管理师触发随访话术生成。
2. `AiAssistantController.followup()` 先调用 `reportService.getHealthReportDetail(...)` 取报告摘要。
3. `AiAssistantServiceImpl.generateFollowupScript(...)` 把姓名、目标、报告摘要拼成 prompt。
4. 敏感词检查后进入 `callDeepseekWithAudit()`。
5. 返回结果后前端直接展示随访话术。

### 4.3 AI 治理链路

1. 管理员在 `ai_governance.html` 页面维护模板。
2. 后台调用 `AiGovernanceController.promptSave()`。
3. `AiGovernanceServiceImpl.savePromptTemplate(...)` 做合法性校验并落库。
4. 业务侧下一次调用 AI 时通过 `getEnabledPrompt(code)` 读取最新模板。
5. 审计日志通过 `listAiCallLogs(...)` 回到后台展示。

---

## 5. 如果老师专门追问“AI 是怎么写的”

### 5.1 标准回答模板

> AI 部分我不是只接了一个聊天接口，而是拆成了用户侧的 `AiAssistantController`、后台治理侧的 `AiGovernanceController`、接口层的 `AiAssistantService` 和 `AiGovernanceService`、业务实现层的 `AiAssistantServiceImpl` 与 `AiGovernanceServiceImpl`，并且补了 `AiSchedulingClient` 作为业务决策辅助。AI 调用前会先走 `applySensitivePolicy()` 做敏感词检查，再通过 `getEnabledPrompt()` 读取模板，真正调用时统一走 `callDeepseekWithAudit()`，无论成功、失败还是本地降级都会落到 `AiCallLog`，后台页面可以按场景、模板和状态查询审计日志。

### 5.2 如果老师问“AI 调用了什么方法”

可以直接按下面表格回答：

| 层 | 方法 | 作用 |
|---|---|---|
| 移动端页面 | `sendChat()` / `generateFollowup()` | 触发 AI 请求 |
| 移动端 Controller | `chat()` / `followup()` | 校验登录态并收集参数 |
| 移动端 Controller | `reportService.getHealthReportDetail()` | 获取报告上下文 |
| AI 主服务 | `healthChat()` | 处理健康问答 |
| AI 主服务 | `generateFollowupScript()` | 处理随访话术生成 |
| AI 主服务 | `applySensitivePolicy()` | 敏感词拦截/脱敏 |
| AI 主服务 | `getEnabledPrompt()` | 加载提示词模板 |
| AI 主服务 | `callDeepseekWithAudit()` | 统一调用模型并写审计 |
| AI 主服务 | `writeCallLog()` | 记录成功/失败/拦截日志 |
| 后台治理服务 | `savePromptTemplate()` | 保存模板 |
| 后台治理服务 | `listAiCallLogs()` | 分页查询审计日志 |
| AI 排班 | `AiSchedulingClient.call()` | 调用 AI 生成排班建议 |

### 5.3 为什么 AI 这部分能证明是自己写的

建议答法：

> 因为这部分不是简单接外部接口。我把 AI 能力拆成了生成、治理、审计和配置四层：前端页面负责输入和展示，Controller 负责登录态和参数，Provider 负责敏感词、模板、模型调用和降级，后台治理负责模板和日志查询。如果不是自己真正实现过，很难把 `applySensitivePolicy()`、`callDeepseekWithAudit()`、`writeCallLog()`、`AiGovernanceServiceImpl.savePromptTemplate()`、`AiRuntimeConfig.get()` 这些方法之间的关系讲清楚。

---

## 6. 最后一段总结

如果老师要求我总结“全项目代码结构”，我会这样说：

> 这个项目的五个模块职责非常清楚：`health_common` 定义公共对象，`health_interface` 定义服务能力，`health_service_provider` 实现真正业务逻辑，`health_backend` 提供后台页面和治理入口，`health_mobile` 提供用户 H5 页面和请求入口。普通业务像预约取消、报告 PDF 预览已经形成完整闭环，而 AI 部分我又额外补齐了提示词模板、敏感词治理、调用审计、运行时配置和本地降级，所以代码不是零散拼接，而是完整可讲、可演示、可治理的一套系统。

---

## 7. 非 AI 核心业务代码也要怎么讲

如果老师说“不要只讲 AI，把核心业务代码也讲一下”，建议按下面三段来讲：

1. 预约取消 / 改期
2. 报告 PDF 在线预览
3. 后台报告与运营承接

### 7.1 移动端订单取消与改期入口

文件位置：`health_mobile/src/main/java/com/healthboot/controller/OrderController.java:193`

```java
@RequestMapping("/cancel")
public Result cancel(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
    Member member = (Member) request.getSession().getAttribute("MemberMessage");
    if (member == null) {
        return new Result(false, "登录已过期，请重新登录");
    }
    if (payload == null || payload.get("orderId") == null) {
        return new Result(false, "orderId不能为空");
    }
    try {
        Integer orderId = Integer.valueOf(String.valueOf(payload.get("orderId")));
        String reason = payload.get("reason") == null ? null : String.valueOf(payload.get("reason"));
        return orderService.cancel(member.getId(), orderId, reason);
    } catch (Exception e) {
        e.printStackTrace();
        return new Result(false, "取消失败");
    }
}
```

文件位置：`health_mobile/src/main/java/com/healthboot/controller/OrderController.java:212`

```java
@RequestMapping("/reschedule")
public Result reschedule(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
    Member member = (Member) request.getSession().getAttribute("MemberMessage");
    if (member == null) {
        return new Result(false, "登录已过期，请重新登录");
    }
    if (payload == null || payload.get("orderId") == null) {
        return new Result(false, "orderId不能为空");
    }
    if (payload.get("newOrderDate") == null) {
        return new Result(false, "newOrderDate不能为空");
    }
    try {
        Integer orderId = Integer.valueOf(String.valueOf(payload.get("orderId")));
        String newOrderDate = String.valueOf(payload.get("newOrderDate"));
        String appointmentSlot = payload.get("appointmentSlot") == null ? null : String.valueOf(payload.get("appointmentSlot"));
        String reason = payload.get("reason") == null ? null : String.valueOf(payload.get("reason"));
        return orderService.reschedule(member.getId(), orderId, newOrderDate, appointmentSlot, reason);
    } catch (Exception e) {
        e.printStackTrace();
        return new Result(false, "改期失败");
    }
}
```

这一段要这样讲：

- 移动端订单功能并不是直接改数据库。
- Controller 只做三件事：取登录用户、校验参数、调用 `orderService.cancel()` 或 `orderService.reschedule()`。
- 这样做保证了权限和业务逻辑都在服务层统一控制。

### 7.2 Provider 里的订单核心业务怎么讲

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/OrderServiceImpl.java:337`

```java
public Result cancel(Integer memberId, Integer orderId, String reason) {
    if (memberId == null || orderId == null) {
        return new Result(false, "参数不能为空");
    }
    Order order = orderDao.findByIdForMember(orderId, memberId);
    if (order == null) {
        return new Result(false, "订单不存在或无权访问");
    }
    if ("已取消".equals(order.getOrderStatus())) {
        return new Result(false, "该预约已取消");
    }
    if (!Order.ORDERSTATUS_NO.equals(order.getOrderStatus())) {
        return new Result(false, "仅支持取消未到诊预约");
    }
    if (isBeforeToday(order.getOrderDate())) {
        return new Result(false, "该预约已过期，无法取消");
    }
    Integer reportCount = reportDao.countHealthReportsByOrderId(orderId);
    if (reportCount != null && reportCount > 0) {
        return new Result(false, "该预约已生成报告，无法取消");
    }
```

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/OrderServiceImpl.java:363`

```java
int updated = orderDao.cancelById(orderId, new Date(), cancelReason);
if (updated <= 0) {
    return new Result(false, "取消失败，请稍后重试");
}

try {
    if (order.getOrderDate() != null) {
        orderSettingDao.decReservationsByOrderDate(order.getOrderDate());
    }
} catch (Exception ignored) {
}

addCancelMessage(memberId, orderId, order.getOrderDate(), cancelReason);
```

这个业务层最适合回答“你写了哪些业务规则”：

- 只能取消自己的订单。
- 只能取消未到诊订单。
- 过期订单不能取消。
- 已经出报告的订单不能取消。
- 取消成功后还要回滚预约容量。
- 取消成功后还要写消息。

也就是说，这段代码不是 CRUD，而是完整业务闭环。

### 7.3 Provider 里的时段容量算法怎么讲

文件位置：`health_service_provider/src/main/java/com/healthboot/service/impl/OrderServiceImpl.java:351`

```java
int slotSize = DEFAULT_APPOINTMENT_SLOTS.length;
int totalReservations = Math.max(0, orderSetting.getReservations());
int unassigned = Math.max(0, totalReservations - knownBooked);
int totalRemain = Math.max(0, orderSetting.getNumber() - totalReservations);
int baseCapacity = orderSetting.getNumber() / slotSize;
int extra = orderSetting.getNumber() % slotSize;

List<Map<String, Object>> result = new ArrayList<>();
for (int i = 0; i < slotSize; i++) {
    String label = DEFAULT_APPOINTMENT_SLOTS[i];
    int capacity = baseCapacity + (i < extra ? 1 : 0);
    int booked = bookedBySlot.containsKey(label) ? bookedBySlot.get(label) : 0;
```

这一段可以这样讲：

- 系统不是简单返回“还能不能约”，而是把一天拆成若干预约时段。
- Provider 会根据总容量、已预约数量和每个时段的分配情况，动态算出 `remain`。
- 这样前端在改期或选时段时能展示更精确的数据。

### 7.4 移动端报告 PDF 入口怎么讲

文件位置：`health_mobile/src/main/java/com/healthboot/controller/HealthReportController.java:313`

```java
@RequestMapping("/pdf")
public void pdf(Integer reportId, Integer download, HttpServletRequest request, HttpServletResponse response) {
    Member member = getCurrentMember(request);
    if (member == null) {
        response.setStatus(401);
        return;
    }
    if (reportId == null) {
        response.setStatus(400);
        return;
    }
    try {
        HealthReport report = reportService.getHealthReportDetail(reportId, member.getId(), false);
        if (report == null) {
            response.setStatus(404);
            return;
        }

        ClassPathResource jrxml = new ClassPathResource("static/template/health_report.jrxml");
        JasperReport jasperReport = JasperCompileManager.compileReport(jrxml.getInputStream());

        Map<String, Object> params = new HashMap<>();
        params.put("reportNo", report.getReportNo());
```

这一段的重点是：

- 先校验登录。
- 再校验报告是否属于当前会员。
- 再读取 Jasper 模板。
- 再组装参数并输出 PDF。

所以可以直接说：

> 我的 PDF 不是单纯文件下载，而是“权限校验 + 模板渲染 + 在线预览”的组合功能。

### 7.5 后台报告 PDF 承接怎么讲

文件位置：`health_backend/src/main/java/com/healthboot/controller/ReportController.java:286`

```java
ClassPathResource jrxml = new ClassPathResource("static/template/health_report.jrxml");
JasperReport jasperReport = JasperCompileManager.compileReport(jrxml.getInputStream());

Map<String, Object> params = new HashMap<>();
params.put("reportNo", report.getReportNo());
params.put("reportDate", report.getReportDate() == null ? "-" : DateUtils.parseDate2String(report.getReportDate()));
params.put("institutionName", report.getInstitutionName());
params.put("reportStatus", report.getReportStatus());
params.put("riskLevel", report.getRiskLevel());
params.put("abnormalCount", report.getAbnormalCount() == null ? 0 : report.getAbnormalCount());
params.put("indicatorCount", report.getIndicatorCount() == null ? 0 : report.getIndicatorCount());
```

文件位置：`health_backend/src/main/java/com/healthboot/controller/ReportController.java:305`

```java
String operator = currentUsername();
String wmReportNo = report.getReportNo() == null ? String.valueOf(reportId) : report.getReportNo();
String defaultTpl = "仅供演示｜${reportNo}｜${operator}｜${now}";
String tpl = defaultTpl;
try {
    boolean isDownloadWm = download != null && download == 1;
    String baseTpl = systemSettingService == null
            ? defaultTpl
            : systemSettingService.getValue("WATERMARK_BACKEND_PDF_TEMPLATE", defaultTpl);
```

后台 PDF 这一段说明：

- 后台和移动端复用同一个 Jasper 模板思路。
- 但后台会把操作员信息放进水印里。
- 这体现了“同一份报告，不同端有不同审计策略”。

---

## 8. 角色、页面、控制器、服务、数据表总对照

这一节适合做答辩时的“总导航”。

| 角色 | 功能 | 页面 | Controller | Service | 关键表 |
|---|---|---|---|---|---|
| 用户 | 在线预约 | `orderInfo.html` | `health_mobile/.../OrderController.java` | `OrderService` | `t_order`、`t_ordersetting` |
| 用户 | 取消预约 | `order_detail.html` | `OrderController.cancel()` | `OrderServiceImpl.cancel()` | `t_order`、`t_ordersetting`、`t_member_message` |
| 用户 | 报告查看 | `health_report_detail.html` | `HealthReportController` | `ReportService` | `t_health_report` |
| 用户 | PDF 预览 | `health_report_pdf.html` | `HealthReportController.pdf()` | `ReportService` | `t_health_report`、访问日志表 |
| 用户 | 消息中心 | `message_center.html` | `MessageController` | `MessageService` | `t_member_message` |
| 用户 | AI 问答 | `ai_assistant.html` | `AiAssistantController.chat()` | `AiAssistantServiceImpl.healthChat()` | `t_prompt_template`、`t_sensitive_word`、`t_ai_call_log` |
| 用户 | AI 随访话术 | `ai_assistant.html` | `AiAssistantController.followup()` | `AiAssistantServiceImpl.generateFollowupScript()` | `t_health_report`、`t_ai_call_log` |
| 管理员 | AI 模板治理 | `ai_governance.html` | `AiGovernanceController.promptList()` | `AiGovernanceServiceImpl` | `t_prompt_template` |
| 管理员 | AI 敏感词治理 | `ai_governance.html` | `AiGovernanceController.sensitiveList()` | `AiGovernanceServiceImpl` | `t_sensitive_word` |
| 管理员 | AI 审计日志 | `ai_governance.html` | `AiGovernanceController.logList()` | `AiGovernanceServiceImpl` | `t_ai_call_log` |
| 健康管理师 | 报告审核 | `report_audit.html` | `ReportController` | `ReportService` | `t_health_report_audit` |
| 健康管理师 | 报告解读 | `report_interpretation.html` | `ReportInterpretationController` | `ReportService` | `t_health_report`、`t_health_report_item` |

---

## 9. 演示时建议按什么顺序讲代码

如果现场老师要求“不要只看页面，直接讲代码”，建议按下面顺序：

### 9.1 第一段：先讲用户端请求入口

先打开：

- `health_mobile/src/main/java/com/healthboot/controller/OrderController.java`
- `health_mobile/src/main/java/com/healthboot/controller/HealthReportController.java`
- `health_mobile/src/main/java/com/healthboot/controller/AiAssistantController.java`

原因：

- 这三段最能说明移动端页面背后不是假按钮，而是有真实控制器承接。

### 9.2 第二段：再讲 Provider 业务逻辑

再打开：

- `health_service_provider/src/main/java/com/healthboot/service/impl/OrderServiceImpl.java`
- `health_service_provider/src/main/java/com/healthboot/service/impl/AiAssistantServiceImpl.java`
- `health_service_provider/src/main/java/com/healthboot/service/impl/AiGovernanceServiceImpl.java`

原因：

- 这三段最能说明系统真正的业务规则都写在 Provider，而不是写在 Controller 里。

### 9.3 第三段：最后讲后台治理能力

最后打开：

- `health_backend/src/main/java/com/healthboot/controller/AiGovernanceController.java`
- `health_backend/src/main/resources/static/pages/ai_governance.html`

原因：

- 这能证明后台不是只做 CRUD 页面，而是能治理模板、敏感词和审计日志。

---

## 10. 更全面的答辩收尾说法

如果老师最后问“你这个系统到底完成到了什么程度”，可以这样总结：

> 现在这个系统已经不是原始框架，而是具备完整业务链路的版本。传统业务上，已经实现了套餐、预约、取消、改期、报告查看、PDF 预览、消息中心和后台报表；架构上，已经形成 `common + interface + provider + backend + mobile` 五模块分层；AI 方面，也不是单纯接接口，而是补齐了提示词模板、敏感词策略、调用审计、本地降级、AI 排班和后台治理页面。所以无论从业务功能、模块结构还是代码可讲性来说，当前系统都已经达到了可演示、可答辩、可继续扩展的状态。

---

## 11. 关键数据表也可以怎么讲

如果老师追问“你的系统落到数据库里具体有什么表”，可以重点讲这些：

| 表名 | 作用 | 对应功能 |
|---|---|---|
| `t_order` | 预约订单主表 | 下单、取消、改期、订单详情 |
| `t_ordersetting` | 某日期预约容量配置 | 预约日历、时段剩余名额 |
| `t_member` | 用户会员表 | 登录、个人资料、预约归属 |
| `t_member_family` | 家属信息表 | 家属管理、家属报告 |
| `t_member_message` | 站内消息表 | 消息中心、预约和报告提醒 |
| `t_health_report` | 健康报告主表 | 报告列表、详情、PDF、趋势 |
| `t_health_report_item` | 报告指标明细表 | 趋势分析、指标对比 |
| `t_health_report_audit` | 报告审核记录 | 后台报告审核 |
| `t_prompt_template` | AI 提示词模板表 | AI 模板治理 |
| `t_sensitive_word` | AI 敏感词表 | AI 内容拦截/脱敏 |
| `t_ai_call_log` | AI 调用审计日志表 | AI 调用留痕与追踪 |

讲这部分时建议这样说：

> 我在数据库层也按业务域做了拆分。订单、报告、消息、家属、AI 模板、敏感词、审计日志都有独立表，不是把所有内容都塞在一张表里，这样后续扩展和治理都会更清晰。

---

## 12. 10 分钟答辩演示建议流程

这一节适合你现场真正照着走。

### 12.1 第 1 分钟：先讲系统定位

开场直接说：

> 这是一个基于 Spring Boot 的体检预约与健康报告管理系统，前端分为后台 PC Web 和用户移动 H5，后端采用 Dubbo + MyBatis 多模块架构实现。

### 12.2 第 2-3 分钟：讲三个角色

按顺序讲：

1. 管理员：配置基础数据、权限、预约设置、系统治理。
2. 健康管理师：报告审核、解读、干预、随访。
3. 用户：预约、查看报告、消息、家属、咨询、AI 助手。

### 12.3 第 4-6 分钟：演示核心业务

建议演示：

1. 用户端预约。
2. 用户端订单详情。
3. 用户端取消预约或改期。
4. 用户端报告详情与 PDF。
5. 用户端消息中心。

### 12.4 第 7-8 分钟：演示 AI

建议演示：

1. 打开 `ai_assistant.html`。
2. 输入一个健康问题，演示 AI 问答。
3. 选择一个报告，演示 AI 随访话术。
4. 切到后台 `ai_governance.html`，展示模板、敏感词、审计日志。

### 12.5 第 9-10 分钟：讲代码

讲代码时建议按这个顺序：

1. `OrderController.cancel()`：说明用户请求入口。
2. `OrderServiceImpl.cancel()`：说明业务规则与回滚。
3. `HealthReportController.pdf()`：说明 PDF 预览和权限。
4. `AiAssistantServiceImpl.healthChat()`：说明 AI 生成。
5. `callDeepseekWithAudit()`：说明 AI 审计和降级。
6. `AiGovernanceServiceImpl`：说明后台治理。

最后一句收束：

> 所以这个系统不是静态展示，而是从业务、代码、数据库、AI 治理都已经贯通的一套完整系统。

---

## 13. 健康管理师角色：超详细讲解脚本

这一节不是简单罗列功能，而是按“我上台时怎么点、怎么说、老师问了怎么接”来写。  
如果现场需要专门讲健康管理师角色，可以直接照着这部分展开。

### 13.1 健康管理师在系统里的定位

健康管理师不是后台管理员的重复角色。  
管理员更偏向系统配置和运营治理，健康管理师更偏向“报告出来以后，如何把健康服务继续做下去”。

健康管理师的核心工作可以分成五块：

1. 看报告
2. 解读报告
3. 给建议
4. 做随访
5. 跟踪干预

一句话讲法：

> 健康管理师负责把体检报告变成有业务价值的健康服务，而不是让用户只看到一堆指标数字。

### 13.2 健康管理师上台讲解时的开场白

建议这样说：

> 下面我切换到健康管理师视角。这个角色主要负责体检后的后半段业务，也就是报告审核、报告解读、干预方案、随访任务以及用户咨询承接。也就是说，管理员负责把系统配置起来，健康管理师负责把健康服务真正做下去。

### 13.3 健康管理师演示顺序

建议按照下面顺序：

1. `report_manager.html`：先看报告列表。
2. `report_audit.html`：再看报告审核。
3. `report_interpretation.html`：再看报告解读。
4. `intervention_scheme.html`：再看干预方案。
5. `followup_workbench.html`：最后看随访任务。

这样顺序符合真实业务：

- 先有报告
- 再审核
- 再解释
- 再干预
- 再随访

### 13.4 健康管理师每一步怎么讲

#### 第一步：报告列表

我会打开：

- `health_backend/src/main/resources/static/pages/report_manager.html`

我会这样说：

> 这里是健康管理师查看报告的入口。用户完成体检以后，报告会集中出现在这里。健康管理师首先要确认报告是否生成、报告状态如何、风险等级如何、异常指标有多少。

老师如果问“这一步有什么意义”，可以这样答：

> 这一步是后续服务的基础，因为只有先把报告定位出来，后面的审核、解读和随访才有依据。

#### 第二步：报告审核

我会打开：

- `health_backend/src/main/resources/static/pages/report_audit.html`

我会这样说：

> 这里体现的是健康管理师对报告质量的把关。系统不是报告一生成就直接下发，而是可以先经过审核，再进入正式服务流程。

我会继续补一句：

> 审核通过以后，报告才能作为正式结果继续被解释、被导出、被用户查看。

#### 第三步：报告解读

我会打开：

- `health_backend/src/main/resources/static/pages/report_interpretation.html`

我会这样说：

> 这一页是健康管理师最核心的工作界面。用户看到的原始报告通常是指标和结论，而健康管理师要把这些内容翻译成用户能理解的语言，告诉他风险重点在哪里、生活方式要怎么调整、什么时候需要复查。

老师如果问“系统支持到什么程度”，可以这样答：

> 系统不只是保存一段文字，而是允许健康管理师围绕报告内容做结构化补充，后面还可以和 AI 随访话术、PDF 输出、消息提醒联动。

#### 第四步：干预方案

我会打开：

- `health_backend/src/main/resources/static/pages/intervention_scheme.html`
- `health_backend/src/main/resources/static/pages/intervention_control.html`

我会这样说：

> 如果报告显示用户已经有明确风险，比如血脂异常、血糖偏高、体重管理问题，那么健康管理师不会停留在“解释一下报告”，而是要进一步生成干预方案。这里可以把健康服务从一次性解释延伸到持续管理。

#### 第五步：随访工作台

我会打开：

- `health_backend/src/main/resources/static/pages/followup_workbench.html`

我会这样说：

> 随访工作台体现的是“服务延续性”。健康管理师可以根据报告结论、随访目标和历史记录，继续对用户做回访和提醒。也就是说，这个系统不是报告给完就结束，而是能继续跟进用户状态。

### 13.5 健康管理师角色的详细口播稿

如果需要完整连续讲一段，可以直接用下面这段：

> 现在我切换到健康管理师角色。这个角色主要承接的是体检后的健康服务过程。首先，我会在报告管理页面查看当前生成的体检报告，重点关注报告状态、风险等级和异常指标数量。接着，我会进入报告审核页面，确认报告是否已经通过审核。审核通过后，我再进入报告解读页面，把原始体检结果转换成用户更容易理解的健康解释。  
>  
> 如果用户的报告里存在比较明确的风险，比如血脂、血糖、肝功能、睡眠或体重管理问题，我还可以进入干预方案页面，制定更持续的管理方案。最后，在随访工作台中，我可以根据用户目标和报告摘要继续做回访，形成从体检报告到健康管理再到后续随访的完整闭环。  
>  
> 所以健康管理师这个角色不是简单看表格，而是把报告数据真正转化为后续健康服务。

### 13.6 健康管理师讲代码时优先讲哪几段

如果老师要求“你既然说健康管理师能做这些，那代码呢”，建议优先讲这几段：

1. `health_mobile/src/main/java/com/healthboot/controller/HealthReportController.java`
2. `health_backend/src/main/java/com/healthboot/controller/ReportController.java`
3. `health_service_provider/src/main/java/com/healthboot/service/impl/AiAssistantServiceImpl.java`
4. `health_service_provider/src/main/java/com/healthboot/service/impl/AiGovernanceServiceImpl.java`

理由：

- `HealthReportController` 体现用户如何拿到报告。
- `ReportController` 体现后台如何承接报告输出和审核。
- `AiAssistantServiceImpl` 体现健康管理师如何借助 AI 生成随访口径。
- `AiGovernanceServiceImpl` 体现后台如何管理 AI 模板和日志。

### 13.7 健康管理师与用户的会话：报告解读场景

这是最适合答辩时演示的一段真实业务会话。

#### 场景设定

- 用户已经完成体检。
- 系统已经生成健康报告。
- 健康管理师打开报告解读页面准备和用户沟通。

#### 会话脚本

健康管理师：

> 您好，我这边是健康管理师。您最近的体检报告已经出来了，我先给您讲一下总体情况。  
> 从系统里的报告结果来看，您这次的风险等级是中风险，异常指标主要集中在血脂和体重管理相关项目上。  
> 这说明目前最需要优先关注的是日常饮食结构和活动量，而不是单纯看某一个数值。

用户：

> 那是不是已经很严重了？需要马上去医院吗？

健康管理师：

> 目前从报告结果看，还不属于“立刻处理”的急症范围，但也不建议完全忽视。  
> 我的建议是先按照系统里给出的干预方向，把高油高糖饮食减下来，同时增加规律运动。  
> 如果 1 到 3 个月以后复查，相关指标还是持续偏高，那就建议进一步去医院做更专业的检查。

用户：

> 那我现在最应该先做什么？

健康管理师：

> 我这边会先在系统里给您整理一份更具体的健康建议和随访目标。  
> 对您来说，第一步不是一下子做很多事，而是先把晚餐结构、每周运动次数和睡眠时间稳定下来。  
> 我后面还会根据您的目标生成一份随访话术，方便下次继续跟进。

#### 这段会话背后对应的系统能力

- 报告列表和详情：定位本次报告
- 报告解读页：组织健康解释
- 干预方案页：沉淀可执行的建议
- 随访工作台：继续做跟踪
- AI 随访话术：生成结构化沟通文案

### 13.8 健康管理师与用户的会话：随访场景

健康管理师：

> 您好，我这边想跟进一下上次体检后给您的建议执行情况。  
> 根据系统里上次记录的随访目标，您当前主要是控制血脂和改善作息，这两项最近执行得怎么样？

用户：

> 饮食有稍微注意一点，但是运动坚持得不太好。

健康管理师：

> 这是比较常见的情况。  
> 系统里我给您记录的重点是先保证每周最少 3 次中等强度活动，不一定一开始就要做很重的训练。  
> 另外您上次报告里的异常指标数不算特别多，所以更适合先做可长期坚持的调整，而不是短期极端控制。

用户：

> 那我需要多久再复查？

健康管理师：

> 一般建议您先按当前方案执行 4 到 8 周，再结合变化决定是不是需要复查。  
> 如果期间有明显不适或者指标相关症状，那就不要等随访，直接去医院做进一步检查。

这段会话的讲解意义：

> 它能证明系统不是停留在一次性报告查看，而是真的支持健康管理师做连续服务。

---

## 14. 用户角色：超详细讲解脚本

### 14.1 用户在系统里的定位

用户是这个系统最核心的使用对象。  
对用户来说，系统价值不在于“后台有多少表”，而在于下面这条链路是否顺畅：

1. 能不能选套餐
2. 能不能约上号
3. 能不能看到订单
4. 能不能收到提醒
5. 能不能看懂报告
6. 能不能继续查趋势、看家属、做咨询

一句话讲法：

> 用户端是整个系统最直接的价值体现，因为所有后台管理和健康服务最终都要落到用户体验上。

### 14.2 用户角色上台讲解时的开场白

建议这样说：

> 下面我切换到普通用户视角。用户主要使用移动端 H5 页面。对用户来说，这个系统不是后台工具，而是一条完整的使用流程：先浏览套餐、再下单预约、再看订单、再接收消息、再查看健康报告，最后还能继续管理家属、发起咨询和使用 AI 助手。

### 14.3 用户端推荐演示顺序

建议顺序：

1. `index.html`
2. `setmeal.html`
3. `setmeal_detail.html`
4. `orderInfo.html`
5. `orderList.html`
6. `order_detail.html`
7. `message_center.html`
8. `health_report_list.html`
9. `health_report_detail.html`
10. `health_report_pdf.html`
11. `health_report_trend.html`
12. `family_manage.html`
13. `consult_center.html`
14. `ai_assistant.html`

### 14.4 用户每一步怎么讲

#### 第一步：首页

我会打开：

- `health_mobile/src/main/resources/static/pages/index.html`

我会这样说：

> 这是用户进入系统后的首页。用户在这里能看到套餐入口、订单入口、报告入口、消息中心、家属管理和 AI 辅助入口，所以首页本质上是用户所有核心功能的导航页。

#### 第二步：套餐列表和详情

我会打开：

- `setmeal.html`
- `setmeal_detail.html`

我会这样说：

> 用户首先要做的是浏览套餐，系统会展示套餐内容和适用信息。进入详情以后，用户就可以进一步决定是否预约。

#### 第三步：在线预约

我会打开：

- `orderInfo.html`

我会这样说：

> 在预约页面里，用户要选择日期、地点、套餐和体检人信息。提交以后系统会生成订单，而不是停留在前端页面。

如果老师问“这一步后端有没有承接”，可以答：

> 有，移动端会把数据提交给 `OrderController`，再由 `OrderService` 写入订单主表和预约设置表。

#### 第四步：订单列表和订单详情

我会打开：

- `orderList.html`
- `order_detail.html`

我会这样说：

> 用户预约成功以后，可以在订单列表里看到自己的预约记录。点进详情以后，可以进一步查看订单状态、取消预约、改期，或者跳转到报告相关页面。

#### 第五步：消息中心

我会打开：

- `message_center.html`

我会这样说：

> 消息中心用于承接预约成功、取消预约、报告更新等通知。这样用户不需要自己反复去翻页面，系统会主动把关键结果回推给他。

#### 第六步：报告列表、详情、PDF、趋势

我会依次打开：

- `health_report_list.html`
- `health_report_detail.html`
- `health_report_pdf.html`
- `health_report_trend.html`

我会这样说：

> 这部分体现的是体检后半段服务。用户不只是能看到一份报告，还能看详情、看 PDF、看趋势变化。也就是说，系统不是只把结果给出来，而是支持继续理解和使用报告。

#### 第七步：家属管理

我会打开：

- `family_manage.html`
- `family_report_list.html`

我会这样说：

> 这里体现的是用户服务扩展能力。系统不只面向本人，也支持用户维护家属信息，并进一步查看家属对应的报告。

#### 第八步：咨询和 AI

我会打开：

- `consult_center.html`
- `ai_assistant.html`

我会这样说：

> 如果用户对报告看不懂，可以继续发起咨询；如果希望先得到解释，也可以直接使用 AI 问答或 AI 随访建议。这说明系统从预约一直延续到报告解释和健康服务。

### 14.5 用户角色的完整口播稿

下面这段可以直接照着念：

> 现在我切换到普通用户视角。用户进入系统以后，首先看到的是首页导航。在这里可以进入套餐、预约、订单、报告、消息、家属、咨询和 AI 辅助模块。  
>  
> 如果我是第一次使用，我会先进入套餐列表查看有哪些体检套餐，再进入套餐详情确认内容，然后进入预约页面提交订单。预约成功以后，我可以在订单列表和订单详情里继续查看自己的预约状态。  
>  
> 如果因为时间变化无法到诊，我还可以在订单详情里取消预约或者改期。取消或改期以后，系统会在消息中心给我一条通知。  
>  
> 到体检完成以后，我可以在报告列表和报告详情里查看自己的健康结果，还可以在线预览 PDF，或者通过趋势页面看历史变化。  
>  
> 如果我不只想管理自己，还可以进入家属管理页维护家属信息，并查看家属的报告。若我对报告内容还有疑问，我既可以进入咨询中心，也可以使用 AI 辅助工作台先做初步理解。  
>  
> 所以从用户角度看，这个系统不是单点功能，而是一条完整的使用链路。

### 14.6 用户与系统的超详细会话：预约场景

用户：

> 我想先看看有哪些体检套餐适合我。

系统讲解时我会这样接：

> 这一步对应 `setmeal.html`，用户先浏览套餐列表；如果想看更详细内容，再进入 `setmeal_detail.html`。

用户：

> 我选好了套餐，接下来怎么预约？

系统讲解时我会这样接：

> 这一步进入 `orderInfo.html`。用户选择日期、地点、体检人等信息以后，页面会把数据提交到 `OrderController`，再由 `OrderService` 真正生成订单。

用户：

> 如果我预约完以后临时有事呢？

系统讲解时我会这样接：

> 用户进入 `order_detail.html` 后，可以触发取消预约或改期。后端不是只改一个字段，而是还会校验订单状态、回滚预约名额、写站内消息。

### 14.7 用户与系统的超详细会话：报告场景

用户：

> 我体检做完以后，怎么看报告？

系统讲解时我会这样接：

> 用户先进入 `health_report_list.html` 看自己的报告记录，再进入 `health_report_detail.html` 查看具体内容。  
> 如果想要更正式的文档，可以进入 `health_report_pdf.html` 在线预览 PDF。

用户：

> 我不是很看得懂这些指标，怎么办？

系统讲解时我会这样接：

> 有两种路径。第一种是进入咨询中心，等健康管理师进一步解释；第二种是先进入 `ai_assistant.html`，使用 AI 健康问答，把报告里最关心的问题提出来。

用户：

> 我想知道自己的指标是变好了还是变差了。

系统讲解时我会这样接：

> 这就对应 `health_report_trend.html`，系统会把历史报告中的关键指标趋势展示出来，帮助用户从单次报告转向连续观察。

### 14.8 用户与健康管理师的详细会话：报告出来以后

用户：

> 我已经看到报告了，但是我还是不确定我最该先做什么。

健康管理师：

> 您可以先不用看所有细节，我们先抓最重要的部分。  
> 从系统里的报告结果来看，当前最需要优先关注的是风险等级和异常指标数量。  
> 如果异常主要集中在血脂或血糖，那我们就先围绕饮食、运动和复查安排做调整。

用户：

> 那系统里能看到这些建议吗？

健康管理师：

> 可以。  
> 我在报告解读页和干预方案页补充的建议，后续会通过报告内容、消息提醒或者随访继续回到用户侧。  
> 同时如果需要，我还可以在系统里生成一份 AI 随访话术，方便用更规范的语言继续跟您沟通。

用户：

> 那我下次还需要重新预约复查吗？

健康管理师：

> 如果需要复查，后面还是通过用户端的预约功能来完成。  
> 也就是说，用户的预约闭环和健康管理闭环在这个系统里是打通的，不是两套分开的系统。

---

## 15. 健康管理师与用户会话的答辩价值

这一节很重要，因为很多老师并不是只看代码，他们更看重你是否理解“系统为什么这样设计”。

### 15.1 为什么要把会话写得这么详细

因为系统不是纯后台工具，它本质上是一个服务系统。  
既然是服务系统，就必须能讲清楚：

- 用户为什么要用它
- 健康管理师为什么要用它
- 两个角色之间的业务交互是怎么发生的

如果这部分说不清楚，老师很容易觉得系统只是“做了很多页面”。  
如果这部分能说清楚，老师会更容易认可你做的是“完整业务闭环”。

### 15.2 这一部分可以怎么收束

建议这样收束：

> 管理员负责把系统配置起来，健康管理师负责把报告变成健康服务，用户负责完成预约和后续使用。三者不是孤立的页面集合，而是通过订单、报告、消息、咨询和 AI 一路串起来的。  
>  
> 所以我这次讲解不只是告诉老师“系统有哪些功能”，而是把“角色怎么用、角色之间怎么交互、代码怎么承接这些交互”一起讲清楚。
