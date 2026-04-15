package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("file_folder")
public class FileFolder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long parentId;
    private String name;
    private Long ownerId;
    private String ownerName;
    private Integer ownerType;
    private Long deptId;
    private String deptName;
    private String levelCode;
    private Integer sortNo;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    private Integer deleted;

    @TableField(exist = false)
    private List<FileFolder> children;
    @TableField(exist = false)
    private Integer fileCount;
    @TableField(exist = false)
    private Boolean canView;
    @TableField(exist = false)
    private Boolean canUpload;
    @TableField(exist = false)
    private Boolean canDelete;
    @TableField(exist = false)
    private Boolean canShare;
    @TableField(exist = false)
    private Boolean canGrant;
    @TableField(exist = false)
    private Boolean isFavorite;
}
