package com.youzi.afe.engine.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@Schema(description = "节点表单权限配置")
public class FormPermission {
    @Schema(description = "节点编码", example = "manager_approval")
    private String nodeCode;

    @Schema(description = "可见字段列表", example = "[\"amount\",\"reason\"]")
    private List<String> visibleFields = new ArrayList<>();

    @Schema(description = "可编辑字段列表", example = "[\"comment\"]")
    private List<String> editableFields = new ArrayList<>();

    @Schema(description = "必填字段列表", example = "[\"comment\"]")
    private List<String> requiredFields = new ArrayList<>();
}
