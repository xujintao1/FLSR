package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hr.common.Result;
import com.hr.entity.FileFolder;
import com.hr.entity.FileInfo;
import com.hr.entity.FileShare;
import com.hr.entity.SysUser;
import com.hr.mapper.FileFolderMapper;
import com.hr.mapper.FileInfoMapper;
import com.hr.mapper.FileShareMapper;
import com.hr.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.hr.entity.FileFavorite;
import com.hr.mapper.FileFavoriteMapper;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/stats")
public class FileStatsController {

    @Autowired private FileInfoMapper fileInfoMapper;
    @Autowired private FileFolderMapper folderMapper;
    @Autowired private FileShareMapper shareMapper;
    @Autowired private FileFavoriteMapper favoriteMapper;
    @Autowired private UserService userService;

    private SysUser currentUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userService.getByUsername(username);
    }

    /**
     * Dashboard 统计数据
     */
    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        SysUser user = currentUser();
        Map<String, Object> stats = new HashMap<>();

        Long userId = user.getId();

        // 我的文件总数（自己上传的，未删除）
        Long totalFiles = fileInfoMapper.selectCount(
            new LambdaQueryWrapper<FileInfo>()
                .eq(FileInfo::getUploaderId, userId)
                .eq(FileInfo::getDeleted, 0)
                .eq(FileInfo::getStatus, 1));
        stats.put("totalFiles", totalFiles);

        // 我的文件夹总数
        Long totalFolders = folderMapper.selectCount(
            new LambdaQueryWrapper<FileFolder>()
                .eq(FileFolder::getOwnerId, userId)
                .eq(FileFolder::getDeleted, 0));
        stats.put("totalFolders", totalFolders);

        // 我的分享数
        Long sharedFiles = shareMapper.selectCount(
            new LambdaQueryWrapper<FileShare>()
                .eq(FileShare::getSharerId, userId)
                .eq(FileShare::getStatus, 1));
        stats.put("sharedFiles", sharedFiles);

        // 我的文件总下载次数
        Long totalDownloads = fileInfoMapper.selectObjs(
            new LambdaQueryWrapper<FileInfo>()
                .select(FileInfo::getDownloadCount)
                .eq(FileInfo::getUploaderId, userId)
                .eq(FileInfo::getDeleted, 0))
            .stream()
            .mapToLong(o -> o == null ? 0 : ((Number) o).longValue())
            .sum();
        stats.put("totalDownloads", totalDownloads);

        // 我的存储使用（字节）
        Long usedBytes = fileInfoMapper.selectObjs(
            new LambdaQueryWrapper<FileInfo>()
                .select(FileInfo::getFileSize)
                .eq(FileInfo::getUploaderId, userId)
                .eq(FileInfo::getDeleted, 0))
            .stream()
            .mapToLong(o -> o == null ? 0 : ((Number) o).longValue())
            .sum();
        stats.put("usedBytes", usedBytes);
        stats.put("usedSizeStr", formatSize(usedBytes));
        stats.put("totalBytes", 0L);
        stats.put("totalSizeStr", "∞");

        // 我的收藏数
        Long favoriteCount = favoriteMapper.selectCount(
            new LambdaQueryWrapper<FileFavorite>().eq(FileFavorite::getUserId, userId));
        stats.put("favoriteCount", favoriteCount);

        // 回收站文件数
        Long trashCount = fileInfoMapper.selectCount(
            new LambdaQueryWrapper<FileInfo>()
                .eq(FileInfo::getUploaderId, userId)
                .eq(FileInfo::getDeleted, 0)
                .eq(FileInfo::getStatus, 2));
        stats.put("trashCount", trashCount);

        // 文件类型分布
        List<FileInfo> myFiles = fileInfoMapper.selectList(
            new LambdaQueryWrapper<FileInfo>()
                .select(FileInfo::getFileExt, FileInfo::getFileSize)
                .eq(FileInfo::getUploaderId, userId)
                .eq(FileInfo::getDeleted, 0)
                .eq(FileInfo::getStatus, 1));
        Map<String, Long> extCountMap = new LinkedHashMap<>();
        Map<String, Long> extSizeMap = new LinkedHashMap<>();
        for (FileInfo f : myFiles) {
            String ext = f.getFileExt() != null ? f.getFileExt().toLowerCase() : "other";
            String category;
            if (ext.equals("pdf")) category = "PDF";
            else if (ext.equals("doc") || ext.equals("docx")) category = "Word";
            else if (ext.equals("xls") || ext.equals("xlsx")) category = "Excel";
            else if (ext.equals("ppt") || ext.equals("pptx")) category = "PPT";
            else if (ext.equals("jpg") || ext.equals("jpeg") || ext.equals("png") || ext.equals("gif") || ext.equals("bmp") || ext.equals("webp") || ext.equals("svg")) category = "图片";
            else category = "其他";
            extCountMap.merge(category, 1L, Long::sum);
            extSizeMap.merge(category, f.getFileSize() != null ? f.getFileSize() : 0L, Long::sum);
        }
        List<Map<String, Object>> typeDist = new ArrayList<>();
        for (Map.Entry<String, Long> entry : extCountMap.entrySet()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("label", entry.getKey());
            item.put("count", entry.getValue());
            item.put("size", extSizeMap.getOrDefault(entry.getKey(), 0L));
            item.put("sizeStr", formatSize(extSizeMap.getOrDefault(entry.getKey(), 0L)));
            typeDist.add(item);
        }
        typeDist.sort((a, b) -> Long.compare((Long) b.get("count"), (Long) a.get("count")));
        stats.put("typeDist", typeDist);

        return Result.success(stats);
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / 1024.0 / 1024);
        return String.format("%.2f GB", bytes / 1024.0 / 1024 / 1024);
    }
}
