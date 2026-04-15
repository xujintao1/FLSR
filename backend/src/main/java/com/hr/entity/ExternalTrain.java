package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("train_external")
public class ExternalTrain {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String projectName;  // 项目名称
    private String deptName;     // 部门
    private String trainName;    // 培训名称
    private LocalDate trainDate; // 培训日期
    private String trainOrg;     // 培训机构
    private Integer trainDays;   // 培训天数
    private BigDecimal cost;     // 费用（元）
    private String status;       // 状态
    private String remark;       // 备注
    private String attachments;  // 附件
    private LocalDateTime createTime;
}
