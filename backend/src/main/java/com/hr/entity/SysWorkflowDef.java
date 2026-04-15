package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("hr_workflow_def")
public class SysWorkflowDef {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String workflowName;
    private String workflowCode;
    private String workflowType;
    private String businessType;
    private String description;
    private Integer version;
    private Integer status;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    
    @TableField(exist = false)
    private List<SysWorkflowNode> nodes;
}
