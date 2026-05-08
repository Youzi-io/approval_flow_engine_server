package com.youzi.afe.mysql.config;

import com.youzi.afe.engine.context.ApprovalFlowContext;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "afe.tenant")
public class ApprovalFlowTenantProperties {
    private boolean enabled = true;
    private boolean required = false;
    private String defaultTenantId = "default";
    private String headerName = "X-Afe-Tenant-Id";
    private String operatorHeaderName = "X-Afe-Operator";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public String getDefaultTenantId() {
        return defaultTenantId;
    }

    public void setDefaultTenantId(String defaultTenantId) {
        this.defaultTenantId = defaultTenantId;
    }

    public String getHeaderName() {
        return headerName;
    }

    public void setHeaderName(String headerName) {
        this.headerName = headerName;
    }

    public String getOperatorHeaderName() {
        return operatorHeaderName;
    }

    public void setOperatorHeaderName(String operatorHeaderName) {
        this.operatorHeaderName = operatorHeaderName;
    }

    public String currentTenantId() {
        if (!enabled) {
            return null;
        }
        String tenantId = ApprovalFlowContext.getTenantId();
        if (hasText(tenantId)) {
            return tenantId;
        }
        if (hasText(defaultTenantId)) {
            return defaultTenantId.trim();
        }
        if (required) {
            throw new IllegalStateException("Approval flow tenant id is required");
        }
        return null;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
