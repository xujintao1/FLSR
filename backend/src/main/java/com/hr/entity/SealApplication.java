package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用印申请实体
 */
@Data
@TableName("seal_application")
public class SealApplication {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /** 申请编号 */
    private String applicationNo;
    
    /** 印章ID */
    private Long sealId;
    
    /** 申请人ID */
    private Long applicantId;
    
    /** 申请人姓名 */
    private String applicantName;
    
    /** 申请部门 */
    private String deptName;
    
    /** 申请事由 */
    private String applyReason;
    
    /** 文件类型 */
    private String documentType;
    
    /** 文件名称 */
    private String documentName;
    
    /** 用印份数 */
    private Integer useCount;
    
    /** 计划用印日期 */
    private LocalDate useDate;
    
    /** 状态（0-待审批 1-审批中 2-已通过 3-已拒绝 4-已用印） */
    private Integer status;
    
    /** OA流程实例ID */
    private String oaProcessId;
    
    /** 审批完成时间 */
    private LocalDateTime approveTime;
    
    /** 实际用印时间 */
    private LocalDateTime useTime;
    
    /** 备注 */
    private String remark;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    
    /** 印章名称（非数据库字段） */
    @TableField(exist = false)
    private String sealName;
    
    /** 印章类型（非数据库字段） */
    @TableField(exist = false)
    private String sealType;
}
