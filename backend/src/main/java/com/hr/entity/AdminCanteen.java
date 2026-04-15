package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("admin_canteen")
public class AdminCanteen {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String canteenName;
    private String location;
    private String contactPerson;
    private String contactPhone;
    private Integer capacity;
    private String businessHours;
    private BigDecimal mealPrice;
    private String mealType;
    private String status;
    private String contractNo;
    private LocalDate contractStartDate;
    private LocalDate contractEndDate;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
