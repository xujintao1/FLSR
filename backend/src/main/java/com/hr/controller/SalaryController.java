package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.HrSalary;
import com.hr.service.SalaryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/hr/salary")
public class SalaryController {

    @Autowired
    private SalaryService salaryService;

    @GetMapping("/page")
    public Result<?> getPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long empId,
            @RequestParam(required = false) String month) {
        return Result.success(salaryService.getPage(new Page<>(current, size), empId, month));
    }

    @GetMapping("/{id}")
    public Result<HrSalary> getById(@PathVariable Long id) {
        return Result.success(salaryService.getById(id));
    }

    @PostMapping
    public Result<?> create(@RequestBody HrSalary salary) {
        return salaryService.save(salary) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping
    public Result<?> update(@RequestBody HrSalary salary) {
        return salaryService.updateById(salary) ? Result.success() : Result.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        return salaryService.removeById(id) ? Result.success() : Result.error("删除失败");
    }

    @PostMapping("/batch-generate")
    public Result<?> batchGenerate(@RequestBody Map<String, String> params) {
        String month = params.get("month");
        if (month == null || month.isEmpty()) {
            return Result.error("请选择薪资月份");
        }
        int count = salaryService.batchGenerate(month);
        return Result.success(count);
    }
}
