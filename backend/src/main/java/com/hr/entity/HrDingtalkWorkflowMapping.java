package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hr_dingtalk_workflow_mapping")
public class HrDingtalkWorkflowMapping {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String mappingName;
    private String businessType;
    private String dingtalkProcessCode;
    private String dingtalkAppType;
    private String dingtalkFormUuid;
    private String conditionRules;
    private String fieldMapping;
    private Integer priority;
    private Integer status;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
