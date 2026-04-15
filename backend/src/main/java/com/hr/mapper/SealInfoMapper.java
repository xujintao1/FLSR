package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hr.entity.SealInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface SealInfoMapper extends BaseMapper<SealInfo> {
    
    @Select("SELECT import_batch_id as id, " +
            "CONCAT('批次导入 ', DATE_FORMAT(FROM_UNIXTIME(import_batch_id/1000), '%Y-%m-%d %H:%i:%s')) as fileName, " +
            "COUNT(*) as importCount, " +
            "DATE_FORMAT(MIN(create_time), '%Y-%m-%d %H:%i:%s') as createTime " +
            "FROM seal_info WHERE import_batch_id IS NOT NULL " +
            "GROUP BY import_batch_id ORDER BY import_batch_id DESC LIMIT 20")
    List<Map<String, Object>> getImportHistory();
}
