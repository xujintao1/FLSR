package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hr_recruit_source")
public class HrRecruitSource {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String sourceName;
    private Integer sort;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
