package com.youzi.afe.engine.approver;

import com.youzi.afe.engine.exception.ProcessEngineException;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessNode;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class SuperiorApproverResolver implements ApproverResolver {
    @Override
    public String type() {
        return "superior";
    }

    @Override
    public List<String> resolve(ProcessNode node, ProcessInstance instance, Map<String, Object> variables) {
        Object superior = variables.get(instance.getInitiator() + "_superior");
        if (superior == null) {
            superior = variables.get("superior");
        }
        if (superior instanceof List<?> list && !list.isEmpty()) {
            return list.stream().map(String::valueOf).toList();
        }
        if (superior instanceof String userId && !userId.isBlank()) {
            return List.of(userId);
        }
        throw new ProcessEngineException("No superior approver found for initiator: " + instance.getInitiator());
    }
}
