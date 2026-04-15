package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hr_workflow_todo")
public class HrWorkflowTodo {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long instanceId;
    private Long nodeId;
    private Long userId;
    private String status;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    private LocalDateTime handleTime;
    
    @TableField(exist = false)
    private String title;
    @TableField(exist = false)
    private String workflowName;
    @TableField(exist = false)
    private String applicantName;
    @TableField(exist = false)
    private String nodeName;
    @TableField(exist = false)
    private String instanceStatus;
    @TableField(exist = false)
    private LocalDateTime instanceCreateTime;
}
