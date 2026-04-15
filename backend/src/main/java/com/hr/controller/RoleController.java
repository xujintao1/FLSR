package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.SysMenu;
import com.hr.entity.SysRole;
import com.hr.service.PermissionService;
import com.hr.service.RoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/system/role")
public class RoleController {

    @Autowired
    private RoleService roleService;

    @Autowired
    private PermissionService permissionService;

    @GetMapping("/page")
    public Result<?> getPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        return Result.success(roleService.page(new Page<>(current, size)));
    }

    @GetMapping("/list")
    public Result<List<SysRole>> getList() {
        return Result.success(roleService.list());
    }

    @GetMapping("/{id}")
    public Result<SysRole> getById(@PathVariable Long id) {
        return Result.success(roleService.getById(id));
    }

    @PostMapping
    public Result<?> create(@RequestBody SysRole role) {
        return roleService.save(role) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping
    public Result<?> update(@RequestBody SysRole role) {
        return roleService.updateById(role) ? Result.success() : Result.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        return roleService.removeById(id) ? Result.success() : Result.error("删除失败");
    }

    /**
     * 获取所有菜单树（用于权限分配）
     */
    @GetMapping("/menuTree")
    public Result<List<SysMenu>> getMenuTree() {
        return Result.success(permissionService.getAllMenuTree());
    }

    /**
     * 获取角色已授权的菜单ID列表
     */
    @GetMapping("/{roleId}/menuIds")
    public Result<List<Long>> getRoleMenuIds(@PathVariable Long roleId) {
        return Result.success(permissionService.getRoleMenuIds(roleId));
    }

    /**
     * 保存角色权限
     */
    @PostMapping("/{roleId}/menus")
    public Result<?> saveRoleMenus(@PathVariable Long roleId, @RequestBody Map<String, List<Long>> body) {
        List<Long> menuIds = body.get("menuIds");
        permissionService.saveRoleMenus(roleId, menuIds);
        return Result.success("权限保存成功");
    }
}
