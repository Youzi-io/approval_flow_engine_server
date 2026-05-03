package com.youzi.afe.engine.model;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class RejectTaskRequest {
    private Long taskId;
    private String operator;
    private String comment;
    private Long rejectToNodeId;
    private Map<String, Object> variables = new HashMap<>();
}
