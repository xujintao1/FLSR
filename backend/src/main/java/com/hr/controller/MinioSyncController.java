package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hr.common.Result;
import com.hr.config.MinioConfig;
import com.hr.entity.FileFolder;
import com.hr.entity.FileInfo;
import com.hr.entity.SysUser;
import com.hr.mapper.FileFolderMapper;
import com.hr.service.FileFolderService;
import com.hr.service.FileInfoService;
import com.hr.service.FilePermissionService;
import com.hr.service.FileStorageService;
import com.hr.service.UserService;
import io.minio.BucketExistsArgs;
import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.messages.Item;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/minio-sync")
public class MinioSyncController {

    @Autowired
    private MinioClient minioClient;

    @Autowired
    private MinioConfig minioConfig;

    @Autowired
    private FileInfoService fileInfoService;

    @Autowired
    private FilePermissionService permissionService;

    @Autowired
    private FileFolderService folderService;

    @Autowired
    private FileFolderMapper folderMapper;

    @Autowired
    private UserService userService;

    // 缓存已创建的文件夹路径 -> folderId
    private Map<String, Long> folderCache = new HashMap<>();

    private SysUser currentUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userService.getByUsername(username);
    }

    /**
     * 测试MinIO连接状态
     */
    @GetMapping("/status")
    public Result<Map<String, Object>> status() {
        Map<String, Object> result = new HashMap<>();
        result.put("endpoint", minioConfig.getEndpoint());
        result.put("bucket", minioConfig.getBucket());

        try {
            boolean exists = minioClient.bucketExists(
                BucketExistsArgs.builder()
                    .bucket(minioConfig.getBucket())
                    .build()
            );
            result.put("bucketExists", exists);
            result.put("connected", true);
            result.put("message", "MinIO连接正常");
            return Result.success(result);
        } catch (Exception e) {
            result.put("connected", false);
            result.put("error", e.getMessage());
            return Result.error("MinIO连接失败: " + e.getMessage());
        }
    }

    /**
     * 浏览MinIO目录结构
     */
    @GetMapping("/browse")
    public Result<List<Map<String, Object>>> browse(
            @RequestParam(required = false, defaultValue = "") String prefix,
            @RequestParam(required = false, defaultValue = "200") int limit) {
        try {
            List<Map<String, Object>> files = new ArrayList<>();

            Iterable<io.minio.Result<Item>> results = minioClient.listObjects(
                ListObjectsArgs.builder()
                    .bucket(minioConfig.getBucket())
                    .prefix(prefix)
                    .maxKeys(limit)
                    .recursive(false)
                    .build()
            );

            for (io.minio.Result<Item> result : results) {
                Item item = result.get();
                Map<String, Object> fileInfo = new HashMap<>();
                fileInfo.put("name", item.objectName());
                fileInfo.put("size", item.isDir() ? 0 : item.size());
                fileInfo.put("isDir", item.isDir());
                fileInfo.put("displayName", getDisplayName(item.objectName()));
                try {
                    fileInfo.put("lastModified", item.lastModified() != null ? item.lastModified().toString() : null);
                } catch (Exception e) {
                    fileInfo.put("lastModified", null);
                }
                fileInfo.put("imported", !item.isDir() && fileInfoService.existsByStoragePath(item.objectName()));
                files.add(fileInfo);
            }

            return Result.success(files);
        } catch (Exception e) {
            log.error("[MinIO] 浏览目录失败: {}", e.getMessage());
            return Result.error("浏览目录失败: " + e.getMessage());
        }
    }

    /**
     * 一键同步指定目录下的所有文件（自动创建对应文件夹结构）
     */
    @PostMapping("/sync")
    public Result<Map<String, Object>> syncFiles(@RequestBody Map<String, Object> req) {
        String prefix = (String) req.getOrDefault("prefix", "");
        Boolean recursive = (Boolean) req.getOrDefault("recursive", true);
        Boolean createFolders = (Boolean) req.getOrDefault("createFolders", true);

        SysUser user = currentUser();
        folderCache.clear(); // 清空缓存

        int successCount = 0;
        int skipCount = 0;
        int failCount = 0;
        int folderCount = 0;
        List<String> importedFiles = new ArrayList<>();
        List<String> skippedFiles = new ArrayList<>();
        List<String> failedFiles = new ArrayList<>();

        try {
            Iterable<io.minio.Result<Item>> results = minioClient.listObjects(
                ListObjectsArgs.builder()
                    .bucket(minioConfig.getBucket())
                    .prefix(prefix)
                    .recursive(recursive)
                    .build()
            );

            for (io.minio.Result<Item> result : results) {
                Item item = result.get();
                
                if (item.isDir()) continue;
                
                String objectName = item.objectName();
                String fileName = getDisplayName(objectName);
                
                if (fileInfoService.existsByStoragePath(objectName)) {
                    skipCount++;
                    skippedFiles.add(fileName);
                    continue;
                }

                try {
                    // 根据 MinIO 路径创建本地文件夹结构
                    Long folderId = 0L;
                    if (createFolders) {
                        String dirPath = getDirectoryPath(objectName);
                        if (dirPath != null && !dirPath.isEmpty()) {
                            folderId = getOrCreateFolderByPath(dirPath, user);
                            if (!folderCache.containsKey(dirPath)) {
                                folderCount++;
                            }
                        }
                    }

                    long fileSize = item.size();
                    String fileExt = "";
                    int dotIdx = fileName.lastIndexOf('.');
                    if (dotIdx > 0) {
                        fileExt = fileName.substring(dotIdx + 1).toLowerCase();
                    }

                    FileInfo info = new FileInfo();
                    info.setFileName(fileName);
                    info.setStoragePath(objectName);
                    info.setStorageBucket(minioConfig.getBucket());
                    info.setFileSize(fileSize);
                    info.setFileExt(fileExt);
                    info.setFolderId(folderId);
                    info.setUploaderId(user.getId());
                    info.setUploaderName(user.getRealName());
                    info.setDeptId(user.getDeptId());
                    info.setDeptName(user.getDeptName());
                    info.setDescription("从OA系统同步");
                    info.setStatus(1);
                    info.setDeleted(0);
                    info.setVersion(1);
                    info.setDownloadCount(0);
                    info.setViewCount(0);
                    info.setCreatedAt(LocalDateTime.now());
                    info.setUpdatedAt(LocalDateTime.now());

                    fileInfoService.save(info);
                    permissionService.grantOwnerPermission(1, info.getId(), user);

                    successCount++;
                    importedFiles.add(fileName);
                    log.info("[MinIO同步] 导入成功: {}", objectName);
                } catch (Exception e) {
                    failCount++;
                    failedFiles.add(fileName + " (" + e.getMessage() + ")");
                    log.error("[MinIO同步] 导入失败: {} - {}", objectName, e.getMessage());
                }
            }

            Map<String, Object> resultMap = new HashMap<>();
            resultMap.put("successCount", successCount);
            resultMap.put("skipCount", skipCount);
            resultMap.put("failCount", failCount);
            resultMap.put("folderCount", folderCount);
            resultMap.put("importedFiles", importedFiles);
            resultMap.put("skippedFiles", skippedFiles);
            resultMap.put("failedFiles", failedFiles);

            String message = String.format("同步完成：成功 %d 个，跳过 %d 个，失败 %d 个，创建文件夹 %d 个",
                successCount, skipCount, failCount, folderCount);
            return Result.success(message, resultMap);

        } catch (Exception e) {
            log.error("[MinIO同步] 同步失败: {}", e.getMessage());
            return Result.error("同步失败: " + e.getMessage());
        }
    }

    /**
     * 根据MinIO路径获取或创建本地文件夹
     * 例如：oa/2026/01/22/ -> 创建 oa -> 2026 -> 01 -> 22 的文件夹层级
     */
    private Long getOrCreateFolderByPath(String path, SysUser user) {
        if (path == null || path.isEmpty()) return 0L;
        
        // 检查缓存
        if (folderCache.containsKey(path)) {
            return folderCache.get(path);
        }

        String[] parts = path.split("/");
        Long parentId = 0L;
        StringBuilder currentPath = new StringBuilder();

        for (String part : parts) {
            if (part.isEmpty()) continue;
            
            if (currentPath.length() > 0) currentPath.append("/");
            currentPath.append(part);
            String pathKey = currentPath.toString();

            // 检查缓存
            if (folderCache.containsKey(pathKey)) {
                parentId = folderCache.get(pathKey);
                continue;
            }

            // 查询是否已存在
            FileFolder existing = folderMapper.selectOne(
                new LambdaQueryWrapper<FileFolder>()
                    .eq(FileFolder::getParentId, parentId)
                    .eq(FileFolder::getName, part)
                    .eq(FileFolder::getDeleted, 0)
            );

            if (existing != null) {
                parentId = existing.getId();
                folderCache.put(pathKey, parentId);
            } else {
                // 创建新文件夹
                FileFolder folder = new FileFolder();
                folder.setName(part);
                folder.setParentId(parentId);
                folder.setOwnerId(user.getId());
                folder.setOwnerName(user.getRealName());
                folder.setDeptId(user.getDeptId());
                folder.setDeleted(0);
                folder.setCreatedAt(LocalDateTime.now());
                folder.setUpdatedAt(LocalDateTime.now());
                
                folderMapper.insert(folder);
                
                // 更新 level_code
                String levelCode = parentId == 0L 
                    ? "0/" + folder.getId() 
                    : buildLevelCode(parentId, folder.getId());
                folder.setLevelCode(levelCode);
                folderMapper.updateById(folder);

                // 授予创建者权限
                permissionService.grantOwnerPermission(FilePermissionService.TARGET_FOLDER, folder.getId(), user);

                parentId = folder.getId();
                folderCache.put(pathKey, parentId);
                log.info("[MinIO同步] 创建文件夹: {} (id={})", pathKey, parentId);
            }
        }

        return parentId;
    }

    private String buildLevelCode(Long parentId, Long folderId) {
        FileFolder parent = folderMapper.selectById(parentId);
        if (parent == null || parent.getLevelCode() == null) return "0/" + folderId;
        return parent.getLevelCode() + "/" + folderId;
    }

    /**
     * 获取MinIO统计信息
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        try {
            Map<String, Object> stats = new HashMap<>();
            int totalFiles = 0;
            long totalSize = 0;
            Set<String> directories = new HashSet<>();

            Iterable<io.minio.Result<Item>> results = minioClient.listObjects(
                ListObjectsArgs.builder()
                    .bucket(minioConfig.getBucket())
                    .recursive(true)
                    .build()
            );

            for (io.minio.Result<Item> result : results) {
                Item item = result.get();
                if (!item.isDir()) {
                    totalFiles++;
                    totalSize += item.size();
                    String path = item.objectName();
                    int lastSlash = path.lastIndexOf('/');
                    if (lastSlash > 0) {
                        directories.add(path.substring(0, lastSlash));
                    }
                }
            }

            stats.put("totalFiles", totalFiles);
            stats.put("totalSize", totalSize);
            stats.put("totalSizeStr", formatSize(totalSize));
            stats.put("directoryCount", directories.size());
            stats.put("bucket", minioConfig.getBucket());

            return Result.success(stats);
        } catch (Exception e) {
            return Result.error("获取统计信息失败: " + e.getMessage());
        }
    }

    /**
     * 同步当前用户MinIO目录下的文件到数据库（fileshare/{oaUserId}_{username}/）
     */
    @PostMapping("/sync-my-files")
    public Result<Map<String, Object>> syncMyFiles() {
        SysUser user = currentUser();
        folderCache.clear();

        Long oaId = user.getOaUserId() != null ? user.getOaUserId() : user.getId();
        String userDir = oaId + "_" + user.getUsername();
        String prefix = "fileshare/" + userDir + "/";

        int successCount = 0;
        int skipCount = 0;
        int failCount = 0;

        try {
            Iterable<io.minio.Result<Item>> results = minioClient.listObjects(
                ListObjectsArgs.builder()
                    .bucket(minioConfig.getBucket())
                    .prefix(prefix)
                    .recursive(true)
                    .build()
            );

            for (io.minio.Result<Item> result : results) {
                Item item = result.get();
                if (item.isDir()) continue;

                String objectName = item.objectName();
                // 跳过目录占位文件
                if (objectName.endsWith("/.keep") || objectName.endsWith("/.gitkeep")) {
                    continue;
                }
                if (fileInfoService.existsByStoragePath(objectName)) {
                    skipCount++;
                    continue;
                }

                try {
                    String fileName = getDisplayName(objectName);
                    // 去掉前缀 fileshare/{userDir}/ 后的相对路径作为文件夹结构
                    String relativePath = objectName.substring(prefix.length());
                    String dirPath = getDirectoryPath(relativePath);
                    Long folderId = 0L;
                    if (dirPath != null && !dirPath.isEmpty()) {
                        folderId = getOrCreateFolderByPath(dirPath, user);
                    }

                    long fileSize = item.size();
                    String fileExt = "";
                    int dotIdx = fileName.lastIndexOf('.');
                    if (dotIdx > 0) {
                        fileExt = fileName.substring(dotIdx + 1).toLowerCase();
                    }

                    FileInfo info = new FileInfo();
                    info.setFileName(fileName);
                    info.setStoragePath(objectName);
                    info.setStorageBucket(minioConfig.getBucket());
                    info.setFileSize(fileSize);
                    info.setFileExt(fileExt);
                    info.setFolderId(folderId);
                    info.setUploaderId(user.getId());
                    info.setUploaderName(user.getRealName());
                    info.setDeptId(user.getDeptId());
                    info.setStatus(1);
                    info.setDeleted(0);
                    info.setVersion(1);
                    info.setDownloadCount(0);
                    info.setViewCount(0);
                    info.setFileSizeStr(FileStorageService.formatSize(fileSize));
                    info.setCreatedAt(LocalDateTime.now());
                    info.setUpdatedAt(LocalDateTime.now());

                    fileInfoService.save(info);
                    permissionService.grantOwnerPermission(1, info.getId(), user);
                    successCount++;
                    log.info("[同步] 导入成功: {}", objectName);
                } catch (Exception e) {
                    failCount++;
                    log.error("[同步] 导入失败: {} - {}", objectName, e.getMessage());
                }
            }

            Map<String, Object> resultMap = new HashMap<>();
            resultMap.put("successCount", successCount);
            resultMap.put("skipCount", skipCount);
            resultMap.put("failCount", failCount);
            resultMap.put("userDir", prefix);

            return Result.success(
                String.format("同步完成：成功 %d 个，跳过 %d 个，失败 %d 个", successCount, skipCount, failCount),
                resultMap
            );
        } catch (Exception e) {
            log.error("[同步] 失败: {}", e.getMessage());
            return Result.error("同步失败: " + e.getMessage());
        }
    }

    /**
     * 根据已有文件的 storage_path 重建本地文件夹结构，并更新 file_info 的 folder_id
     */
    @PostMapping("/rebuild-folders")
    public Result<Map<String, Object>> rebuildFolders() {
        SysUser user = currentUser();
        folderCache.clear();

        List<FileInfo> allFiles = fileInfoService.list(
            new LambdaQueryWrapper<FileInfo>().eq(FileInfo::getDeleted, 0).eq(FileInfo::getStatus, 1)
        );

        int updatedCount = 0;
        int createdFolders = 0;

        for (FileInfo file : allFiles) {
            String storagePath = file.getStoragePath();
            if (storagePath == null || storagePath.isEmpty()) continue;

            String dirPath = getDirectoryPath(storagePath);
            if (dirPath == null || dirPath.isEmpty()) continue;

            boolean folderExisted = folderCache.containsKey(dirPath);
            Long folderId = getOrCreateFolderByPath(dirPath, user);
            if (!folderExisted && folderCache.containsKey(dirPath)) createdFolders++;

            if (!folderId.equals(file.getFolderId())) {
                file.setFolderId(folderId);
                file.setUpdatedAt(LocalDateTime.now());
                fileInfoService.updateById(file);
                updatedCount++;
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("updatedFiles", updatedCount);
        result.put("createdFolders", createdFolders);
        return Result.success(String.format("重建完成：创建文件夹 %d 个，更新文件 %d 个", createdFolders, updatedCount), result);
    }

    private String getDisplayName(String fullPath) {
        if (fullPath == null) return "";
        String[] parts = fullPath.split("/");
        String raw = fullPath;
        for (int i = parts.length - 1; i >= 0; i--) {
            if (!parts[i].isEmpty()) { raw = parts[i]; break; }
        }
        // 去掉上传时加的时间戳前缀，格式：数字_原始文件名
        if (raw.matches("^\\d{10,}_.*")) {
            int idx = raw.indexOf('_');
            if (idx > 0 && idx < raw.length() - 1) {
                return raw.substring(idx + 1);
            }
        }
        return raw;
    }

    private String getDirectoryPath(String fullPath) {
        if (fullPath == null) return "";
        int lastSlash = fullPath.lastIndexOf('/');
        if (lastSlash <= 0) return "";
        return fullPath.substring(0, lastSlash);
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
    }
}
