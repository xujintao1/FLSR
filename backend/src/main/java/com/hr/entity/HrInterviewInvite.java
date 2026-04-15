package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hr_interview_invite")
public class HrInterviewInvite {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long candidateId;
    private LocalDateTime interviewTime;
    private String interviewType;
    private String interviewAddress;
    private String interviewerIds;
    private Long inviterId;
    private String inviterName;  // 手输邀约人名称
    private String contactStatus;
    private LocalDateTime contactTime;
    private String contactRemark;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    
    // 非数据库字段
    @TableField(exist = false)
    private String candidateName;
    @TableField(exist = false)
    private String applyPosition;
    @TableField(exist = false)
    private Long applyDeptId;
    @TableField(exist = false)
    private String deptName;
    @TableField(exist = false)
    private String inviterNameDisplay;  // 用于列表显示
}
