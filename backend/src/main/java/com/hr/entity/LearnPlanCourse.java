package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("learn_plan_course")
public class LearnPlanCourse {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long planId;
    private Long courseId;
    private Integer isRequired;
    private Integer sortOrder;
}
