package com.youzi.afe.engine.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessDesignerDefinitionTest {
    @Test
    void supportsDesignerJsonContract() {
        ProcessDesignerDefinition definition = new ProcessDesignerDefinition();
        definition.setCode("leave_approval");
        definition.setName("请假审批");
        definition.setVersion(1);
        definition.setFormConfig(Map.of("formKey", "leave-form"));

        ProcessDesignerDefinition.DesignerNode node = new ProcessDesignerDefinition.DesignerNode();
        node.setNodeCode("manager_approval");
        node.setNodeType("approve");
        definition.setNodes(List.of(node));

        FormPermission permission = new FormPermission();
        permission.setNodeCode("manager_approval");
        permission.setVisibleFields(List.of("days", "reason"));
        definition.setFormPermissions(List.of(permission));

        assertThat(definition.getNodes()).hasSize(1);
        assertThat(definition.getFormPermissions().get(0).getVisibleFields()).contains("reason");
    }
}
