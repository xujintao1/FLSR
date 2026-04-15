package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.HrPerformance;
import com.hr.service.PerformanceService;
import com.hr.service.PerformanceScheduleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/hr/performance")
public class PerformanceController {

    @Autowired
    private PerformanceService performanceService;

    @Autowired
    private PerformanceScheduleService scheduleService;

    @GetMapping("/page")
    public Result<?> getPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long empId,
            @RequestParam(required = false) String period,
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "all") String viewType,
            @RequestParam(required = false) Long evaluatorId) {
        return Result.success(performanceService.getPage(new Page<>(current, size), empId, period, status, viewType, evaluatorId));
    }

    @GetMapping("/{id}")
    public Result<HrPerformance> getById(@PathVariable Long id) {
        return Result.success(performanceService.getById(id));
    }

    @PostMapping
    public Result<?> create(@RequestBody HrPerformance performance) {
        return performanceService.save(performance) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping
    public Result<?> update(@RequestBody HrPerformance performance) {
        return performanceService.updateById(performance) ? Result.success() : Result.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        return performanceService.removeById(id) ? Result.success() : Result.error("删除失败");
    }

    @PostMapping("/batch-push")
    public Result<?> batchPush(@RequestBody Map<String, String> params) {
        String period = params.get("period");
        if (period == null || period.isEmpty()) {
            return Result.error("请选择考核周期");
        }
        int count = scheduleService.manualPushPerformance(period);
        return Result.success(count);
    }
}
