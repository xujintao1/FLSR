package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hr.entity.FileTag;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface FileTagMapper extends BaseMapper<FileTag> {

    @Select("SELECT * FROM file_tag ORDER BY use_count DESC, created_at DESC")
    List<FileTag> selectAll();

    @Update("UPDATE file_tag SET use_count = use_count + 1 WHERE id = #{id}")
    void incrementUseCount(Long id);
}
