package com.hr.controller;

import com.hr.common.Result;
import com.hr.entity.SysMenu;
import com.hr.service.MenuService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/system/menu")
public class MenuController {

    @Autowired
    private MenuService menuService;

    @GetMapping("/list")
    public Result<List<SysMenu>> getList() {
        return Result.success(menuService.list());
    }

    @GetMapping("/{id}")
    public Result<SysMenu> getById(@PathVariable Long id) {
        return Result.success(menuService.getById(id));
    }

    @PostMapping
    public Result<?> create(@RequestBody SysMenu menu) {
        return menuService.save(menu) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping
    public Result<?> update(@RequestBody SysMenu menu) {
        return menuService.updateById(menu) ? Result.success() : Result.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        return menuService.removeById(id) ? Result.success() : Result.error("删除失败");
    }
}
