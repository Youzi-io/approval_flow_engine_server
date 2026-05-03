package com.youzi.afe.engine.model;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class CompleteTaskRequest {
    private Long taskId;
    private String operator;
    private String comment;
    private Map<String, Object> variables = new HashMap<>();
}
