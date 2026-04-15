package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hr.entity.FilePermissionExclude;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface FilePermissionExcludeMapper extends BaseMapper<FilePermissionExclude> {
    
    /**
     * 检查是否存在排除记录
     */
    @Select("SELECT COUNT(*) FROM file_permission_exclude WHERE target_type = #{targetType} AND target_id = #{targetId} AND grantee_type = #{granteeType} AND (grantee_id = #{granteeId} OR (#{granteeId} IS NULL AND grantee_id IS NULL))")
    int existsExclude(@Param("targetType") Integer targetType, @Param("targetId") Long targetId, 
                      @Param("granteeType") Integer granteeType, @Param("granteeId") Long granteeId);
    
    /**
     * 查询某目标的所有排除记录
     */
    @Select("SELECT * FROM file_permission_exclude WHERE target_type = #{targetType} AND target_id = #{targetId}")
    List<FilePermissionExclude> selectByTarget(@Param("targetType") Integer targetType, @Param("targetId") Long targetId);
    
    /**
     * 删除排除记录
     */
    @Delete("DELETE FROM file_permission_exclude WHERE target_type = #{targetType} AND target_id = #{targetId} AND grantee_type = #{granteeType} AND (grantee_id = #{granteeId} OR (#{granteeId} IS NULL AND grantee_id IS NULL))")
    int deleteExclude(@Param("targetType") Integer targetType, @Param("targetId") Long targetId,
                      @Param("granteeType") Integer granteeType, @Param("granteeId") Long granteeId);
}
