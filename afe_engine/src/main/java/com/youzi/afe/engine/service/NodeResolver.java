package com.youzi.afe.engine.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.youzi.afe.engine.enums.NodeType;
import com.youzi.afe.engine.exception.ProcessEngineException;
import com.youzi.afe.engine.model.ProcessEdge;
import com.youzi.afe.engine.support.ConditionEvaluator;
import com.youzi.afe.engine.support.JsonSupport;
import com.youzi.afe.mysql.domain.ProcessNode;
import com.youzi.afe.mysql.mapper.ProcessNodeMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class NodeResolver {
    private static final TypeReference<List<ProcessEdge>> EDGE_LIST_TYPE = new TypeReference<>() {
    };

    private final ProcessNodeMapper nodeMapper;
    private final JsonSupport jsonSupport;
    private final ConditionEvaluator conditionEvaluator;

    public NodeResolver(ProcessNodeMapper nodeMapper, JsonSupport jsonSupport, ConditionEvaluator conditionEvaluator) {
        this.nodeMapper = nodeMapper;
        this.jsonSupport = jsonSupport;
        this.conditionEvaluator = conditionEvaluator;
    }

    public ProcessNode findStartNode(Long definitionId, Long configuredStartNodeId) {
        if (configuredStartNodeId != null) {
            ProcessNode node = nodeMapper.selectById(configuredStartNodeId);
            if (node != null) {
                return node;
            }
        }
        ProcessNode node = nodeMapper.selectOne(new LambdaQueryWrapper<ProcessNode>()
                .eq(ProcessNode::getDefinitionId, definitionId)
                .eq(ProcessNode::getNodeType, NodeType.START.value())
                .last("limit 1"));
        if (node == null) {
            throw new ProcessEngineException("Start node not found for definition: " + definitionId);
        }
        return node;
    }

    public List<ProcessNode> resolveNextNodes(ProcessNode currentNode, Map<String, Object> variables) {
        List<ProcessNode> nextNodes = new ArrayList<>();
        for (ProcessEdge edge : jsonSupport.toList(currentNode.getOutgoingEdges(), EDGE_LIST_TYPE)) {
            if (!conditionEvaluator.evaluate(edge.getCondition(), variables)) {
                continue;
            }
            Long targetId = edge.targetId();
            if (targetId == null) {
                throw new ProcessEngineException("Outgoing edge target is empty for node: " + currentNode.getId());
            }
            ProcessNode targetNode = nodeMapper.selectById(targetId);
            if (targetNode == null) {
                throw new ProcessEngineException("Target node not found: " + targetId);
            }
            if (NodeType.CONDITION.value().equals(targetNode.getNodeType())) {
                nextNodes.addAll(resolveNextNodes(targetNode, variables));
            } else if (!NodeType.END.value().equals(targetNode.getNodeType())) {
                nextNodes.add(targetNode);
            }
        }
        return nextNodes;
    }
}
