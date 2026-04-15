package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("file_info")
public class FileInfo {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long folderId;
    private String fileName;
    private String fileExt;
    private Long fileSize;
    private String mimeType;
    private String storageBucket;
    private String storagePath;
    private String md5;
    private Integer version;
    private Long uploaderId;
    private String uploaderName;
    private Long deptId;
    private String deptName;
    private String oaProcessNo;
    private String oaProcessType;
    private String tagIds;
    private String description;
    private Integer downloadCount;
    private Integer viewCount;
    private Integer scope;
    private Integer status;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    private Integer deleted;

    @TableField(exist = false)
    private String folderName;
    @TableField(exist = false)
    private String fileSizeStr;
    @TableField(exist = false)
    private Boolean isOwner;
    @TableField(exist = false)
    private Boolean canView;
    @TableField(exist = false)
    private Boolean canDownload;
    @TableField(exist = false)
    private Boolean canEdit;
    @TableField(exist = false)
    private Boolean canDelete;
    @TableField(exist = false)
    private Boolean canShare;
    @TableField(exist = false)
    private Boolean canGrant;
    @TableField(exist = false)
    private Boolean isFavorite;
    @TableField(exist = false)
    private List<String> tagNames;
    @TableField(exist = false)
    private String previewUrl;
}
