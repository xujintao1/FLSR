package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("hr_interview")
public class HrInterview {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long candidateId;
    private String hrReview;
    private String hrReviewSign;
    private String deptEvaluation;
    private String deptInterviewerSign;
    private String hrEvaluation;
    private String hrInterviewerSign;
    private String leaderOpinion;
    private String leaderSign;
    private String vicePresidentOpinion;
    private String vicePresidentSign;
    private String hirePosition;
    private String entryDate;
    private Integer probationMonths;
    private String probationStart;
    private String probationEnd;
    private String approverList;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
