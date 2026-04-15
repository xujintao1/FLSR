package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.entity.SealApplication;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SealApplicationMapper extends BaseMapper<SealApplication> {
    
    /**
     * 分页查询用印申请（关联印章信息）
     */
    @Select("""
        SELECT a.*, s.seal_name, s.seal_type
        FROM seal_application a
        LEFT JOIN seal_info s ON a.seal_id = s.id
        WHERE 1=1
        ${ew.customSqlSegment}
        ORDER BY a.create_time DESC
    """)
    IPage<SealApplication> selectPageWithSeal(Page<SealApplication> page, @Param("ew") Object wrapper);
}
