package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("file_share")
public class FileShare {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String token;
    private Integer targetType;
    private Long targetId;
    private String targetName;
    private Long sharerId;
    private String sharerName;
    private Integer shareType;
    private String password;
    private Integer allowView;
    private Integer allowDownload;
    private Integer allowUpload;
    private Integer maxAccess;
    private Integer accessCount;
    private LocalDateTime expireAt;
    private Integer status;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(exist = false)
    private Boolean hasPassword;
    @TableField(exist = false)
    private Boolean expired;
}
