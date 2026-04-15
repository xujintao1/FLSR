package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hr_handler")
public class HrHandler {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String handlerInfo; // 格式: 姓名/电话
    private Integer sort;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
