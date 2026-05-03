package com.youzi.afe.mysql.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@TableName(value = "process_execution")
@Data
public class ProcessExecution implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long instanceId;

    private Long taskId;

    private String action;

    private String operator;

    private Long fromNodeId;

    private Long toNodeId;

    private String comment;

    private String variablesSnapshot;

    private Date createTime;
}
