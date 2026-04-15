package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_position")
public class SysPosition {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String positionName;
    private String positionCode;
    private Long projectId;
    private Long deptId;
    private String positionLevel;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    
    @TableField(exist = false)
    private String projectName;
    @TableField(exist = false)
    private String deptName;
}
