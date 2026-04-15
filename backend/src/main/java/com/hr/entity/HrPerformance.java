package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("hr_performance")
public class HrPerformance {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long empId;
    private String period;
    private String position;
    private String taskList;
    private String taskPerson;
    private Long evaluatorId;
    private String evaluator;
    private BigDecimal totalScore;
    private String status;
    private LocalDate deadline;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String empName;
    @TableField(exist = false)
    private String empNo;
}
