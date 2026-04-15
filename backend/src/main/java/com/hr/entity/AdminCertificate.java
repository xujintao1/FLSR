package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("admin_certificate")
public class AdminCertificate {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String companyName;
    private String registeredAddress;
    private Integer isLegalEntity;
    private String legalRepresentative;
    private String registeredCapital;
    private String businessPeriod;
    private LocalDate establishDate;
    private LocalDate licenseDate;
    private String creditCode;
    private String businessScope;
    private String shareholders;
    private String directors;
    private String supervisors;
    private String managers;
    private String responsiblePerson;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
