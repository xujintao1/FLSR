package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 满意度调查实体类
 */
@Data
@TableName("satisfaction_survey")
public class SatisfactionSurvey {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private String title;
    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
    
    /**
     * 状态: 0-草稿, 1-进行中, 2-已结束
     */
    private Integer status;
    
    /**
     * 是否匿名: 0-否, 1-是
     */
    private Integer isAnonymous;
    
    /**
     * 调查对象类型: all-全员, dept-部门, custom-自定义
     */
    private String targetType;
    
    /**
     * 调查对象ID列表(JSON数组)
     */
    private String targetIds;
    
    /**
     * 关联的OA流程标识（如 PROC-N7Z1J6915670RZYT1RWMZNJ8CSQUZB）
     */
    private String oaProcessKey;
    
    private Long creatorId;
    private String creatorName;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    
    // 非数据库字段
    @TableField(exist = false)
    private List<SatisfactionQuestion> questions;
    
    @TableField(exist = false)
    private Integer responseCount;
    
    @TableField(exist = false)
    private Integer targetCount;
}
