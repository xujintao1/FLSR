package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hr.entity.FileShare;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface FileShareMapper extends BaseMapper<FileShare> {

    @Select("SELECT * FROM file_share WHERE token = #{token} AND status = 1")
    FileShare selectByToken(String token);

    @Select("SELECT * FROM file_share WHERE sharer_id = #{sharerId} AND status = 1 ORDER BY created_at DESC")
    List<FileShare> selectBySharerId(Long sharerId);

    @Update("UPDATE file_share SET access_count = access_count + 1 WHERE id = #{id}")
    void incrementAccessCount(Long id);
}
