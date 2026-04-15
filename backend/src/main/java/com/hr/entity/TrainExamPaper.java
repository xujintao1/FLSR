package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("train_exam_paper")
public class TrainExamPaper {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String paperName;
    private Long courseId;
    private Integer totalScore;
    private Integer passScore;
    private Integer duration;
    private Integer questionCount;
    private String examType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String courseName;
}
