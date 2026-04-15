package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.entity.FileAuditLog;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface FileAuditLogMapper extends BaseMapper<FileAuditLog> {

    @Select("<script>" +
            "SELECT * FROM file_audit_log WHERE 1=1" +
            "<if test='userId != null'> AND user_id = #{userId}</if>" +
            "<if test='targetId != null'> AND target_id = #{targetId} AND target_type = #{targetType}</if>" +
            "<if test='action != null and action != \"\"'> AND action = #{action}</if>" +
            "<if test='userName != null and userName != \"\"'> AND user_name LIKE CONCAT('%',#{userName},'%')</if>" +
            "<if test='targetName != null and targetName != \"\"'> AND target_name LIKE CONCAT('%',#{targetName},'%')</if>" +
            "<if test='startDate != null and startDate != \"\"'> AND created_at &gt;= #{startDate}</if>" +
            "<if test='endDate != null and endDate != \"\"'> AND created_at &lt;= #{endDate}</if>" +
            " ORDER BY created_at DESC" +
            "</script>")
    IPage<FileAuditLog> pageLogEnhanced(Page<FileAuditLog> page,
                                @Param("userId") Long userId,
                                @Param("targetId") Long targetId,
                                @Param("targetType") Integer targetType,
                                @Param("action") String action,
                                @Param("userName") String userName,
                                @Param("targetName") String targetName,
                                @Param("startDate") String startDate,
                                @Param("endDate") String endDate);
}
