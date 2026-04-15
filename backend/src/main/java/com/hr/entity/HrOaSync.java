package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hr_oa_sync")
public class HrOaSync {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long instanceId;
    private String oaCode;
    private String oaInstanceId;
    private String oaFlowCode;
    private String syncStatus;
    private String oaStatus;
    private LocalDateTime lastSyncTime;
    private String syncMessage;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    
    // 关联字段
    @TableField(exist = false)
    private String workflowName;
    @TableField(exist = false)
    private String title;
    @TableField(exist = false)
    private String applicantName;
    @TableField(exist = false)
    private String localStatus;
}
