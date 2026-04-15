package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 应聘登记表实体类
 * 用于候选人扫码填写个人信息
 */
@Data
@TableName("hr_application_form")
public class HrApplicationForm {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    // 关联候选人ID（可选，扫码填写时可能还没有候选人记录）
    private Long candidateId;
    
    // 基本信息
    private String name;                // 姓名
    private String gender;              // 性别
    private String birthDate;           // 出生年月
    private String maritalStatus;       // 婚姻状况
    private String ethnicity;           // 民族
    private String education;           // 最高学历
    private String major;               // 专业
    private String height;              // 身高(cm)
    private String weight;              // 体重(kg)
    private String politicalStatus;     // 政治面貌
    private String nativePlace;         // 籍贯
    private String phone;               // 联系电话
    private String idCard;              // 身份证号码
    private String domicile;            // 户口所在地
    private String currentAddress;      // 现住地址
    
    // 紧急联系人
    private String emergencyContact;        // 紧急联系人
    private String emergencyRelation;       // 与联系人关系
    private String emergencyPhone;          // 紧急联系人联系方式
    
    // 教育经历（JSON格式存储）
    private String educationHistory;
    
    // 工作经历（JSON格式存储）
    private String workHistory;
    
    // 家庭关系（JSON格式存储）
    private String familyMembers;
    
    // 技能信息
    private String foreignLanguage;     // 外语水平：熟练/一般/不会
    private String computerSkills;      // 电脑软件：Word/Excel/PPT/AutoCAD
    
    // 其他信息
    private String hasRelativeInCompany;    // 是否有亲属在我们公司任职：无/有
    private String relativeName;            // 亲属姓名
    private String relativePosition;        // 亲属任职
    private String hasInfectiousDisease;    // 是否有传染病：有/没有
    private String hasMajorIllness;         // 最近两年是否有重大疾病：有/没有
    private String canOvertime;             // 能否接受加班：能/不能
    private String canBusinessTrip;         // 能否接受出差：能/不能
    private String canRelocate;             // 能否接受调岗：能/不能
    private String expectedSalary;          // 期望薪资
    private String expectedStartDate;       // 预计到岗时间
    
    // 应聘职位
    private String applyPosition;
    
    // 本人承诺签名
    private String signature;           // 签名（可以是图片URL或base64）
    private String signDate;            // 签名日期
    
    // 状态
    private String status;              // pending-待处理, processed-已处理
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
