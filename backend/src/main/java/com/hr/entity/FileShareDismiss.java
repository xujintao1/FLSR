package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("file_share_dismiss")
public class FileShareDismiss {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Integer targetType; // 1=file, 2=folder
    private Long targetId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
