package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("admin_vehicle")
public class AdminVehicle {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String plateNumber;
    private String vehicleType;
    private String brand;
    private String model;
    private String color;
    private Integer seats;
    private String engineNo;
    private String vin;
    private LocalDate purchaseDate;
    private BigDecimal purchasePrice;
    private String useDept;
    private String driver;
    private String driverPhone;
    private LocalDate insuranceExpireDate;
    private LocalDate inspectionExpireDate;
    private Integer mileage;
    private String status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
