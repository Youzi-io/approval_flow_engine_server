package com.youzi.afe.engine.approver;

import com.youzi.afe.engine.support.JsonSupport;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessNode;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class FixedApproverResolver implements ApproverResolver {
    private final JsonSupport jsonSupport;

    public FixedApproverResolver(JsonSupport jsonSupport) {
        this.jsonSupport = jsonSupport;
    }

    @Override
    public String type() {
        return "fixed";
    }

    @Override
    public List<String> resolve(ProcessNode node, ProcessInstance instance, Map<String, Object> variables) {
        return jsonSupport.toStringList(node.getApproverValue());
    }
}
