package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("file_tag")
public class FileTag {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String color;
    private Long creatorId;
    private Integer useCount;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
