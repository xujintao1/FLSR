package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("file_version")
public class FileVersion {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long fileId;
    private Integer version;
    private String fileName;
    private Long fileSize;
    private String storageBucket;
    private String storagePath;
    private String md5;
    private Long uploaderId;
    private String uploaderName;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(exist = false)
    private String fileSizeStr;
}
