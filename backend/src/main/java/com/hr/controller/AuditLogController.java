package com.hr.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.FileAuditLog;
import com.hr.mapper.FileAuditLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    @Autowired
    private FileAuditLogMapper auditLogMapper;

    /**
     * 分页查询审计日志（增强版：支持用户名、文件名、时间范围过滤）
     */
    @GetMapping("/list")
    public Result<IPage<FileAuditLog>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long targetId,
            @RequestParam(required = false) Integer targetType,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) String targetName,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        IPage<FileAuditLog> result = auditLogMapper.pageLogEnhanced(
                new Page<>(page, size), userId, targetId, targetType, action, userName, targetName, startDate, endDate);
        return Result.success(result);
    }
}
