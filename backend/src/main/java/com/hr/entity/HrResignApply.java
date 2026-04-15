package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("hr_resign_apply")
public class HrResignApply {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long candidateId;
    private String employeeName;
    private Long deptId;
    private String positionName;
    private LocalDate entryDate;
    private LocalDate applyDate;
    private LocalDate expectedLeaveDate;
    private String resignType;
    private String resignReason;
    private String handoverTo;
    private String handoverStatus;
    private String handoverItems;
    private String deptOpinion;
    private String hrOpinion;
    private String status;
    private Long workflowInstanceId;
    private LocalDate actualLeaveDate;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    
    @TableField(exist = false)
    private String deptName;
}
