package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hr_talent_pool")
public class HrTalentPool {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long candidateId;
    private String name;
    private String phone;
    private String email;
    private String gender;
    private Integer age;
    private String education;
    private String major;
    private Integer workYears;
    private String expectedPosition;
    private String expectedSalary;
    private String currentCompany;
    private String currentPosition;
    private String skills;
    private String source;
    private String resumeFile;
    private String remark;
    private String status;
    private LocalDateTime lastContactTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
