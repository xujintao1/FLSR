package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hr.entity.FileFavorite;
import org.apache.ibatis.annotations.*;

@Mapper
public interface FileFavoriteMapper extends BaseMapper<FileFavorite> {

    @Select("SELECT COUNT(*) FROM file_favorite WHERE user_id = #{userId} AND target_type = #{targetType} AND target_id = #{targetId}")
    int countByUserAndTarget(@Param("userId") Long userId, @Param("targetType") Integer targetType, @Param("targetId") Long targetId);

    @Delete("DELETE FROM file_favorite WHERE user_id = #{userId} AND target_type = #{targetType} AND target_id = #{targetId}")
    int deleteByUserAndTarget(@Param("userId") Long userId, @Param("targetType") Integer targetType, @Param("targetId") Long targetId);
}
