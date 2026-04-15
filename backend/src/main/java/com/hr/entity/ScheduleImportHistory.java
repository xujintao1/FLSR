package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("schedule_import_history")
public class ScheduleImportHistory {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String batchNo;
    private String fileName;
    private Integer importCount;
    private String importIds;
    private String operator;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
