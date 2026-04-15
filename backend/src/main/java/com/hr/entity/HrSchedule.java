package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("hr_schedule")
public class HrSchedule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long empId;
    private LocalDate scheduleDate;
    private Long shiftId;
    private Integer isRest;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String empName;
    @TableField(exist = false)
    private String shiftName;
}
