package com.hr.controller;

import com.hr.common.Result;
import com.hr.entity.HrAttendance;
import com.hr.entity.SysUser;
import com.hr.service.AttendanceService;
import com.hr.util.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/hr/attendance")
public class AttendanceController {

    @Autowired
    private AttendanceService attendanceService;

    @GetMapping("/month")
    public Result<List<HrAttendance>> getByMonth(
            @RequestParam(required = false) Long empId,
            @RequestParam Integer year,
            @RequestParam Integer month) {
        return Result.success(attendanceService.getByMonth(empId, year, month));
    }

    @GetMapping("/{id}")
    public Result<HrAttendance> getById(@PathVariable Long id) {
        return Result.success(attendanceService.getById(id));
    }

    @PostMapping
    public Result<?> create(@RequestBody HrAttendance attendance) {
        return attendanceService.save(attendance) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping
    public Result<?> update(@RequestBody HrAttendance attendance) {
        return attendanceService.updateById(attendance) ? Result.success() : Result.error("更新失败");
    }
    
    /**
     * 获取考勤日历数据
     */
    @GetMapping("/calendar")
    public Result<Map<String, String>> getCalendarData(
            @RequestParam Integer year,
            @RequestParam Integer month) {
        SysUser currentUser = SecurityUtils.getCurrentUser();
        // 使用用户 ID 查询关联的员工考勤
        Long empId = currentUser != null ? currentUser.getId() : null;
        return Result.success(attendanceService.getCalendarData(empId, year, month));
    }
}
