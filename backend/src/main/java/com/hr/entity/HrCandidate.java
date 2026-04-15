package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("hr_candidate")
public class HrCandidate {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String gender;
    private String phone;
    private String email;
    private String idCard;
    private LocalDate birthday;
    private String education;
    private String school;
    private String major;
    private Integer workYears;
    private String currentCompany;
    private String currentPosition;
    private String applyPosition;
    private Long applyDeptId;
    private Long projectId;  // 项目 ID（用户选择的项目）
    private String expectedSalary;
    private String source;
    private String referrer;
    private String resumeUrl;
    private String status;
    private Integer currentStep;
    private Long empId;
    private String remark;
    private String contractNo;  // 合同编号
    private LocalDate entryDate;  // 入职日期
    private LocalDate contractStartDate;  // 合同开始日期
    private LocalDate contractEndDate;  // 合同结束日期
    private LocalDate probationStartDate;  // 试用期开始日期
    private LocalDate probationEndDate;  // 试用期结束日期
    
    // 入职流程扩展字段
    private String staffType;  // 人员类型 (staff/manager)
    private LocalDate signDate;  // 签署日期
    private String contractType;  // 合同类型 (fixed/flexible)
    private Integer contractDuration;  // 合同期限（年）
    private Integer probationDuration;  // 试用期（月）
    private String socialInsurance;  // 社保缴纳方式
    private String salaryLevel;  // 薪酬级别
    private String address;  // 乙方通讯地址
    private String idCardAddress;  // 身份证地址
    private String workTask;  // 工作任务
    private Long positionId;  // 岗位ID
    private String entryAttachments;  // 入职附件JSON
    private String oaInstanceId;  // OA流程实例ID（UUID格式）
    private String oaApprovalStatus;  // OA审批状态 (pending/approved/rejected)
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    
    // 非数据库字段
    @TableField(exist = false)
    private String projectName;  // 项目名称（一级部门名称）
    @TableField(exist = false)
    private String deptName;
    @TableField(exist = false)
    private Long inviteId;
    @TableField(exist = false)
    private LocalDateTime interviewTime;
    @TableField(exist = false)
    private String interviewType;
    @TableField(exist = false)
    private String interviewAddress;
    @TableField(exist = false)
    private Long inviterId;
    @TableField(exist = false)
    private String inviterName;
    @TableField(exist = false)
    private String contactRemark;
    
    // 应聘登记表关联字段
    @TableField(exist = false)
    private HrApplicationForm applicationForm;
    
    // 背景调查相关字段
    @TableField(exist = false)
    private String bgResult;  // 背景调查结论
    @TableField(exist = false)
    private Boolean hasInterviewRecord;  // 是否有访谈记录内容
    
    // Offer相关字段
    @TableField(exist = false)
    private String offerBankName;  // 开户银行
    @TableField(exist = false)
    private String offerHandlerInfo;  // 办理人及电话
    @TableField(exist = false)
    private String offerHandleDate;  // 办理日期
}
