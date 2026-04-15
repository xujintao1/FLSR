package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * OA流程映射配置实体
 * 配置人力系统流程类型与OA系统流程标识的对应关系
 */
@Data
@TableName("hr_oa_workflow_mapping")
public class HrOaWorkflowMapping {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /**
     * 人力系统流程类型（如：entry, resign, regular）
     */
    private String hrWorkflowType;
    
    /**
     * 人力系统流程名称
     */
    private String hrWorkflowName;
    
    /**
     * OA系统流程标识
     */
    private String oaProcessKey;
    
    /**
     * OA系统流程名称
     */
    private String oaProcessName;
    
    /**
     * 字段映射JSON（人力字段->OA字段）
     */
    private String fieldMapping;
    
    /**
     * 状态：0禁用 1启用
     */
    private Integer status;
    
    /**
     * 备注
     */
    private String remark;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
