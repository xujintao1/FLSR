package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hr_performance_config")
public class HrPerformanceConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long empId;
    private Long evaluatorId;
    private Integer enabled;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String empName;
    @TableField(exist = false)
    private String empNo;
    @TableField(exist = false)
    private String evaluatorName;
}
