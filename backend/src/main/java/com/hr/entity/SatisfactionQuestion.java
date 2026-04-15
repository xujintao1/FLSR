package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 调查题目实体类
 */
@Data
@TableName("satisfaction_question")
public class SatisfactionQuestion {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long surveyId;
    private String questionText;
    
    /**
     * 题目类型: radio-单选, checkbox-多选, rating-评分, text-文本
     */
    private String questionType;
    
    /**
     * 选项列表(JSON数组)
     */
    private String options;
    
    /**
     * 是否必填: 0-否, 1-是
     */
    private Integer isRequired;
    
    private Integer sortOrder;
    private LocalDateTime createTime;
}
