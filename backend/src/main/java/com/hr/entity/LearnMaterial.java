package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("learn_material")
public class LearnMaterial {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private Long categoryId;
    private String fileType;
    private String fileUrl;
    private Long fileSize;
    private String description;
    private Integer downloadCount;
    private String uploader;
    private Integer status;
    private LocalDateTime createTime;
    
    @TableField(exist = false)
    private String categoryName;
}
