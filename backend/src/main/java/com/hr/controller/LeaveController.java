package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.AdminLeave;
import com.hr.service.LeaveService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/admin/leave")
public class LeaveController {

    @Autowired
    private LeaveService leaveService;

    @GetMapping("/page")
    public Result<?> getPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long empId,
            @RequestParam(required = false) String leaveType,
            @RequestParam(required = false) String status) {
        return Result.success(leaveService.getPage(new Page<>(current, size), empId, leaveType, status));
    }

    @GetMapping("/{id}")
    public Result<AdminLeave> getById(@PathVariable Long id) {
        return Result.success(leaveService.getById(id));
    }

    @PostMapping
    public Result<?> create(@RequestBody AdminLeave leave) {
        leave.setStatus("pending");
        return leaveService.save(leave) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping
    public Result<?> update(@RequestBody AdminLeave leave) {
        return leaveService.updateById(leave) ? Result.success() : Result.error("更新失败");
    }

    @PostMapping("/approve/{id}")
    public Result<?> approve(@PathVariable Long id, @RequestBody AdminLeave leave) {
        leave.setId(id);
        leave.setApproveTime(LocalDateTime.now());
        return leaveService.updateById(leave) ? Result.success() : Result.error("审批失败");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        return leaveService.removeById(id) ? Result.success() : Result.error("删除失败");
    }
}
