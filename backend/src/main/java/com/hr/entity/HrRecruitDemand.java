package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("hr_recruit_demand")
public class HrRecruitDemand {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private Long deptId;
    private Long projectId;
    private String positionName;
    private Integer headCount;
    private String urgency;
    private String education;
    private String workYears;
    private BigDecimal salaryMin;
    private BigDecimal salaryMax;
    private String jobDesc;
    private String requirements;
    private Long applicantId;
    private String status;
    private Long workflowInstanceId;
    private LocalDateTime approvedTime;
    private LocalDate deadline;
    private Integer hiredCount;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    
    @TableField(exist = false)
    private String deptName;
    @TableField(exist = false)
    private String projectName;
    @TableField(exist = false)
    private String applicantName;
}
