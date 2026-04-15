package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("file_permission_exclude")
public class FilePermissionExclude {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer targetType;
    private Long targetId;
    private Integer granteeType;
    private Long granteeId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
