package com.youzi.afe.engine.approver;

import com.youzi.afe.engine.exception.ProcessEngineException;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessNode;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class SelfChooseApproverResolver implements ApproverResolver {
    @Override
    public String type() {
        return "self_choose";
    }

    @Override
    public List<String> resolve(ProcessNode node, ProcessInstance instance, Map<String, Object> variables) {
        Object configured = variables.get(node.getNodeCode() + "_approvers");
        if (configured == null) {
            configured = variables.get("approvers");
        }
        if (configured instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        if (configured instanceof String approver && !approver.isBlank()) {
            return List.of(approver);
        }
        throw new ProcessEngineException("No self-chosen approver found for node: " + node.getNodeCode());
    }
}
