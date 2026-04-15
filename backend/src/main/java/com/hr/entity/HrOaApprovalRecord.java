package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hr_oa_approval_record")
public class HrOaApprovalRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long syncId;
    private Long instanceId;
    private String oaNodeId;
    private String oaNodeName;
    private String approverId;
    private String approverName;
    private String approverDept;
    private String action;
    private String comment;
    private LocalDateTime approveTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
