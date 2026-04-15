package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hr.entity.FileShareDismiss;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface FileShareDismissMapper extends BaseMapper<FileShareDismiss> {

    @Select("SELECT target_id FROM file_share_dismiss WHERE user_id = #{userId} AND target_type = #{targetType}")
    List<Long> selectDismissedIds(@Param("userId") Long userId, @Param("targetType") Integer targetType);

    @Select("SELECT COUNT(*) FROM file_share_dismiss WHERE user_id = #{userId} AND target_type = #{targetType} AND target_id = #{targetId}")
    int countByUserAndTarget(@Param("userId") Long userId, @Param("targetType") Integer targetType, @Param("targetId") Long targetId);

    @Delete("DELETE FROM file_share_dismiss WHERE user_id = #{userId} AND target_type = #{targetType} AND target_id = #{targetId}")
    int deleteByUserAndTarget(@Param("userId") Long userId, @Param("targetType") Integer targetType, @Param("targetId") Long targetId);

    @Delete("DELETE FROM file_share_dismiss WHERE target_type = #{targetType} AND target_id = #{targetId}")
    int deleteAllByTarget(@Param("targetType") Integer targetType, @Param("targetId") Long targetId);
}
