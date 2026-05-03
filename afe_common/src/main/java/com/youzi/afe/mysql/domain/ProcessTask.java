package com.youzi.afe.mysql.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@TableName(value = "process_task")
@Data
public class ProcessTask implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long instanceId;

    private Long nodeId;

    private String nodeName;

    private String taskType;

    private Long parentTaskId;

    private String assignee;

    private String assigneeList;

    private String status;

    private Date expireTime;

    private Date claimTime;

    private Date completeTime;

    private String comment;

    @Version
    private Integer version;
}
