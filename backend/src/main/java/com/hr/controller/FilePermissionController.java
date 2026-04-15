package com.hr.controller;

import com.hr.common.Result;
import com.hr.entity.FilePermission;
import com.hr.entity.SysUser;
import com.hr.service.FilePermissionService;
import com.hr.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/file-permissions")
public class FilePermissionController {

    @Autowired private FilePermissionService permissionService;
    @Autowired private UserService userService;

    private SysUser currentUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userService.getByUsername(username);
    }

    /**
     * 查询某文件/文件夹的权限列表
     */
    @GetMapping("/list")
    public Result<List<FilePermission>> list(
            @RequestParam Integer targetType,
            @RequestParam Long targetId) {
        SysUser user = currentUser();
        List<FilePermission> perms = permissionService.listPermissionsWithManageFlag(targetType, targetId, user);
        return Result.success(perms);
    }

    /**
     * 授权（创建者或有can_grant的人可操作）
     */
    @PostMapping("/grant")
    public Result<String> grant(@RequestBody FilePermission permission) {
        try {
            permissionService.grantPermission(permission, currentUser());
            return Result.success("授权成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新权限
     */
    @PutMapping("/{id}")
    public Result<String> update(@PathVariable Long id, @RequestBody FilePermission permission) {
        try {
            permission.setId(id);
            permissionService.updatePermission(permission, currentUser());
            return Result.success("权限已更新");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 撤销权限
     */
    @DeleteMapping("/{id}")
    public Result<String> revoke(@PathVariable Long id) {
        try {
            permissionService.revokePermission(id, currentUser());
            return Result.success("已撤销");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 检查当前用户对文件的权限
     */
    @GetMapping("/check")
    public Result<Boolean> check(
            @RequestParam Integer targetType,
            @RequestParam Long targetId,
            @RequestParam String permission) {
        SysUser user = currentUser();
        boolean has = targetType == 1
            ? permissionService.hasFilePermission(targetId, user, permission)
            : permissionService.hasFolderPermission(targetId, user, permission);
        return Result.success(has);
    }

    /**
     * 排除继承的权限（在子级撤销继承权限）
     */
    @PostMapping("/exclude")
    public Result<String> excludeInherited(
            @RequestParam Integer targetType,
            @RequestParam Long targetId,
            @RequestParam Integer granteeType,
            @RequestParam(required = false) Long granteeId) {
        try {
            permissionService.excludeInheritedPermission(targetType, targetId, granteeType, granteeId);
            return Result.success("已撤销该权限");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
