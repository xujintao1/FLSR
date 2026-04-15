package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hr_workflow_instance")
public class SysWorkflowInstance {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long workflowDefId;
    private String title;
    private Long applicantId;
    private Long targetEmpId;
    private Long businessId;
    private String businessType;
    private String status;
    private Long currentNodeId;
    private String formData;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    
    @TableField(exist = false)
    private String workflowName;
    @TableField(exist = false)
    private String workflowType;
    @TableField(exist = false)
    private String applicantName;
    @TableField(exist = false)
    private String applicantNo;
    @TableField(exist = false)
    private String deptName;
    @TableField(exist = false)
    private String currentNodeName;
}
