package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hr_template")
public class HrTemplate {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private String stepCode;      // 步骤代码: invite, interview, background, offer, onboarding
    private String stepName;      // 步骤名称
    private String templateName;  // 模板文件名
    private String templatePath;  // 模板存储路径
    private String fileType;      // 文件类型: docx, xlsx
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
