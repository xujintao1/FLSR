package com.hr.controller;

import com.hr.common.Result;
import com.hr.entity.FileInfo;
import com.hr.entity.FileShare;
import com.hr.entity.SysUser;
import com.hr.service.FileInfoService;
import com.hr.service.FileShareService;
import com.hr.service.FileStorageService;
import com.hr.service.UserService;
import com.hr.mapper.FileShareMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/shares")
public class FileShareController {

    @Autowired private FileShareService shareService;
    @Autowired private UserService userService;
    @Autowired private FileInfoService fileInfoService;
    @Autowired private FileStorageService storageService;
    @Autowired private FileShareMapper shareMapper;

    private SysUser currentUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userService.getByUsername(username);
    }

    /**
     * 创建分享链接
     */
    @PostMapping
    public Result<FileShare> create(@RequestBody FileShare share) {
        try {
            FileShare created = shareService.createShare(share, currentUser());
            created.setPassword(null);
            return Result.success(created);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 我的分享列表
     */
    @GetMapping("/my")
    public Result<List<FileShare>> myShares() {
        return Result.success(shareService.myShares(currentUser()));
    }

    /**
     * 撤销分享
     */
    @DeleteMapping("/{id}")
    public Result<String> revoke(@PathVariable Long id) {
        try {
            shareService.revokeShare(id, currentUser());
            return Result.success("已撤销");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 验证并访问分享链接（公开接口，无需登录）
     */
    @PostMapping("/access/{token}")
    public Result<FileShare> access(
            @PathVariable String token,
            @RequestBody(required = false) Map<String, String> body) {
        try {
            String password = body != null ? body.get("password") : null;
            FileShare share = shareService.validateShare(token, password);
            share.setPassword(null);
            return Result.success(share);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 通过分享令牌获取预览URL（公开接口，无需登录）
     */
    @GetMapping("/preview/{shareToken}")
    public Result<String> sharePreview(@PathVariable String shareToken) {
        try {
            FileShare share = shareMapper.selectByToken(shareToken);
            if (share == null || share.getStatus() != 1) return Result.error("分享链接无效");
            if (share.getExpireAt() != null && share.getExpireAt().isBefore(java.time.LocalDateTime.now())) return Result.error("分享链接已过期");
            if (share.getMaxAccess() != null && share.getAccessCount() >= share.getMaxAccess()) return Result.error("分享链接访问次数已达上限");
            if (share.getAllowView() == null || share.getAllowView() != 1) return Result.error("该分享不允许预览");
            FileInfo info = fileInfoService.getById(share.getTargetId());
            if (info == null) return Result.error("文件不存在");
            String url = storageService.getPresignedUrl(info.getStoragePath());
            return Result.success(url);
        } catch (Exception e) {
            return Result.error("获取预览URL失败: " + e.getMessage());
        }
    }

    /**
     * 通过分享令牌获取下载URL（公开接口，无需登录）
     */
    @GetMapping("/download/{shareToken}")
    public Result<String> shareDownload(@PathVariable String shareToken) {
        try {
            FileShare share = shareMapper.selectByToken(shareToken);
            if (share == null || share.getStatus() != 1) return Result.error("分享链接无效");
            if (share.getExpireAt() != null && share.getExpireAt().isBefore(java.time.LocalDateTime.now())) return Result.error("分享链接已过期");
            if (share.getMaxAccess() != null && share.getAccessCount() >= share.getMaxAccess()) return Result.error("分享链接访问次数已达上限");
            if (share.getAllowDownload() == null || share.getAllowDownload() != 1) return Result.error("该分享不允许下载");
            FileInfo info = fileInfoService.getById(share.getTargetId());
            if (info == null) return Result.error("文件不存在");
            String url = storageService.getPresignedDownloadUrl(info.getStoragePath(), info.getFileName());
            return Result.success(url);
        } catch (Exception e) {
            return Result.error("获取下载URL失败: " + e.getMessage());
        }
    }
}
