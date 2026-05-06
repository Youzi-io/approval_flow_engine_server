package com.youzi.afe.engine.approver;

import com.youzi.afe.engine.exception.ProcessEngineException;
import com.youzi.afe.engine.support.JsonSupport;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessNode;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class RoleApproverResolver implements ApproverResolver {
    private final JsonSupport jsonSupport;

    public RoleApproverResolver(JsonSupport jsonSupport) {
        this.jsonSupport = jsonSupport;
    }

    @Override
    public String type() {
        return "role";
    }

    @Override
    public List<String> resolve(ProcessNode node, ProcessInstance instance, Map<String, Object> variables) {
        Map<String, Object> config = jsonSupport.toMap(node.getApproverValue());
        Object users = config.get("users");
        if (users instanceof List<?> list && !list.isEmpty()) {
            return list.stream().map(String::valueOf).toList();
        }
        Object roleKey = config.getOrDefault("roleId", config.get("roleCode"));
        Object variableUsers = roleKey == null ? null : variables.get("role_" + roleKey + "_users");
        if (variableUsers instanceof List<?> list && !list.isEmpty()) {
            return list.stream().map(String::valueOf).toList();
        }
        throw new ProcessEngineException("No role approver found for node: " + node.getNodeCode());
    }
}
