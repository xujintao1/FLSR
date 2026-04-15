package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hr_dingtalk_approval_record")
public class HrDingtalkApprovalRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long instanceId;
    private String dingtalkTaskId;
    private String activityId;
    private String activityName;
    private String approverUserId;
    private String approverName;
    private String taskStatus;
    private String taskResult;
    private String remark;
    private LocalDateTime operateTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
