package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hr_dingtalk_instance")
public class HrDingtalkInstance {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long localInstanceId;
    private String businessType;
    private Long businessId;
    private String dingtalkProcessInstanceId;
    private String dingtalkProcessCode;
    private String applicantUserId;
    private String applicantName;
    private String title;
    private String status;
    private String result;
    private String formData;
    private String callbackData;
    private String syncStatus;
    private String syncMessage;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    private LocalDateTime finishTime;
}
