package com.healthboot.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 受控只读 Tool Calling 返回的结构化卡片 DTO（Dubbo 白名单包 com.healthboot.dto）：
 * 严格只执行只读查询（查近期可约号源 / 推荐体检套餐），所有写操作仅返回需要人工二次确认的跳转卡片，绝不越权写库。
 */
public class AiToolCardDto implements Serializable {
    private static final long serialVersionUID = 1L;

    private String toolName;
    private String title;
    private String summary;
    private boolean readOnly = true;
    private boolean requiresUserConfirmation;
    private String actionLabel;
    private String actionUrl;
    private List<Map<String, Object>> items = new ArrayList<>();
    private Map<String, Object> metadata = new LinkedHashMap<>();

    public String getToolName() {
        return toolName;
    }

    public void setToolName(String toolName) {
        this.toolName = toolName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public boolean isReadOnly() {
        return readOnly;
    }

    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
    }

    public boolean isRequiresUserConfirmation() {
        return requiresUserConfirmation;
    }

    public void setRequiresUserConfirmation(boolean requiresUserConfirmation) {
        this.requiresUserConfirmation = requiresUserConfirmation;
    }

    public String getActionLabel() {
        return actionLabel;
    }

    public void setActionLabel(String actionLabel) {
        this.actionLabel = actionLabel;
    }

    public String getActionUrl() {
        return actionUrl;
    }

    public void setActionUrl(String actionUrl) {
        this.actionUrl = actionUrl;
    }

    public List<Map<String, Object>> getItems() {
        return items;
    }

    public void setItems(List<Map<String, Object>> items) {
        this.items = items == null ? new ArrayList<>() : items;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata == null ? new LinkedHashMap<>() : metadata;
    }
}
