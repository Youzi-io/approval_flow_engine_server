package com.youzi.afe.engine.model;

import lombok.Data;

@Data
public class ProcessEdge {
    private Long nodeId;
    private Long targetNodeId;
    private String condition;

    public Long targetId() {
        return targetNodeId != null ? targetNodeId : nodeId;
    }
}
