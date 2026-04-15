package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_workflow_form_field")
public class SysWorkflowFormField {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long workflowId;
    private String fieldName;
    private String fieldKey;
    private String fieldType;
    private String placeholder;
    private String defaultValue;
    private String options;
    private Integer isRequired;
    private String validationRules;
    private Integer sortOrder;
    private Integer colSpan;
    private Integer status;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
