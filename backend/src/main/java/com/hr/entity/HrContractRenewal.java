package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("hr_contract_renewal")
public class HrContractRenewal {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long candidateId;
    private String employeeName;
    private Long deptId;
    private String positionName;
    private LocalDate currentContractStart;
    private LocalDate currentContractEnd;
    private LocalDate newContractStart;
    private LocalDate newContractEnd;
    private Integer contractYears;
    private String salaryAdjustment;
    private String deptOpinion;
    private String hrOpinion;
    private String status;
    private Long workflowInstanceId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    
    @TableField(exist = false)
    private String deptName;
}
