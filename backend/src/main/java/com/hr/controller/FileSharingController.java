package com.hr.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hr.common.Result;
import com.hr.entity.*;
import com.hr.mapper.FileShareDismissMapper;
import com.hr.mapper.FileVersionMapper;
import com.hr.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RestController
@RequestMapping("/api/files")
public class FileSharingController {

    @Autowired private FileInfoService fileInfoService;
    @Autowired private FileStorageService storageService;
    @Autowired private FilePermissionService permissionService;
    @Autowired private FileVersionMapper versionMapper;
    @Autowired private UserService userService;
    @Autowired private FileFolderService folderService;
    @Autowired private FileShareDismissMapper dismissMapper;

    private SysUser currentUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userService.getByUsername(username);
    }

    @PostMapping("/upload")
    public Result<FileInfo> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folderId", defaultValue = "0") Long folderId,
            @RequestParam(value = "description", required = false) String description) {
        try {
            FileInfo info = fileInfoService.upload(file, folderId, description, currentUser(), 1);
            return Result.success(info);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 上传文件到共享文件夹（被授权can_upload的用户）
     */
    @PostMapping("/upload-to-shared-folder")
    public Result<FileInfo> uploadToSharedFolder(
            @RequestParam("file") MultipartFile file,
            @RequestParam("folderId") Long folderId,
            @RequestParam(value = "description", required = false) String description) {
        try {
            SysUser user = currentUser();
            if (!permissionService.hasFolderPermission(folderId, user, "can_upload")) {
                return Result.error(403, "无上传权限");
            }
            FileInfo info = fileInfoService.upload(file, folderId, description, user, 1);
            return Result.success(info);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/upload-dept")
    public Result<FileInfo> uploadDeptFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "deptName", required = false) String deptName,
            @RequestParam(value = "subPath", required = false) String subPath) {
        try {
            SysUser user = currentUser();
            FileInfo info = fileInfoService.uploadDept(file, description, user, deptName, subPath);
            return Result.success(info);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/upload-company")
    public Result<FileInfo> uploadCompanyFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "subPath", required = false) String subPath) {
        try {
            SysUser user = currentUser();
            if (user.getRoleId() == null || user.getRoleId() != 1) {
                return Result.error(403, "仅管理员可上传公司文件");
            }
            FileInfo info = fileInfoService.uploadCompany(file, description, user, subPath);
            return Result.success(info);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/import")
    public Result<Map<String, Object>> importFiles(
            @RequestParam("files") MultipartFile[] files,
            @RequestParam(value = "folderId", defaultValue = "0") Long folderId) {
        SysUser user = currentUser();
        int success = 0, fail = 0;
        for (MultipartFile file : files) {
            try {
                fileInfoService.upload(file, folderId, null, user, 1);
                success++;
            } catch (Exception e) {
                fail++;
            }
        }
        Map<String, Object> data = new HashMap<>();
        data.put("successCount", success);
        data.put("failCount", fail);
        return Result.success("导入完成", data);
    }

    @PostMapping("/{id}/version")
    public Result<FileInfo> uploadVersion(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "remark", required = false) String remark) {
        try {
            FileInfo info = fileInfoService.uploadNewVersion(id, file, remark, currentUser());
            return Result.success(info);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<IPage<FileInfo>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long folderId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String fileExt,
            @RequestParam(required = false) String uploaderName,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String deptFolder,
            @RequestParam(required = false) String companyFolder,
            @RequestParam(required = false) String trashPath,
            @RequestParam(required = false) String viewMode) {
        SysUser user = currentUser();
        if ("trash".equals(viewMode)) {
            return Result.success(fileInfoService.pageTrash(page, size, user, trashPath));
        }
        if ("shared".equals(viewMode)) {
            if (folderId != null && folderId > 0) {
                if (permissionService.hasFolderPermission(folderId, user, "can_view"))
                    return Result.success(fileInfoService.pageFilesInSharedFolder(page, size, folderId, user, keyword, fileExt));
                return Result.error(403, "无权访问该文件夹");
            }
            return Result.success(fileInfoService.pageSharedToMe(page, size, user, keyword, fileExt));
        }
        if ("dept".equals(viewMode)) return Result.success(fileInfoService.pageDeptFiles(page, size, user, deptFolder, keyword, fileExt));
        if ("company".equals(viewMode)) return Result.success(fileInfoService.pageCompanyFiles(page, size, user, keyword, fileExt, companyFolder));

        boolean hasAdvancedSearch = (uploaderName != null && !uploaderName.isEmpty())
                || (startDate != null && !startDate.isEmpty())
                || (endDate != null && !endDate.isEmpty());
        if (hasAdvancedSearch) {
            return Result.success(fileInfoService.searchMyFiles(page, size, folderId, keyword, fileExt, uploaderName, startDate, endDate, user));
        }
        IPage<FileInfo> result = fileInfoService.pageMyFiles(page, size, folderId, keyword, fileExt, user);
        return Result.success(result);
    }

    @GetMapping("/dept-folders")
    public Result<List<Map<String, Object>>> deptFolders() {
        SysUser user = currentUser();
        return Result.success(fileInfoService.listDeptFolders(user));
    }

    @GetMapping("/dept-subfolders")
    public Result<List<Map<String, Object>>> deptSubfolders(@RequestParam String folderPath) {
        List<Map<String, Object>> subs = fileInfoService.listDeptSubfolders(folderPath);
        return Result.success(subs);
    }

    @GetMapping("/company-subfolders")
    public Result<List<Map<String, Object>>> companySubfolders(@RequestParam(required = false) String folderPath) {
        List<Map<String, Object>> subs = fileInfoService.listCompanySubfolders(folderPath);
        return Result.success(subs);
    }

    @GetMapping("/trash-subfolders")
    public Result<List<Map<String, Object>>> trashSubfolders(@RequestParam(required = false) String folderPath) {
        SysUser user = currentUser();
        List<Map<String, Object>> subs = fileInfoService.listTrashSubfolders(folderPath, user);
        return Result.success(subs);
    }

    @GetMapping("/shared-folders")
    public Result<List<FileFolder>> sharedFolders(@RequestParam(required = false) Long parentId) {
        SysUser user = currentUser();
        if (parentId != null && parentId > 0) {
            if (permissionService.hasFolderPermission(parentId, user, "can_view")) {
                List<FileFolder> folders = folderService.getSubFolders(parentId, user);
                return Result.success(folders);
            }
            return Result.error(403, "无权访问该文件夹");
        }
        List<FileFolder> folders = folderService.getSharedToMe(user);
        return Result.success(folders);
    }

    @GetMapping("/{id}")
    public Result<FileInfo> detail(@PathVariable Long id) {
        FileInfo info = fileInfoService.getById(id);
        if (info == null || info.getDeleted() == 1) return Result.error("文件不存在");
        SysUser user = currentUser();
        if (!permissionService.hasFilePermission(id, user, "can_view") && !info.getUploaderId().equals(user.getId()))
            return Result.error(403, "无查看权限");
        fileInfoService.recordView(id, user);
        return Result.success(info);
    }

    @GetMapping("/{id}/preview-url")
    public Result<String> previewUrl(@PathVariable Long id) {
        SysUser user = currentUser();
        FileInfo info = fileInfoService.getById(id);
        if (info == null) return Result.error("文件不存在");
        boolean scopeOpen = info.getScope() != null && (info.getScope() == 2 || info.getScope() == 3);
        if (!scopeOpen && !permissionService.hasFilePermission(id, user, "can_view") && !info.getUploaderId().equals(user.getId()))
            return Result.error(403, "无预览权限");
        try {
            String url = storageService.getPresignedUrl(info.getStoragePath());
            fileInfoService.recordView(id, user);
            return Result.success(url);
        } catch (Exception e) {
            return Result.error("获取预览URL失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/download-url")
    public Result<String> downloadUrl(@PathVariable Long id) {
        SysUser user = currentUser();
        FileInfo info = fileInfoService.getById(id);
        if (info == null) return Result.error("文件不存在");
        boolean scopeOpen = info.getScope() != null && (info.getScope() == 2 || info.getScope() == 3);
        if (!scopeOpen && !permissionService.hasFilePermission(id, user, "can_download") && !info.getUploaderId().equals(user.getId()))
            return Result.error(403, "无下载权限");
        try {
            String url = storageService.getPresignedDownloadUrl(info.getStoragePath(), info.getFileName());
            fileInfoService.recordDownload(id, user);
            return Result.success(url);
        } catch (Exception e) {
            return Result.error("获取下载URL失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/download")
    public void download(@PathVariable Long id, HttpServletResponse response) throws Exception {
        SysUser user = currentUser();
        FileInfo info = fileInfoService.getById(id);
        if (info == null || info.getDeleted() == 1) { response.setStatus(404); return; }
        boolean scopeOpen = info.getScope() != null && (info.getScope() == 2 || info.getScope() == 3);
        if (!scopeOpen && !info.getUploaderId().equals(user.getId()) && !permissionService.hasFilePermission(id, user, "can_download")) {
            response.setStatus(403); return;
        }
        String encodedName = URLEncoder.encode(info.getFileName(), StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType(info.getMimeType() != null ? info.getMimeType() : "application/octet-stream");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedName);
        try (InputStream is = storageService.getObject(info.getStoragePath())) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = is.read(buf)) != -1) response.getOutputStream().write(buf, 0, len);
        }
        fileInfoService.recordDownload(id, user);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            fileInfoService.moveToTrash(id, currentUser());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/restore")
    public Result<Void> restore(@PathVariable Long id) {
        try {
            fileInfoService.restore(id, currentUser());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/rename")
    public Result<Void> rename(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try {
            fileInfoService.renameFile(id, body.get("fileName"), currentUser());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}/permanent")
    public Result<Void> permanentDelete(@PathVariable Long id) {
        try {
            fileInfoService.permanentDelete(id, currentUser());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/favorite")
    public Result<Boolean> toggleFavorite(@PathVariable Long id,
            @RequestParam(value = "targetType", defaultValue = "1") Integer targetType) {
        try {
            boolean result = fileInfoService.toggleFavorite(id, targetType, currentUser());
            return Result.success(result ? "已收藏" : "已取消收藏", result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{id}/versions")
    public Result<List<FileVersion>> versions(@PathVariable Long id) {
        try {
            List<FileVersion> list = fileInfoService.getVersions(id, currentUser());
            return Result.success(list);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/rollback/{version}")
    public Result<Void> rollback(@PathVariable Long id, @PathVariable Integer version) {
        try {
            fileInfoService.rollback(id, version, currentUser());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/favorites")
    public Result<List<FileInfo>> favorites() {
        return Result.success(fileInfoService.getFavoriteFiles(currentUser()));
    }

    @GetMapping("/recent")
    public Result<List<FileInfo>> recent(@RequestParam(defaultValue = "20") int limit) {
        return Result.success(fileInfoService.getRecentFiles(currentUser(), limit));
    }

    /**
     * 批量删除（移至回收站）
     */
    @PostMapping("/batch/delete")
    public Result<Map<String, Object>> batchDelete(@RequestBody Map<String, List<Long>> body) {
        try {
            List<Long> ids = body.get("ids");
            if (ids == null || ids.isEmpty()) return Result.error("请选择要删除的文件");
            int count = fileInfoService.batchMoveToTrash(ids, currentUser());
            Map<String, Object> data = new HashMap<>();
            data.put("successCount", count);
            data.put("totalCount", ids.size());
            return Result.success("批量删除完成", data);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 按存储路径前缀删除文件夹（移至回收站）
     */
    @PostMapping("/delete-by-path")
    public Result<Map<String, Object>> deleteByPath(@RequestBody Map<String, Object> body) {
        try {
            String pathPrefix = body.get("pathPrefix") != null ? body.get("pathPrefix").toString() : null;
            if (pathPrefix == null || pathPrefix.isEmpty()) return Result.error("请指定要删除的文件夹路径");
            Object scopeObj = body.get("scope");
            int scope = scopeObj != null ? Integer.parseInt(scopeObj.toString()) : 0;
            SysUser user = currentUser();
            String fullPath = fileInfoService.resolveFullPathPrefix(pathPrefix, scope);
            int count = fileInfoService.moveToTrashByPathPrefix(fullPath, user);
            Map<String, Object> data = new HashMap<>();
            data.put("successCount", count);
            return Result.success("文件夹删除完成", data);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/restore-by-path")
    public Result<Map<String, Object>> restoreByPath(@RequestBody Map<String, String> body) {
        try {
            String pathPrefix = body.get("pathPrefix");
            if (pathPrefix == null || pathPrefix.isEmpty()) return Result.error("请指定路径");
            int count = fileInfoService.restoreByPathPrefix(pathPrefix, currentUser());
            Map<String, Object> data = new HashMap<>();
            data.put("successCount", count);
            return Result.success("恢复完成", data);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/permanent-delete-by-path")
    public Result<Map<String, Object>> permanentDeleteByPath(@RequestBody Map<String, String> body) {
        try {
            String pathPrefix = body.get("pathPrefix");
            if (pathPrefix == null || pathPrefix.isEmpty()) return Result.error("请指定路径");
            int count = fileInfoService.permanentDeleteByPathPrefix(pathPrefix, currentUser());
            Map<String, Object> data = new HashMap<>();
            data.put("successCount", count);
            return Result.success("彻底删除完成", data);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量彻底删除
     */
    @PostMapping("/batch/permanent-delete")
    public Result<Map<String, Object>> batchPermanentDelete(@RequestBody Map<String, List<Long>> body) {
        try {
            List<Long> ids = body.get("ids");
            if (ids == null || ids.isEmpty()) return Result.error("请选择要删除的文件");
            int count = fileInfoService.batchPermanentDelete(ids, currentUser());
            Map<String, Object> data = new HashMap<>();
            data.put("successCount", count);
            data.put("totalCount", ids.size());
            return Result.success("批量彻底删除完成", data);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量移动
     */
    @PostMapping("/batch/move")
    public Result<Map<String, Object>> batchMove(@RequestBody Map<String, Object> body) {
        try {
            @SuppressWarnings("unchecked")
            List<Integer> rawIds = (List<Integer>) body.get("ids");
            Long targetFolderId = body.get("targetFolderId") != null ? Long.valueOf(body.get("targetFolderId").toString()) : 0L;
            if (rawIds == null || rawIds.isEmpty()) return Result.error("请选择要移动的文件");
            java.util.List<Long> ids = new java.util.ArrayList<>();
            for (Integer rawId : rawIds) ids.add(rawId.longValue());
            int count = fileInfoService.batchMoveFiles(ids, targetFolderId, currentUser());
            Map<String, Object> data = new HashMap<>();
            data.put("successCount", count);
            data.put("totalCount", rawIds.size());
            return Result.success("批量移动完成", data);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 复制文件/文件夹到部门文件/公司文件
     */
    @PostMapping("/copy-to-scope")
    public Result<?> copyToScope(@RequestBody Map<String, Object> body) {
        try {
            SysUser user = currentUser();
            boolean isAdmin = user.getRoleId() != null && user.getRoleId() == 1;
            @SuppressWarnings("unchecked")
            List<Integer> rawIds = body.get("ids") != null ? (List<Integer>) body.get("ids") : new java.util.ArrayList<>();
            @SuppressWarnings("unchecked")
            List<Integer> folderIds = body.get("folderIds") != null ? (List<Integer>) body.get("folderIds") : new java.util.ArrayList<>();
            Integer scope = (Integer) body.get("scope");
            String deptName = (String) body.get("deptName");
            if (rawIds.isEmpty() && folderIds.isEmpty()) return Result.error("请选择文件或文件夹");
            if (scope == null || (scope != 2 && scope != 3)) return Result.error("无效的scope值");
            if (scope == 3 && !isAdmin) return Result.error(403, "复制到公司文件仅管理员可执行");
            if (scope == 2 && (deptName == null || deptName.isEmpty())) return Result.error("请选择目标部门");
            int count = 0;
            if (!rawIds.isEmpty()) {
                count += fileInfoService.copyFilesToScope(rawIds, scope, deptName, user);
            }
            if (!folderIds.isEmpty()) {
                count += fileInfoService.copyFoldersToScope(folderIds, scope, deptName, user);
            }
            return Result.success("已复制 " + count + " 个文件");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量下载（打包为ZIP）
     */
    @PostMapping("/batch/download")
    public void batchDownload(@RequestBody Map<String, List<Long>> body, HttpServletResponse response) throws Exception {
        List<Long> ids = body.get("ids");
        if (ids == null || ids.isEmpty()) { response.setStatus(400); return; }
        if (ids.size() > 50) { response.setStatus(400); response.getWriter().write("最多同时下载50个文件"); return; }
        SysUser user = currentUser();
        response.setContentType("application/zip");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + URLEncoder.encode("批量下载.zip", StandardCharsets.UTF_8));
        try (ZipOutputStream zos = new ZipOutputStream(response.getOutputStream())) {
            for (Long id : ids) {
                FileInfo info = fileInfoService.getById(id);
                if (info == null || info.getDeleted() == 1) continue;
                if (!info.getUploaderId().equals(user.getId()) && !permissionService.hasFilePermission(id, user, "can_download")) continue;
                try (InputStream is = storageService.getObject(info.getStoragePath())) {
                    zos.putNextEntry(new ZipEntry(info.getFileName()));
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = is.read(buf)) != -1) zos.write(buf, 0, len);
                    zos.closeEntry();
                } catch (Exception e) {
                    // skip failed file
                }
            }
        }
    }

    /**
     * 更新文件标签
     */
    @PutMapping("/{id}/tags")
    public Result<Void> updateTags(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try {
            fileInfoService.updateTags(id, body.get("tagIds"), currentUser());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取用户存储空间使用情况
     */
    @GetMapping("/storage-info")
    public Result<Map<String, Object>> storageInfo() {
        SysUser user = currentUser();
        long used = folderService.getUsedStorage(user.getId());
        long quota = 5L * 1024 * 1024 * 1024; // 5GB default
        Map<String, Object> data = new HashMap<>();
        data.put("used", used);
        data.put("usedStr", FileStorageService.formatSize(used));
        data.put("quota", quota);
        data.put("quotaStr", FileStorageService.formatSize(quota));
        data.put("percentage", quota > 0 ? Math.round(used * 100.0 / quota) : 0);
        return Result.success(data);
    }

    /**
     * 从共享列表中移除（隐藏共享项，不影响原文件）
     * targetType: 1=file, 2=folder
     */
    @PostMapping("/shared/dismiss")
    public Result<Void> dismissShared(@RequestBody Map<String, Object> body) {
        try {
            SysUser user = currentUser();
            Integer targetType = Integer.valueOf(body.get("targetType").toString());
            Long targetId = Long.valueOf(body.get("targetId").toString());
            if (dismissMapper.countByUserAndTarget(user.getId(), targetType, targetId) == 0) {
                FileShareDismiss dismiss = new FileShareDismiss();
                dismiss.setUserId(user.getId());
                dismiss.setTargetType(targetType);
                dismiss.setTargetId(targetId);
                dismiss.setCreatedAt(LocalDateTime.now());
                dismissMapper.insert(dismiss);
            }
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量从共享列表中移除
     */
    @PostMapping("/shared/batch-dismiss")
    public Result<Map<String, Object>> batchDismissShared(@RequestBody Map<String, Object> body) {
        try {
            SysUser user = currentUser();
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");
            int count = 0;
            for (Map<String, Object> item : items) {
                Integer targetType = Integer.valueOf(item.get("targetType").toString());
                Long targetId = Long.valueOf(item.get("targetId").toString());
                if (dismissMapper.countByUserAndTarget(user.getId(), targetType, targetId) == 0) {
                    FileShareDismiss dismiss = new FileShareDismiss();
                    dismiss.setUserId(user.getId());
                    dismiss.setTargetType(targetType);
                    dismiss.setTargetId(targetId);
                    dismiss.setCreatedAt(LocalDateTime.now());
                    dismissMapper.insert(dismiss);
                    count++;
                }
            }
            Map<String, Object> data = new HashMap<>();
            data.put("count", count);
            return Result.success("已从共享列表移除", data);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 在公司文件或部门文件中新建文件夹
     * scope: 2=部门, 3=公司
     */
    @PostMapping("/create-scope-folder")
    public Result<Void> createScopeFolder(@RequestBody Map<String, String> body) {
        try {
            SysUser user = currentUser();
            String scopeStr = body.get("scope");
            String folderName = body.get("folderName");
            String parentPath = body.get("parentPath");
            String deptName = body.get("deptName");
            if (scopeStr == null) return Result.error("缺少scope参数");
            int scope = Integer.parseInt(scopeStr);
            if (scope == 3 && (user.getRoleId() == null || user.getRoleId() != 1)) {
                return Result.error(403, "仅管理员可在公司文件中新建文件夹");
            }
            fileInfoService.createScopeFolder(scope, folderName, parentPath, deptName, user);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @Autowired private com.hr.mapper.FileInfoMapper fileInfoMapper;
}
