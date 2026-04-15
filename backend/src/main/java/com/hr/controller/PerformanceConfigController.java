package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.HrPerformanceConfig;
import com.hr.service.PerformanceConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/hr/performance-config")
public class PerformanceConfigController {

    @Autowired
    private PerformanceConfigService configService;

    @GetMapping("/page")
    public Result<?> getPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        return Result.success(configService.getPage(new Page<>(current, size)));
    }

    @GetMapping("/list")
    public Result<?> getList() {
        return Result.success(configService.getEnabledList());
    }

    @GetMapping("/{id}")
    public Result<HrPerformanceConfig> getById(@PathVariable Long id) {
        return Result.success(configService.getById(id));
    }

    @GetMapping("/by-emp")
    public Result<?> getByEmpId(@RequestParam Long empId) {
        return Result.success(configService.getByEmpId(empId));
    }

    @PostMapping
    public Result<?> create(@RequestBody HrPerformanceConfig config) {
        config.setEnabled(1);
        return configService.save(config) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping
    public Result<?> update(@RequestBody HrPerformanceConfig config) {
        return configService.updateById(config) ? Result.success() : Result.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        return configService.removeById(id) ? Result.success() : Result.error("删除失败");
    }
}
