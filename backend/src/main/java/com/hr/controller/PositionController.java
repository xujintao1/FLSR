package com.hr.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hr.common.Result;
import com.hr.entity.SysPosition;
import com.hr.service.PositionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/system/position")
public class PositionController {

    @Autowired
    private PositionService positionService;

    @GetMapping("/page")
    public Result<IPage<SysPosition>> getPage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        return Result.success(positionService.getPage(page, size, keyword));
    }

    @GetMapping("/list")
    public Result<List<SysPosition>> getList() {
        return Result.success(positionService.list());
    }
    
    @GetMapping("/listByProjectAndDept")
    public Result<List<SysPosition>> getListByProjectAndDept(
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Long deptId) {
        return Result.success(positionService.getByProjectAndDept(projectId, deptId));
    }

    @GetMapping("/{id}")
    public Result<SysPosition> getById(@PathVariable Long id) {
        return Result.success(positionService.getById(id));
    }

    @PostMapping
    public Result<?> create(@RequestBody SysPosition position) {
        return positionService.save(position) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping
    public Result<?> update(@RequestBody SysPosition position) {
        return positionService.updateById(position) ? Result.success() : Result.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        return positionService.removeById(id) ? Result.success() : Result.error("删除失败");
    }
}
