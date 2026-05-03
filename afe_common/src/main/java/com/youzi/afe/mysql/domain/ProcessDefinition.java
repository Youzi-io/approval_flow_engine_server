package com.youzi.afe.mysql.domain;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@TableName(value = "process_definition")
@Data
public class ProcessDefinition implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private String code;

    private String name;

    private Integer version;

    private Integer status;

    private String formConfig;

    private Long startNodeId;

    @TableField(fill = FieldFill.INSERT)
    private Date createdAt;

    private Date publishedAt;

}
