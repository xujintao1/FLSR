package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hr.entity.FileVersion;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface FileVersionMapper extends BaseMapper<FileVersion> {

    @Select("SELECT * FROM file_version WHERE file_id = #{fileId} ORDER BY version DESC")
    List<FileVersion> selectByFileId(Long fileId);

    @Select("SELECT * FROM file_version WHERE file_id = #{fileId} AND version = #{version}")
    FileVersion selectByFileIdAndVersion(@Param("fileId") Long fileId, @Param("version") Integer version);
}
