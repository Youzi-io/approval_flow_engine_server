package com.youzi.afe.mysql.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@TableName(value = "process_instance")
@Data
public class ProcessInstance implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long definitionId;

    private String definitionCode;

    private String businessType;

    private String businessId;

    private String initiator;

    private String status;

    private String currentNodeIds;

    private String variables;

    private Date startTime;

    private Date endTime;
}
