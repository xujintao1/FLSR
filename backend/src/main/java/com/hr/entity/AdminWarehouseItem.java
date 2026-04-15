package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("admin_warehouse_item")
public class AdminWarehouseItem {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String status;
    private String productName;
    private Integer stock;
    private String productCode;
    private String productSpec;
    private String category;
    private String unit;
    private BigDecimal price;
    private BigDecimal amount;
    private String image;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
