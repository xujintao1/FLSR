package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hr.entity.HrEmployee;
import com.hr.mapper.HrEmployeeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 首页仪表盘服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {
    
    private final HrEmployeeMapper employeeMapper;
    private final OaApiClient oaApiClient;
    
    /**
     * 获取首页统计数据
     */
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        
        // 在职员工数
        LambdaQueryWrapper<HrEmployee> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HrEmployee::getStatus, 1); // 在职
        Long employeeCount = employeeMapper.selectCount(wrapper);
        stats.put("employeeCount", employeeCount);
        
        // 其他统计可以根据实际业务添加
        stats.put("projectCount", 0);
        stats.put("pendingLeave", 0);
        stats.put("courseCount", 0);
        
        return stats;
    }
    
    /**
     * 获取待办事项（从 OA 系统获取 HR 系统发起的待办）
     * @param username 当前登录用户名
     */
    public List<Map<String, Object>> getTodos(String username) {
        List<Map<String, Object>> todos = new ArrayList<>();
        
        try {
            // 先通过用户名获取 OA 系统的用户 ID
            Map<String, Object> oaUser = oaApiClient.getOaUserByUsername(username);
            if (oaUser != null && oaUser.get("id") != null) {
                Long oaUserId = Long.valueOf(oaUser.get("id").toString());
                
                // 从 OA 系统获取 HR 系统的待办
                List<Map<String, Object>> oaTodos = oaApiClient.getTodoList(oaUserId, "HR");
                if (oaTodos != null && !oaTodos.isEmpty()) {
                    for (Map<String, Object> todo : oaTodos) {
                        Map<String, Object> item = new HashMap<>();
                        // 适配 OA 系统返回的 ExternalTodo 字段
                        String title = getStringValue(todo, "title");
                        String content = getStringValue(todo, "content");
                        String createTime = getStringValue(todo, "createTime");
                        String url = getStringValue(todo, "url");
                        String sourceId = getStringValue(todo, "sourceId");
                        
                        item.put("content", title != null ? title : content);
                        item.put("time", formatTime(createTime));
                        item.put("type", "warning"); // HR待办默认为警告类型
                        // 使用 OA 返回的 URL 或构建 HR 内部跳转
                        if (url != null && !url.isEmpty()) {
                            item.put("url", url);
                        } else if (sourceId != null && !sourceId.isEmpty()) {
                            item.put("url", "/hr/workflow/detail?instanceId=" + sourceId);
                        } else {
                            item.put("url", "");
                        }
                        todos.add(item);
                    }
                }
            } else {
                log.warn("未能在OA系统中找到用户: {}", username);
            }
        } catch (Exception e) {
            log.error("获取OA待办失败: {}", e.getMessage());
        }
        
        // 如果没有待办，显示提示
        if (todos.isEmpty()) {
            todos.add(createTodo("暂无待办事项", "info", ""));
        }
        
        return todos;
    }
    
    /**
     * 从 Map 中获取值，支持多个可能的 key
     */
    private String getStringValue(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            Object value = map.get(key);
            if (value != null) {
                return value.toString();
            }
        }
        return null;
    }
    
    private Map<String, Object> createTodo(String content, String type, String url) {
        Map<String, Object> todo = new HashMap<>();
        todo.put("content", content);
        todo.put("time", "");
        todo.put("type", type);
        todo.put("url", url);
        return todo;
    }
    
    private String formatTime(Object time) {
        if (time == null) return "";
        try {
            LocalDateTime dt = LocalDateTime.parse(time.toString(), DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            LocalDateTime now = LocalDateTime.now();
            if (dt.toLocalDate().equals(now.toLocalDate())) {
                return "今天 " + dt.format(DateTimeFormatter.ofPattern("HH:mm"));
            } else if (dt.toLocalDate().equals(now.toLocalDate().minusDays(1))) {
                return "昨天 " + dt.format(DateTimeFormatter.ofPattern("HH:mm"));
            } else {
                return dt.format(DateTimeFormatter.ofPattern("MM-dd HH:mm"));
            }
        } catch (Exception e) {
            return time.toString();
        }
    }
    
    private String getTypeByPriority(Object priority) {
        if (priority == null) return "info";
        String p = priority.toString();
        switch (p) {
            case "high": return "danger";
            case "medium": return "warning";
            case "low": return "success";
            default: return "info";
        }
    }
}
