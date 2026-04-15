package com.hr.controller;

import com.hr.common.Result;
import com.hr.service.DashboardService;
import com.hr.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 首页仪表盘控制器
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {
    
    private final DashboardService dashboardService;
    
    /**
     * 获取首页统计数据
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        return Result.success(dashboardService.getStats());
    }
    
    /**
     * 获取待办事项列表（从 OA 系统获取 HR 相关的待办）
     */
    @GetMapping("/todos")
    public Result<List<Map<String, Object>>> getTodos() {
        String username = SecurityUtils.getCurrentUsername();
        return Result.success(dashboardService.getTodos(username));
    }
}
