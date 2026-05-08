package com.youzi.afe.mysql.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

@Component
public class ApprovalFlowMetaObjectHandler implements MetaObjectHandler {
    private final ApprovalFlowTenantProperties tenantProperties;

    public ApprovalFlowMetaObjectHandler(ApprovalFlowTenantProperties tenantProperties) {
        this.tenantProperties = tenantProperties;
    }

    @Override
    public void insertFill(MetaObject metaObject) {
        String tenantId = tenantProperties.currentTenantId();
        if (tenantId != null && metaObject.hasSetter("tenantId")) {
            strictInsertFill(metaObject, "tenantId", String.class, tenantId);
        }
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        // No common update-fill fields yet.
    }
}
