package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_workflow_node")
public class SysWorkflowNode {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long workflowId;
    private String nodeName;
    private String nodeType;
    private String approverType;
    private String approverIds;
    private String approverNames;
    private Integer sortOrder;
    private Integer isRequired;
    private Integer timeoutHours;
    private Integer status;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
