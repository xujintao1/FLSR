package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@TableName("hr_shift")
public class HrShift {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private String shiftName;
    
    @TableField(exist = false)
    private String projectName;
    private String shiftCode;
    private String shiftColor;
    /** 上午上班时间 */
    private LocalTime startTime1;
    /** 上午下班时间 */
    private LocalTime endTime1;
    /** 下午上班时间 */
    private LocalTime startTime2;
    /** 下午下班时间 */
    private LocalTime endTime2;
    private Integer lateMinutes;
    private Integer earlyMinutes;
    private BigDecimal workHours;
    private Integer status;
    private Integer sortOrder;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
