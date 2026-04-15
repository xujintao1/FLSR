package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 答题明细实体类
 */
@Data
@TableName("satisfaction_answer")
public class SatisfactionAnswer {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long responseId;
    private Long questionId;
    private String answerValue;
}
