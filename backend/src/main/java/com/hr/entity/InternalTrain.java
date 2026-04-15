package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("train_internal")
public class InternalTrain {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String projectName;      // 项目
    private String deptName;         // 部门
    private LocalDate trainDate;     // 培训时间
    private String trainName;        // 培训名称
    private String teachMethod;      // 授课方式（课堂授课、线上会议）
    private String outline;          // 培训内容大纲
    private String trainer;          // 培训讲师
    private String participantScope; // 参训人员范围
    private String remark;           // 备注
    private String attachments;      // 附件（JSON格式存储多个附件）
    private LocalDateTime createTime;
}
