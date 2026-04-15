package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 答卷记录实体类
 */
@Data
@TableName("satisfaction_response")
public class SatisfactionResponse {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long surveyId;
    private Long employeeId;
    private String employeeName;
    private Long deptId;
    private String deptName;
    private LocalDateTime submitTime;
    
    // 非数据库字段
    @TableField(exist = false)
    private List<SatisfactionAnswer> answers;
}
