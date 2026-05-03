package com.youzi.afe.engine.approver;

import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessNode;

import java.util.List;
import java.util.Map;

public interface ApproverResolver {
    String type();

    List<String> resolve(ProcessNode node, ProcessInstance instance, Map<String, Object> variables);
}
