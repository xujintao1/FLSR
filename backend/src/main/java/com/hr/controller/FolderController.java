package com.hr.controller;

import com.hr.common.Result;
import com.hr.entity.FileFolder;
import com.hr.entity.SysUser;
import com.hr.service.FileFolderService;
import com.hr.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/folders")
public class FolderController {

    @Autowired private FileFolderService folderService;
    @Autowired private UserService userService;

    private SysUser currentUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userService.getByUsername(username);
    }

    @GetMapping("/tree")
    public Result<List<FileFolder>> tree(@RequestParam(required = false, defaultValue = "0") Long parentId) {
        return Result.success(folderService.getMyTree(parentId, currentUser()));
    }

    @GetMapping("/trash")
    public Result<List<FileFolder>> trash() {
        return Result.success(folderService.getTrash(currentUser()));
    }

    @PostMapping
    public Result<FileFolder> create(@RequestBody FileFolder folder) {
        try {
            return Result.success(folderService.create(folder, currentUser()));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/rename")
    public Result<Void> rename(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try {
            folderService.rename(id, body.get("name"), currentUser());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/move")
    public Result<Void> move(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        try {
            folderService.move(id, body.get("parentId"), currentUser());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            folderService.delete(id, currentUser());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/restore")
    public Result<Void> restore(@PathVariable Long id) {
        try {
            folderService.restore(id, currentUser());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}/permanent")
    public Result<Void> permanentDelete(@PathVariable Long id) {
        try {
            folderService.permanentDelete(id, currentUser());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public Result<FileFolder> detail(@PathVariable Long id) {
        FileFolder folder = folderService.getById(id);
        if (folder == null || folder.getDeleted() == 1) return Result.error("文件夹不存在");
        return Result.success(folder);
    }

    @GetMapping("/find")
    public Result<FileFolder> findByParentAndName(
            @RequestParam Long parentId,
            @RequestParam String name) {
        SysUser user = currentUser();
        FileFolder folder = folderService.findByParentAndName(parentId, name, user.getId());
        if (folder == null) return Result.error("文件夹不存在");
        return Result.success(folder);
    }

    /**
     * 复制共享文件夹到我的文件（深拷贝文件夹+文件到自己的目录）
     */
    @PostMapping("/copy-shared")
    public Result<Void> copySharedFolder(@RequestBody Map<String, Long> body) {
        try {
            Long sourceFolderId = body.get("sourceFolderId");
            Long targetFolderId = body.getOrDefault("targetFolderId", 0L);
            if (sourceFolderId == null) return Result.error("缺少源文件夹ID");
            folderService.copySharedFolder(sourceFolderId, targetFolderId, currentUser());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
