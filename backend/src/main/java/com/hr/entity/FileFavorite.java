package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("file_favorite")
public class FileFavorite {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Integer targetType;
    private Long targetId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
