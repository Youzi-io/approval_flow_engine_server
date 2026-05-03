package com.youzi.afe.engine.model;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class StartProcessRequest {
    private String definitionCode;
    private String businessType;
    private String businessId;
    private String initiator;
    private Map<String, Object> variables = new HashMap<>();
}
