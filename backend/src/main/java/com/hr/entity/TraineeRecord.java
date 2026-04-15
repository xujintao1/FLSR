package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("train_trainee")
public class TraineeRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String commMonth;        // 沟通月份（格式：2025-12）
    private String traineeName;      // 管培生姓名
    private String mentorName;       // 导师姓名
    private String communicationPlan; // 沟通计划（JSON格式：[{task, result, feedback}]）
    private String remark;           // 备注
    private LocalDateTime createTime;
}
