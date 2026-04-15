package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 印章信息实体
 */
@Data
@TableName("seal_info")
public class SealInfo {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /** 印章名称 */
    private String sealName;
    
    /** 印章类型（公章、财务章、合同章等） */
    private String sealType;
    
    /** 所属公司 */
    private String company;
    
    /** 保管人 */
    private String keeper;
    
    /** 保管人电话 */
    private String keeperPhone;
    
    /** 存放位置 */
    private String location;
    
    /** 状态（1-正常 0-停用） */
    private Integer status;
    
    /** 备注 */
    private String remark;
    
    /** 导入批次ID */
    private Long importBatchId;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
