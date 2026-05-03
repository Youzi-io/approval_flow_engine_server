package com.youzi.afe.mysql.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

@TableName(value = "process_node")
@Data
public class ProcessNode implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long definitionId;

    private String nodeCode;

    private String nodeName;

    private String nodeType;

    private String approverType;

    private String approverValue;

    private String multiInstance;

    private String conditionExpression;

    private String outgoingEdges;

    private Integer timeLimit;

    private Integer sort;
}
