package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("admin_fixed_asset")
public class FixedAsset {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String assetCategory;
    private String assetNo;
    private String assetName;
    private String assetModel;
    private String unit;
    private Integer assetQuantity;
    private Integer actualQuantity;
    private String useDept;
    private String location;
    private String userName;
    private String userSignature;
    private String qrCode;
    private String status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
