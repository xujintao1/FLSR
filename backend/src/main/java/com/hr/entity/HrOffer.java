package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("hr_offer")
public class HrOffer {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long candidateId;
    private Long projectId;
    private Long deptId;
    private String positionName;
    private String bankName;
    private String handlerInfo;  // 办理人及电话(格式: 姓名/电话)
    private String handlerName;  // 保留兼容
    private String handlerPhone; // 保留兼容
    private String handleDate;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
