package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("file_permission")
public class FilePermission {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer targetType;
    private Long targetId;
    private Integer granteeType;
    private Long granteeId;
    private String granteeName;
    private Long grantorId;
    private String grantorName;
    private Integer canView;
    private Integer canDownload;
    private Integer canUpload;
    private Integer canEdit;
    private Integer canDelete;
    private Integer canShare;
    private Integer canGrant;
    private Integer inherit;
    private LocalDateTime expireAt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    
    /** 当前用户是否可以管理此权限（非数据库字段） */
    @TableField(exist = false)
    private Boolean canManage;
    
    /** 是否是从父级继承的权限（非数据库字段） */
    @TableField(exist = false)
    private Boolean inherited;
    
    /** 继承来源文件夹名称（非数据库字段） */
    @TableField(exist = false)
    private String inheritedFrom;
}
