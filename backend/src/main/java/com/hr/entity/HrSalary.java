package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("hr_salary")
public class HrSalary {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long empId;
    private String month;
    private BigDecimal baseSalary;
    private BigDecimal positionSalary;
    private BigDecimal performanceSalary;
    private BigDecimal overtimePay;
    private BigDecimal bonus;
    private BigDecimal allowance;
    private BigDecimal socialInsurance;
    private BigDecimal housingFund;
    private BigDecimal tax;
    private BigDecimal otherDeduction;
    private BigDecimal netSalary;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String empName;
    @TableField(exist = false)
    private String empNo;
    @TableField(exist = false)
    private String deptName;
}
