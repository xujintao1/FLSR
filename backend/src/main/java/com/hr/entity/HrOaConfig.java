package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hr_oa_config")
public class HrOaConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String oaName;
    private String oaCode;
    private String apiUrl;
    private String apiKey;
    private String apiSecret;
    private String callbackUrl;
    private Integer status;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
