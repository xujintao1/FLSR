package com.hr.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("train_course")
public class TrainCourse {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String courseName;
    private Long categoryId;
    private String coverUrl;
    private String description;
    private Long teacherId;
    private Integer duration;
    private Integer credit;
    private Integer isRequired;
    private Integer status;
    private Integer viewCount;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String categoryName;
    @TableField(exist = false)
    private String teacherName;
}
