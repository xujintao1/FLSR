package com.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("train_import_history")
public class TrainImportHistory {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String trainType;     // internal/external/trainee
    private String batchNo;
    private String fileName;
    private Integer importCount;
    private String importIds;
    private LocalDateTime createTime;
}
