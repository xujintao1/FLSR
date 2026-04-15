package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("hr_regular_apply")
public class HrRegularApply {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long candidateId;
    private String employeeName;
    private Long deptId;
    private String positionName;
    private LocalDate entryDate;
    private LocalDate probationEndDate;
    private LocalDate applyDate;
    private String selfEvaluation;
    private String workSummary;
    private String achievements;
    private String improvements;
    private String deptOpinion;
    private String hrOpinion;
    private String status;
    private Long workflowInstanceId;
    private LocalDate actualRegularDate;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    
    @TableField(exist = false)
    private String deptName;
}
