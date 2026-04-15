package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hr.entity.FilePermission;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface FilePermissionMapper extends BaseMapper<FilePermission> {

    @Select("SELECT * FROM file_permission WHERE target_type = #{targetType} AND target_id = #{targetId}")
    List<FilePermission> selectByTarget(@Param("targetType") Integer targetType, @Param("targetId") Long targetId);

    @Select("SELECT * FROM file_permission WHERE target_type = #{targetType} AND target_id = #{targetId} " +
            "AND grantee_type = #{granteeType} AND grantee_id = #{granteeId}")
    FilePermission selectOne(@Param("targetType") Integer targetType,
                             @Param("targetId") Long targetId,
                             @Param("granteeType") Integer granteeType,
                             @Param("granteeId") Long granteeId);

    @Select("<script>" +
            "SELECT * FROM file_permission WHERE target_type = #{targetType} AND target_id = #{targetId} " +
            "AND (expire_at IS NULL OR expire_at > NOW()) " +
            "AND (" +
            "  (grantee_type = 4) " +
            "  OR (grantee_type = 1 AND grantee_id = #{userId}) " +
            "  <if test='deptId != null'> OR (grantee_type = 2 AND grantee_id = #{deptId}) </if>" +
            "  <if test='roleId != null'> OR (grantee_type = 3 AND grantee_id = #{roleId}) </if>" +
            ")" +
            "</script>")
    List<FilePermission> selectEffectivePermissions(@Param("targetType") Integer targetType,
                                                    @Param("targetId") Long targetId,
                                                    @Param("userId") Long userId,
                                                    @Param("deptId") Long deptId,
                                                    @Param("roleId") Long roleId);

    @Delete("DELETE FROM file_permission WHERE target_type = #{targetType} AND target_id = #{targetId}")
    void deleteByTarget(@Param("targetType") Integer targetType, @Param("targetId") Long targetId);
}
