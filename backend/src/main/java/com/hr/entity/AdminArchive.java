package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("admin_archive")
public class AdminArchive {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String securityLevel;
    private String volumeNo;
    private String serialNo;
    private String archiveNo;
    private String title;
    private String responsible;
    private String archiveName;
    private String archiveType;
    private String department;
    private String keeper;
    private String location;
    private String status;
    private LocalDateTime archiveDate;
    private LocalDateTime expiryDate;
    private Integer pageCount;
    private String fileUrl;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
