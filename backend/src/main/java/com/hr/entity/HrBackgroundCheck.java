package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("hr_background_check")
public class HrBackgroundCheck {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long candidateId;
    private String educationFile;
    private String educationFileName;
    private String educationStatus;
    private String educationRemark;
    private String backgroundFile;
    private String backgroundFileName;
    private String backgroundStatus;
    private String backgroundRemark;
    private String result;
    private String educationCheck;
    private String businessLevel;
    private String teamwork;
    private String personality;
    private String violations;
    private String contacts;
    private String interviewRecords;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
