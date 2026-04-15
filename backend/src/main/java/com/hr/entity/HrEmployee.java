package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("hr_employee")
public class HrEmployee {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String empNo;
    private String name;
    private String gender;
    private String idCard;
    private LocalDate birthday;
    private String ethnicity;           // 民族
    private String idCardAddress;       // 身份证地址
    private LocalDate idCardExpiry;     // 证件有效期
    private String idCardFront;         // 身份证正面图片
    private String idCardBack;          // 身份证反面图片
    private String phone;
    private String email;
    private String address;
    private String maritalStatus;       // 婚姻状况
    private Long deptId;
    private Long projectId;
    private String position;
    private String workLocation;        // 办公地点
    private LocalDate entryDate;
    private LocalDate regularDate;
    private LocalDate leaveDate;
    private LocalDate contractStart;
    private LocalDate contractEnd;
    private String education;
    private String school;
    private String major;
    private String emergencyContact;
    private String emergencyPhone;
    private String emergencyRelation;   // 与紧急联系人关系
    private String status;
    private Long userId;
    private String avatar;
    
    // 从应聘登记表同步的字段
    private String height;              // 身高
    private String weight;              // 体重
    private String politicalStatus;     // 政治面貌
    private String nativePlace;         // 籍贯
    private String educationHistory;    // 教育经历(JSON)
    private String workHistory;         // 工作经历(JSON)
    private String familyMembers;       // 家庭成员(JSON)
    private String foreignLanguage;     // 外语水平
    private String computerSkills;      // 电脑技能
    private String hasRelativeInCompany;// 是否有亲属在公司
    private String relativeName;        // 亲属姓名
    private String relativePosition;    // 亲属职位
    private String hasInfectiousDisease;// 是否有传染病
    private String hasMajorIllness;     // 是否有重大疾病
    private String canOvertime;         // 能否加班
    private String canBusinessTrip;     // 能否出差
    private String canRelocate;         // 能否调岗
    
    // 薪酬设置
    private java.math.BigDecimal baseSalary;        // 基本工资
    private java.math.BigDecimal positionSalary;    // 岗位工资
    private java.math.BigDecimal performanceSalary; // 绩效工资
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String deptName;
    
    @TableField(exist = false)
    private String projectName;
    
    @TableField(exist = false)
    private Integer age;  // 年龄（自动计算）
    
    // 根据生日计算年龄
    public Integer getAge() {
        if (birthday == null) return null;
        return LocalDate.now().getYear() - birthday.getYear();
    }
}
