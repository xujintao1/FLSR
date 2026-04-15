package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.FileAuditLog;
import com.hr.entity.FileFavorite;
import com.hr.entity.FileFolder;
import com.hr.entity.FileInfo;
import com.hr.entity.FileVersion;
import com.hr.entity.SysUser;
import com.hr.mapper.FileAuditLogMapper;
import com.hr.mapper.FileFavoriteMapper;
import com.hr.mapper.FileFolderMapper;
import com.hr.mapper.FileInfoMapper;
import com.hr.mapper.FileVersionMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
public class FileInfoService extends ServiceImpl<FileInfoMapper, FileInfo> {

    @Autowired private FileInfoMapper fileInfoMapper;
    @Autowired private FileVersionMapper versionMapper;
    @Autowired private FileAuditLogMapper auditMapper;
    @Autowired private FileFavoriteMapper favoriteMapper;
    @Autowired private FileStorageService storageService;
    @Autowired private FilePermissionService permissionService;
    @Autowired private FileFolderMapper folderMapper;
    @Autowired private UserService userService;
    @Autowired private OaApiClient oaApiClient;
    @Value("${minio.files-path:fileshare}")
    private String filesPath;

    public String getFilesPath() { return filesPath; }

    public boolean existsByStoragePath(String storagePath) {
        return fileInfoMapper.selectCount(new LambdaQueryWrapper<FileInfo>().eq(FileInfo::getStoragePath, storagePath).eq(FileInfo::getDeleted, 0)) > 0;
    }

    private String buildUserDir(SysUser user) {
        Long oaId = user.getOaUserId() != null ? user.getOaUserId() : user.getId();
        String name = user.getUsername() != null ? user.getUsername() : "unknown";
        return oaId + "_" + name;
    }

    @SuppressWarnings("unchecked")
    private String resolveOaDeptName(SysUser user) {
        Long oaDeptId = user.getOaDeptId();
        if (oaDeptId != null) {
            try {
                List<Map<String, Object>> deptTree = oaApiClient.getOaDeptTree();
                String found = findDeptNameInTree(deptTree, oaDeptId);
                if (found != null && !found.isEmpty()) {
                    log.info("[resolveOaDeptName] user={}, oaDeptId={}, deptName={}", user.getUsername(), oaDeptId, found);
                    return found;
                }
            } catch (Exception e) {
                log.warn("[resolveOaDeptName] OA dept tree failed: {}", e.getMessage());
            }
        }
        return user.getDeptName();
    }

    @SuppressWarnings("unchecked")
    private String findDeptNameInTree(List<Map<String, Object>> tree, Long targetId) {
        if (tree == null) return null;
        for (Map<String, Object> dept : tree) {
            Object id = dept.get("id");
            if (id != null && Long.valueOf(id.toString()).equals(targetId)) {
                Object name = dept.get("deptName");
                if (name == null) name = dept.get("name");
                return name != null ? name.toString() : null;
            }
            Object children = dept.get("children");
            if (children instanceof List) {
                String found = findDeptNameInTree((List<Map<String, Object>>) children, targetId);
                if (found != null) return found;
            }
        }
        return null;
    }

    private String resolveStorageUserDir(Long folderId, SysUser uploader) {
        return buildUserDir(uploader);
    }

    @Transactional
    public FileInfo uploadDept(MultipartFile file, String description, SysUser uploader, String targetDeptName, String subPath) throws Exception {
        String deptName = targetDeptName;
        if (deptName == null || deptName.isEmpty()) {
            deptName = resolveOaDeptName(uploader);
        }
        if (deptName == null || deptName.isEmpty()) deptName = "default";
        String userDir = "dept/" + deptName;
        String folderPath = subPath != null && !subPath.isEmpty() ? subPath : null;
        String objectName = storageService.upload(file, userDir, folderPath);
        String ext = extractExt(file.getOriginalFilename());

        FileInfo info = new FileInfo();
        info.setFolderId(null);
        info.setFileName(file.getOriginalFilename());
        info.setFileExt(ext);
        info.setFileSize(file.getSize());
        info.setMimeType(file.getContentType());
        info.setStorageBucket(null);
        info.setStoragePath(objectName);
        info.setVersion(1);
        info.setUploaderId(uploader.getId());
        info.setUploaderName(uploader.getRealName());
        info.setDeptId(uploader.getOaDeptId() != null ? uploader.getOaDeptId() : uploader.getDeptId());
        info.setDeptName(deptName);
        info.setDescription(description);
        info.setDownloadCount(0);
        info.setViewCount(0);
        info.setScope(2);
        info.setStatus(1);
        info.setDeleted(0);
        info.setCreatedAt(LocalDateTime.now());
        info.setUpdatedAt(LocalDateTime.now());
        info.setFileSizeStr(FileStorageService.formatSize(file.getSize()));
        fileInfoMapper.insert(info);

        FileVersion version = new FileVersion();
        version.setFileId(info.getId());
        version.setVersion(1);
        version.setFileName(file.getOriginalFilename());
        version.setFileSize(file.getSize());
        version.setStoragePath(objectName);
        version.setUploaderId(uploader.getId());
        version.setUploaderName(uploader.getRealName());
        version.setRemark("initial version");
        version.setCreatedAt(LocalDateTime.now());
        versionMapper.insert(version);

        permissionService.grantOwnerPermission(FilePermissionService.TARGET_FILE, info.getId(), uploader);
        auditAsync("upload", 1, info.getId(), info.getFileName(), uploader, "dept: " + deptName);
        return info;
    }

    @Transactional
    public FileInfo uploadCompany(MultipartFile file, String description, SysUser uploader, String subPath) throws Exception {
        String userDir = "company";
        String folderPath = subPath != null && !subPath.isEmpty() ? subPath : null;
        String objectName = storageService.upload(file, userDir, folderPath);
        String ext = extractExt(file.getOriginalFilename());

        FileInfo info = new FileInfo();
        info.setFolderId(null);
        info.setFileName(file.getOriginalFilename());
        info.setFileExt(ext);
        info.setFileSize(file.getSize());
        info.setMimeType(file.getContentType());
        info.setStorageBucket(null);
        info.setStoragePath(objectName);
        info.setVersion(1);
        info.setUploaderId(uploader.getId());
        info.setUploaderName(uploader.getRealName());
        info.setDeptId(uploader.getOaDeptId() != null ? uploader.getOaDeptId() : uploader.getDeptId());
        info.setDeptName(uploader.getDeptName());
        info.setDescription(description);
        info.setDownloadCount(0);
        info.setViewCount(0);
        info.setScope(3);
        info.setStatus(1);
        info.setDeleted(0);
        info.setCreatedAt(LocalDateTime.now());
        info.setUpdatedAt(LocalDateTime.now());
        info.setFileSizeStr(FileStorageService.formatSize(file.getSize()));
        fileInfoMapper.insert(info);

        FileVersion version = new FileVersion();
        version.setFileId(info.getId());
        version.setVersion(1);
        version.setFileName(file.getOriginalFilename());
        version.setFileSize(file.getSize());
        version.setStoragePath(objectName);
        version.setUploaderId(uploader.getId());
        version.setUploaderName(uploader.getRealName());
        version.setRemark("initial version");
        version.setCreatedAt(LocalDateTime.now());
        versionMapper.insert(version);

        permissionService.grantOwnerPermission(FilePermissionService.TARGET_FILE, info.getId(), uploader);
        auditAsync("upload", 1, info.getId(), info.getFileName(), uploader, "company");
        return info;
    }

    @Transactional
    public FileInfo upload(MultipartFile file, Long folderId, String description, SysUser uploader, Integer scope) throws Exception {
        int s = scope != null ? scope : 1;
        String userDir;
        String folderPath;
        if (s == 3) {
            userDir = "company";
            folderPath = null;
        } else if (s == 2) {
            String deptName = resolveOaDeptName(uploader);
            if (deptName == null || deptName.isEmpty()) deptName = "default";
            userDir = "dept/" + deptName;
            folderPath = null;
        } else {
            userDir = resolveStorageUserDir(folderId, uploader);
            folderPath = buildFolderNamePath(folderId);
        }
        String objectName = storageService.upload(file, userDir, folderPath);
        String ext = extractExt(file.getOriginalFilename());

        FileInfo info = new FileInfo();
        info.setFolderId(folderId);
        info.setFileName(file.getOriginalFilename());
        info.setFileExt(ext);
        info.setFileSize(file.getSize());
        info.setMimeType(file.getContentType());
        info.setStorageBucket(null);
        info.setStoragePath(objectName);
        info.setVersion(1);
        info.setUploaderId(uploader.getId());
        info.setUploaderName(uploader.getRealName());
        info.setDeptId(uploader.getOaDeptId() != null ? uploader.getOaDeptId() : uploader.getDeptId());
        if (s == 2) {
            String resolvedDeptName = resolveOaDeptName(uploader);
            info.setDeptName(resolvedDeptName != null ? resolvedDeptName : "");
        } else {
            info.setDeptName(uploader.getDeptName());
        }
        info.setDescription(description);
        info.setDownloadCount(0);
        info.setViewCount(0);
        info.setScope(scope != null ? scope : 1);
        info.setStatus(1);
        info.setDeleted(0);
        info.setCreatedAt(LocalDateTime.now());
        info.setUpdatedAt(LocalDateTime.now());
        info.setFileSizeStr(FileStorageService.formatSize(file.getSize()));
        fileInfoMapper.insert(info);

        FileVersion version = new FileVersion();
        version.setFileId(info.getId());
        version.setVersion(1);
        version.setFileName(file.getOriginalFilename());
        version.setFileSize(file.getSize());
        version.setStoragePath(objectName);
        version.setUploaderId(uploader.getId());
        version.setUploaderName(uploader.getRealName());
        version.setRemark("initial version");
        version.setCreatedAt(LocalDateTime.now());
        versionMapper.insert(version);

        permissionService.grantOwnerPermission(FilePermissionService.TARGET_FILE, info.getId(), uploader);
        auditAsync("upload", 1, info.getId(), info.getFileName(), uploader, null);
        return info;
    }

    @Transactional
    public FileInfo uploadNewVersion(Long fileId, MultipartFile file, String remark, SysUser uploader) throws Exception {
        FileInfo info = fileInfoMapper.selectById(fileId);
        if (info == null || info.getDeleted() == 1) throw new RuntimeException("file not found");
        // FIX: only owner can upload new version (non-owner should not modify original file)
        if (!info.getUploaderId().equals(uploader.getId())) throw new RuntimeException("only file owner can upload new version");

        String userDir = buildUserDir(uploader);
        String folderPath = buildFolderNamePath(info.getFolderId());
        String objectName = storageService.upload(file, userDir, folderPath);
        int newVersion = info.getVersion() + 1;

        FileVersion version = new FileVersion();
        version.setFileId(fileId);
        version.setVersion(newVersion);
        version.setFileName(file.getOriginalFilename());
        version.setFileSize(file.getSize());
        version.setStoragePath(objectName);
        version.setUploaderId(uploader.getId());
        version.setUploaderName(uploader.getRealName());
        version.setRemark(remark);
        version.setCreatedAt(LocalDateTime.now());
        versionMapper.insert(version);

        info.setVersion(newVersion);
        info.setStoragePath(objectName);
        info.setFileName(file.getOriginalFilename());
        info.setFileExt(extractExt(file.getOriginalFilename()));
        info.setFileSize(file.getSize());
        info.setUpdatedAt(LocalDateTime.now());
        fileInfoMapper.updateById(info);

        auditAsync("edit", 1, fileId, info.getFileName(), uploader, "upload new version v" + newVersion);
        return info;
    }

    // FIX BUG2: only owner can rename (non-owner renaming changes original MinIO path)
    @Transactional
    public void renameFile(Long fileId, String newName, SysUser user) {
        FileInfo info = fileInfoMapper.selectById(fileId);
        if (info == null || info.getDeleted() == 1) throw new RuntimeException("file not found");
        boolean isAdminRn = user.getRoleId() != null && user.getRoleId() == 1;
        boolean canManageScopedRn = isAdminRn && info.getScope() != null && (info.getScope() == 2 || info.getScope() == 3);
        boolean canEdit = info.getUploaderId().equals(user.getId())
                || canManageScopedRn
                || checkFolderOwner(info.getFolderId(), user.getId())
                || (info.getFolderId() != null && info.getFolderId() > 0 && permissionService.hasFolderPermission(info.getFolderId(), user, "can_edit"));
        if (!canEdit) throw new RuntimeException("no edit permission");
        if (newName == null || newName.trim().isEmpty()) throw new RuntimeException("file name cannot be empty");

        String cleanName = newName.trim();
        String oldName = info.getFileName();
        String oldPath = info.getStoragePath();
        String newPath = buildRenamedObjectPath(oldPath, cleanName);

        if (!oldPath.equals(newPath)) {
            try {
                storageService.move(oldPath, newPath);
            } catch (Exception e) {
                throw new RuntimeException("rename MinIO object failed: " + e.getMessage(), e);
            }
        }

        info.setFileName(cleanName);
        info.setFileExt(extractExt(cleanName));
        info.setStoragePath(newPath);
        info.setUpdatedAt(LocalDateTime.now());
        fileInfoMapper.updateById(info);

        FileVersion currentVersion = versionMapper.selectByFileIdAndVersion(fileId, info.getVersion());
        if (currentVersion != null) {
            currentVersion.setFileName(cleanName);
            currentVersion.setStoragePath(newPath);
            versionMapper.updateById(currentVersion);
        }

        auditAsync("rename", 1, fileId, cleanName, user, "from " + oldName + " to " + cleanName);
    }

    @Transactional
    public void permanentDelete(Long fileId, SysUser user) {
        FileInfo info = fileInfoMapper.selectById(fileId);
        if (info == null) throw new RuntimeException("file not found");
        boolean isAdminPD = user.getRoleId() != null && user.getRoleId() == 1;
        boolean canManageScopedPD = isAdminPD && info.getScope() != null && (info.getScope() == 2 || info.getScope() == 3);
        if (!info.getUploaderId().equals(user.getId()) && !canManageScopedPD) throw new RuntimeException("only uploader can permanently delete");

        Set<String> deletedPaths = new HashSet<>();
        List<FileVersion> vers = versionMapper.selectByFileId(fileId);
        for (FileVersion v : vers) {
            if (v.getStoragePath() != null && deletedPaths.add(v.getStoragePath())) {
                try { storageService.delete(v.getStoragePath()); } catch (Exception e) { log.error("[permanent-delete] MinIO version delete failed: {}", e.getMessage()); }
            }
        }
        if (info.getStoragePath() != null && deletedPaths.add(info.getStoragePath())) {
            try { storageService.delete(info.getStoragePath()); } catch (Exception e) { log.error("[permanent-delete] MinIO file delete failed: {}", e.getMessage()); }
        }

        versionMapper.delete(new LambdaQueryWrapper<FileVersion>().eq(FileVersion::getFileId, fileId));
        favoriteMapper.delete(new LambdaQueryWrapper<FileFavorite>().eq(FileFavorite::getTargetType, 1).eq(FileFavorite::getTargetId, fileId));
        permissionService.deleteByTarget(FilePermissionService.TARGET_FILE, fileId);
        fileInfoMapper.deleteById(fileId);
        auditAsync("permanent_delete", 1, fileId, info.getFileName(), user, null);
        log.info("[permanent-delete] file deleted: {} (id={})", info.getFileName(), fileId);
    }

    public IPage<FileInfo> pageFiles(int pageNum, int pageSize, Long folderId, String keyword, String fileExt, SysUser user) {
        Page<FileInfo> page = new Page<>(pageNum, pageSize);
        Long permDeptId = user.getOaDeptId() != null ? user.getOaDeptId() : user.getDeptId();
        IPage<FileInfo> result = fileInfoMapper.pageFiles(page, folderId, keyword, fileExt, user.getId(), permDeptId, user.getRoleId());
        result.getRecords().forEach(f -> fillPermission(f, user));
        return result;
    }

    public IPage<FileInfo> pageMyFiles(int pageNum, int pageSize, Long folderId, String keyword, String fileExt, SysUser user) {
        Page<FileInfo> page = new Page<>(pageNum, pageSize);
        boolean isFolderOwner = checkFolderOwner(folderId, user.getId());
        IPage<FileInfo> result = fileInfoMapper.pageMyFiles(page, user.getId(), folderId, keyword, fileExt, isFolderOwner);
        result.getRecords().forEach(f -> fillPermission(f, user));
        return result;
    }

    public IPage<FileInfo> searchMyFiles(int pageNum, int pageSize, Long folderId, String keyword, String fileExt,
                                          String uploaderName, String startDate, String endDate, SysUser user) {
        Page<FileInfo> page = new Page<>(pageNum, pageSize);
        boolean isFolderOwner = checkFolderOwner(folderId, user.getId());
        IPage<FileInfo> result = fileInfoMapper.searchMyFiles(page, user.getId(), folderId, keyword, fileExt, uploaderName, startDate, endDate, isFolderOwner);
        result.getRecords().forEach(f -> fillPermission(f, user));
        return result;
    }

    private boolean checkFolderOwner(Long folderId, Long userId) {
        if (folderId == null || folderId <= 0) return false;
        FileFolder folder = folderMapper.selectById(folderId);
        return folder != null && folder.getOwnerId().equals(userId);
    }

    public IPage<FileInfo> pageSharedToMe(int pageNum, int pageSize, SysUser user, String keyword, String fileExt) {
        Page<FileInfo> page = new Page<>(pageNum, pageSize);
        Long oaUserId = user.getOaUserId() != null ? user.getOaUserId() : user.getId();
        Long permDeptId = user.getOaDeptId() != null ? user.getOaDeptId() : user.getDeptId();
        IPage<FileInfo> result = fileInfoMapper.pageSharedToUser(page, oaUserId, permDeptId, user.getId(), keyword, fileExt);
        result.getRecords().forEach(f -> fillPermission(f, user));
        return result;
    }

    public IPage<FileInfo> pageFilesInSharedFolder(int pageNum, int pageSize, Long folderId, SysUser user, String keyword, String fileExt) {
        Page<FileInfo> page = new Page<>(pageNum, pageSize);
        IPage<FileInfo> result = fileInfoMapper.pageFilesInSharedFolder(page, folderId, keyword, fileExt);
        result.getRecords().forEach(f -> fillPermission(f, user));
        return result;
    }

    public IPage<FileInfo> pageCompanyFiles(int pageNum, int pageSize, SysUser user, String keyword, String fileExt, String companyFolder) {
        syncMinioToDb(filesPath + "/company/", 3);
        Page<FileInfo> page = new Page<>(pageNum, pageSize);
        String defaultPrefix = filesPath + "/company";
        String fullCompanyFolder = (companyFolder != null && !companyFolder.isEmpty()) ? defaultPrefix + "/" + companyFolder : null;
        IPage<FileInfo> result = fileInfoMapper.pageCompanyFiles(page, keyword, fileExt, fullCompanyFolder, defaultPrefix);
        result.getRecords().forEach(f -> fillPermission(f, user));
        return result;
    }

    public List<Map<String, Object>> listCompanySubfolders(String folderPath) {
        String prefix = filesPath + "/company";
        if (folderPath == null || folderPath.isEmpty()) {
            folderPath = prefix;
        } else if (!folderPath.startsWith(prefix)) {
            folderPath = prefix + "/" + folderPath;
        }
        List<Map<String, Object>> subs = fileInfoMapper.listCompanySubfolders(folderPath);
        return subs != null ? subs : new java.util.ArrayList<>();
    }

    public IPage<FileInfo> pageDeptFiles(int pageNum, int pageSize, SysUser user, String filterDeptFolder, String keyword, String fileExt) {
        if (filterDeptFolder != null && !filterDeptFolder.isEmpty()) {
            syncMinioToDb(filterDeptFolder + "/", 2);
        }
        Page<FileInfo> page = new Page<>(pageNum, pageSize);
        Long deptId = user.getOaDeptId() != null ? user.getOaDeptId() : user.getDeptId();
        boolean isAdmin = user.getRoleId() != null && user.getRoleId() == 1;
        IPage<FileInfo> result = fileInfoMapper.pageDeptFiles(page, deptId, filterDeptFolder, keyword, fileExt, isAdmin);
        result.getRecords().forEach(f -> fillPermission(f, user));
        return result;
    }

    private void syncMinioToDb(String prefix, int scope) {
        try {
            List<String> objectNames = storageService.listObjectNames(prefix);
            for (String objectName : objectNames) {
                if (objectName == null || objectName.endsWith("/")) continue;
                if (objectName.endsWith("/" + FOLDER_KEEP) || objectName.endsWith(FOLDER_KEEP)) continue;
                if (existsByStoragePath(objectName)) continue;
                String fileName = objectName.substring(objectName.lastIndexOf('/') + 1);
                int underscoreIdx = fileName.indexOf('_');
                String displayName = underscoreIdx > 0 ? fileName.substring(underscoreIdx + 1) : fileName;
                String ext = extractExt(displayName);
                long fileSize = storageService.getFileSize(objectName);
                String deptName = null;
                String deptRoot = filesPath + "/dept/";
                if (objectName.startsWith(deptRoot)) {
                    String remain = objectName.substring(deptRoot.length());
                    int slash = remain.indexOf('/');
                    if (slash > 0) deptName = remain.substring(0, slash);
                }
                FileInfo info = new FileInfo();
                info.setFileName(displayName);
                info.setFileExt(ext);
                info.setFileSize(fileSize);
                info.setFileSizeStr(FileStorageService.formatSize(fileSize));
                info.setMimeType(guessMimeType(ext));
                info.setStoragePath(objectName);
                info.setVersion(1);
                info.setUploaderId(1L);
                info.setUploaderName("系统同步");
                info.setDeptName(deptName);
                info.setDownloadCount(0);
                info.setViewCount(0);
                info.setScope(scope);
                info.setStatus(1);
                info.setDeleted(0);
                info.setCreatedAt(LocalDateTime.now());
                info.setUpdatedAt(LocalDateTime.now());
                fileInfoMapper.insert(info);
                log.info("[syncMinioToDb] 补建文件记录: {} -> id={}", objectName, info.getId());
            }
        } catch (Exception e) {
            log.warn("[syncMinioToDb] 同步失败: {}", e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listDeptFolders(SysUser user) {
        boolean isAdmin = user.getRoleId() != null && user.getRoleId() == 1;
        String deptRoot = filesPath + "/dept/";
        String currentDeptName = resolveOaDeptName(user);

        // 1. 从MinIO获取每个部门文件夹的文件数
        java.util.Map<String, Integer> folderCounts = new java.util.TreeMap<>();
        for (String objectName : storageService.listObjectNames(deptRoot)) {
            if (objectName == null || !objectName.startsWith(deptRoot) || objectName.equals(deptRoot)) continue;
            if (objectName.endsWith("/" + FOLDER_KEEP)) continue;
            String remain = objectName.substring(deptRoot.length());
            int slash = remain.indexOf('/');
            if (slash <= 0) continue;
            String deptName = remain.substring(0, slash);
            folderCounts.put(deptName, folderCounts.getOrDefault(deptName, 0) + 1);
        }

        // 2. 获取OA部门树
        List<Map<String, Object>> oaTree = oaApiClient.getOaDeptTree();
        if (oaTree == null || oaTree.isEmpty()) {
            // 降级：无OA树时按平铺返回
            List<Map<String, Object>> flat = new java.util.ArrayList<>();
            for (java.util.Map.Entry<String, Integer> entry : folderCounts.entrySet()) {
                if (!isAdmin && (currentDeptName == null || !entry.getKey().equals(currentDeptName))) continue;
                java.util.Map<String, Object> item = new java.util.LinkedHashMap<>();
                item.put("dept_name", entry.getKey());
                item.put("folder_path", deptRoot + entry.getKey());
                item.put("file_count", entry.getValue());
                flat.add(item);
            }
            return flat;
        }

        // 3. 将OA部门树转为带文件数量的树结构
        List<Map<String, Object>> result = buildDeptTreeWithFiles(oaTree, folderCounts, deptRoot, isAdmin, currentDeptName);
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> buildDeptTreeWithFiles(List<Map<String, Object>> oaTree,
            java.util.Map<String, Integer> folderCounts, String deptRoot, boolean isAdmin, String currentDeptName) {
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        if (oaTree == null) return result;
        for (Map<String, Object> dept : oaTree) {
            Object nameObj = dept.get("deptName");
            if (nameObj == null) nameObj = dept.get("name");
            String name = nameObj != null ? nameObj.toString() : "";
            Object idObj = dept.get("id");

            List<Map<String, Object>> childrenSrc = null;
            Object childObj = dept.get("children");
            if (childObj instanceof List) childrenSrc = (List<Map<String, Object>>) childObj;

            List<Map<String, Object>> children = buildDeptTreeWithFiles(childrenSrc, folderCounts, deptRoot, isAdmin, currentDeptName);

            int fileCount = folderCounts.getOrDefault(name, 0);
            boolean hasFiles = fileCount > 0;
            boolean hasChildrenWithFiles = !children.isEmpty();
            boolean isOwnDept = currentDeptName != null && name.equals(currentDeptName);

            if (!isAdmin && !hasFiles && !hasChildrenWithFiles && !isOwnDept) continue;
            if (!isAdmin && hasFiles && !isOwnDept) {
                if (!hasChildrenWithFiles) continue;
                hasFiles = false;
                fileCount = 0;
            }

            java.util.Map<String, Object> node = new java.util.LinkedHashMap<>();
            node.put("dept_name", name);
            if (idObj != null) node.put("dept_id", idObj);
            if (hasFiles || isAdmin || isOwnDept) {
                node.put("folder_path", deptRoot + name);
                node.put("file_count", fileCount);
            } else {
                node.put("file_count", 0);
            }
            if (!children.isEmpty()) node.put("children", children);
            result.add(node);
        }
        return result;
    }

    @Transactional
    public int copyFilesToScope(List<Integer> fileIds, int scope, String deptName, SysUser user) {
        int count = 0;
        String targetDir;
        if (scope == 3) {
            targetDir = "company";
        } else {
            targetDir = "dept/" + (deptName != null ? deptName : "default");
        }
        for (Integer rawId : fileIds) {
            try {
                FileInfo src = fileInfoMapper.selectById(rawId.longValue());
                if (src == null || src.getDeleted() == 1) continue;
                String srcPath = src.getStoragePath();
                String fileName = srcPath.substring(srcPath.lastIndexOf('/') + 1);
                String newPath = filesPath + "/" + targetDir + "/" + fileName;
                storageService.copyTo(srcPath, newPath);

                FileInfo copy = new FileInfo();
                copy.setFolderId(null);
                copy.setFileName(src.getFileName());
                copy.setFileExt(src.getFileExt());
                copy.setFileSize(src.getFileSize());
                copy.setMimeType(src.getMimeType());
                copy.setStorageBucket(null);
                copy.setStoragePath(newPath);
                copy.setVersion(1);
                copy.setUploaderId(user.getId());
                copy.setUploaderName(user.getRealName());
                copy.setDeptId(user.getOaDeptId() != null ? user.getOaDeptId() : user.getDeptId());
                copy.setDeptName(scope == 2 ? deptName : (user.getDeptName() != null ? user.getDeptName() : ""));
                copy.setDescription(src.getDescription());
                copy.setDownloadCount(0);
                copy.setViewCount(0);
                copy.setScope(scope);
                copy.setStatus(1);
                copy.setDeleted(0);
                copy.setCreatedAt(LocalDateTime.now());
                copy.setUpdatedAt(LocalDateTime.now());
                copy.setFileSizeStr(FileStorageService.formatSize(src.getFileSize()));
                fileInfoMapper.insert(copy);

                FileVersion version = new FileVersion();
                version.setFileId(copy.getId());
                version.setVersion(1);
                version.setFileName(copy.getFileName());
                version.setFileSize(copy.getFileSize());
                version.setStoragePath(newPath);
                version.setUploaderId(user.getId());
                version.setUploaderName(user.getRealName());
                version.setRemark("copied from file #" + src.getId());
                version.setCreatedAt(LocalDateTime.now());
                versionMapper.insert(version);

                permissionService.grantOwnerPermission(FilePermissionService.TARGET_FILE, copy.getId(), user);
                auditAsync("copy", 1, copy.getId(), copy.getFileName(), user, "copy to scope " + scope + (deptName != null ? " dept: " + deptName : ""));
                count++;
            } catch (Exception e) {
                log.error("[copy-to-scope] file {} failed: {}", rawId, e.getMessage());
            }
        }
        return count;
    }

    public List<Map<String, Object>> listDeptSubfolders(String folderPath) {
        if (folderPath == null || folderPath.isEmpty()) return new java.util.ArrayList<>();
        List<Map<String, Object>> subs = fileInfoMapper.listDeptSubfolders(folderPath);
        return subs != null ? subs : new java.util.ArrayList<>();
    }

    @Transactional
    public int copyFoldersToScope(List<Integer> folderIds, int scope, String deptName, SysUser user) {
        int count = 0;
        String targetDir = scope == 3 ? "company" : "dept/" + (deptName != null ? deptName : "default");
        for (Integer folderId : folderIds) {
            FileFolder folder = folderMapper.selectById(folderId.longValue());
            if (folder == null || folder.getDeleted() == 1) continue;
            count += copyFolderRecursive(folder, targetDir, folder.getName(), scope, deptName, user);
        }
        return count;
    }

    private static final String FOLDER_KEEP = ".folder_keep";

    private int copyFolderRecursive(FileFolder folder, String targetDir, String relativePath, int scope, String deptName, SysUser user) {
        int count = 0;
        List<FileInfo> files = fileInfoMapper.selectList(
            new LambdaQueryWrapper<FileInfo>()
                .eq(FileInfo::getFolderId, folder.getId())
                .eq(FileInfo::getDeleted, 0)
                .eq(FileInfo::getStatus, 1)
        );
        for (FileInfo src : files) {
            try {
                String srcPath = src.getStoragePath();
                String originalFileName = srcPath.substring(srcPath.lastIndexOf('/') + 1);
                String newPath = filesPath + "/" + targetDir + "/" + relativePath + "/" + originalFileName;
                storageService.copyTo(srcPath, newPath);

                FileInfo copy = new FileInfo();
                copy.setFolderId(null);
                copy.setFileName(src.getFileName());
                copy.setFileExt(src.getFileExt());
                copy.setFileSize(src.getFileSize());
                copy.setMimeType(src.getMimeType());
                copy.setStorageBucket(null);
                copy.setStoragePath(newPath);
                copy.setVersion(1);
                copy.setUploaderId(user.getId());
                copy.setUploaderName(user.getRealName());
                copy.setDeptId(user.getOaDeptId() != null ? user.getOaDeptId() : user.getDeptId());
                copy.setDeptName(scope == 2 ? deptName : (user.getDeptName() != null ? user.getDeptName() : ""));
                copy.setDescription(src.getDescription());
                copy.setDownloadCount(0);
                copy.setViewCount(0);
                copy.setScope(scope);
                copy.setStatus(1);
                copy.setDeleted(0);
                copy.setCreatedAt(LocalDateTime.now());
                copy.setUpdatedAt(LocalDateTime.now());
                copy.setFileSizeStr(FileStorageService.formatSize(src.getFileSize()));
                fileInfoMapper.insert(copy);

                FileVersion version = new FileVersion();
                version.setFileId(copy.getId());
                version.setVersion(1);
                version.setFileName(copy.getFileName());
                version.setFileSize(copy.getFileSize());
                version.setStoragePath(newPath);
                version.setUploaderId(user.getId());
                version.setUploaderName(user.getRealName());
                version.setRemark("copied from file #" + src.getId());
                version.setCreatedAt(LocalDateTime.now());
                versionMapper.insert(version);

                permissionService.grantOwnerPermission(FilePermissionService.TARGET_FILE, copy.getId(), user);
                count++;
            } catch (Exception e) {
                log.error("[copy-folder] file {} failed: {}", src.getId(), e.getMessage());
            }
        }
        List<FileFolder> subFolders = folderMapper.selectList(
            new LambdaQueryWrapper<FileFolder>()
                .eq(FileFolder::getParentId, folder.getId())
                .eq(FileFolder::getDeleted, 0)
        );
        for (FileFolder sub : subFolders) {
            count += copyFolderRecursive(sub, targetDir, relativePath + "/" + sub.getName(), scope, deptName, user);
        }
        if (files.isEmpty() && subFolders.isEmpty()) {
            try {
                createFolderKeep(targetDir, relativePath, scope, deptName, user);
            } catch (Exception e) {
                log.warn("[copy-folder] create folder_keep for {} failed: {}", relativePath, e.getMessage());
            }
        }
        return count;
    }

    private void createFolderKeep(String targetDir, String relativePath, int scope, String deptName, SysUser user) throws Exception {
        String keepPath = filesPath + "/" + targetDir + "/" + relativePath + "/" + FOLDER_KEEP;
        storageService.createEmptyObject(keepPath);
        FileInfo keep = new FileInfo();
        keep.setFolderId(null);
        keep.setFileName(FOLDER_KEEP);
        keep.setFileExt("");
        keep.setFileSize(0L);
        keep.setMimeType("application/x-empty");
        keep.setStorageBucket(null);
        keep.setStoragePath(keepPath);
        keep.setVersion(1);
        keep.setUploaderId(user.getId());
        keep.setUploaderName(user.getRealName());
        keep.setDeptId(user.getOaDeptId() != null ? user.getOaDeptId() : user.getDeptId());
        keep.setDeptName(scope == 2 ? deptName : (user.getDeptName() != null ? user.getDeptName() : ""));
        keep.setDownloadCount(0);
        keep.setViewCount(0);
        keep.setScope(scope);
        keep.setStatus(1);
        keep.setDeleted(0);
        keep.setCreatedAt(LocalDateTime.now());
        keep.setUpdatedAt(LocalDateTime.now());
        keep.setFileSizeStr("0 B");
        fileInfoMapper.insert(keep);
    }

    /**
     * 在公司文件或部门文件中新建文件夹（通过创建.folder_keep占位文件实现）
     * @param scope 2=部门, 3=公司
     * @param folderName 文件夹名称
     * @param parentPath 父级路径（相对路径，如 "子目录A"），为空则在根目录创建
     * @param deptName 部门名称（scope=2时需要）
     * @param user 当前用户
     */
    @Transactional
    public void createScopeFolder(int scope, String folderName, String parentPath, String deptName, SysUser user) throws Exception {
        if (folderName == null || folderName.trim().isEmpty()) throw new RuntimeException("文件夹名称不能为空");
        String cleanName = folderName.trim();
        if (cleanName.contains("/") || cleanName.contains("\\")) throw new RuntimeException("文件夹名称不能包含路径分隔符");
        String targetDir;
        String resolvedDeptName = deptName;
        if (scope == 3) {
            targetDir = "company";
        } else if (scope == 2) {
            if (resolvedDeptName == null || resolvedDeptName.isEmpty()) {
                resolvedDeptName = resolveOaDeptName(user);
            }
            if (resolvedDeptName == null || resolvedDeptName.isEmpty()) resolvedDeptName = "default";
            targetDir = "dept/" + resolvedDeptName;
        } else {
            throw new RuntimeException("无效的scope值");
        }
        String normalizedParentPath = parentPath != null ? parentPath.trim() : "";
        while (normalizedParentPath.startsWith("/")) normalizedParentPath = normalizedParentPath.substring(1);
        while (normalizedParentPath.endsWith("/")) normalizedParentPath = normalizedParentPath.substring(0, normalizedParentPath.length() - 1);

        String relativePath;
        if (!normalizedParentPath.isEmpty()) {
            relativePath = normalizedParentPath + "/" + cleanName;
        } else {
            relativePath = cleanName;
        }
        String keepPath = filesPath + "/" + targetDir + "/" + relativePath + "/" + FOLDER_KEEP;
        if (existsByStoragePath(keepPath)) throw new RuntimeException("文件夹已存在");
        createFolderKeep(targetDir, relativePath, scope, resolvedDeptName, user);
        log.info("[createScopeFolder] scope={}, path={}/{}/{}", scope, filesPath, targetDir, relativePath);
    }

    public IPage<FileInfo> pageTrash(int pageNum, int pageSize, SysUser user, String trashPath) {
        Page<FileInfo> page = new Page<>(pageNum, pageSize);
        boolean isAdmin = user.getRoleId() != null && user.getRoleId() == 1;
        String defaultPrefix = filesPath;
        String fullTrashPath = null;
        if (trashPath != null && !trashPath.trim().isEmpty()) {
            String normalized = trashPath.trim();
            while (normalized.startsWith("/")) normalized = normalized.substring(1);
            while (normalized.endsWith("/")) normalized = normalized.substring(0, normalized.length() - 1);
            if (normalized.startsWith(filesPath + "/")) {
                fullTrashPath = normalized;
            } else {
                fullTrashPath = defaultPrefix + "/" + normalized;
            }
        }
        IPage<FileInfo> result = fileInfoMapper.pageTrash(page, user.getId(), isAdmin, fullTrashPath, defaultPrefix);
        result.getRecords().forEach(f -> {
            if (FOLDER_KEEP.equals(f.getFileName())) {
                String storagePath = f.getStoragePath();
                if (storagePath != null) {
                    String keepSuffix = "/" + FOLDER_KEEP;
                    int keepIdx = storagePath.lastIndexOf(keepSuffix);
                    String folderPath = keepIdx > 0 ? storagePath.substring(0, keepIdx) : storagePath;
                    int slash = folderPath.lastIndexOf('/');
                    String folderName = slash >= 0 ? folderPath.substring(slash + 1) : folderPath;
                    if (folderName != null && !folderName.isEmpty()) {
                        f.setFileName(folderName);
                        f.setFileExt("folder");
                        f.setMimeType("inode/directory");
                        f.setFileSize(0L);
                        f.setFileSizeStr("-");
                    }
                }
            }
            fillPermission(f, user);
        });
        return result;
    }

    public List<Map<String, Object>> listTrashSubfolders(String trashPath, SysUser user) {
        String base = filesPath;
        String folderPath;
        if (trashPath == null || trashPath.trim().isEmpty()) {
            folderPath = base;
        } else {
            String normalized = trashPath.trim();
            while (normalized.startsWith("/")) normalized = normalized.substring(1);
            while (normalized.endsWith("/")) normalized = normalized.substring(0, normalized.length() - 1);
            if (normalized.startsWith(base + "/")) folderPath = normalized;
            else folderPath = base + "/" + normalized;
        }
        boolean isAdmin = user.getRoleId() != null && user.getRoleId() == 1;
        List<Map<String, Object>> subs = fileInfoMapper.listTrashSubfolders(folderPath, user.getId(), isAdmin);
        return subs != null ? subs : new java.util.ArrayList<>();
    }

    @Transactional
    public int restoreByPathPrefix(String pathPrefix, SysUser user) {
        if (pathPrefix != null && !pathPrefix.startsWith(filesPath + "/")) {
            pathPrefix = filesPath + "/" + pathPrefix;
        }
        List<FileInfo> files = fileInfoMapper.selectList(
            new LambdaQueryWrapper<FileInfo>()
                .eq(FileInfo::getDeleted, 0)
                .eq(FileInfo::getStatus, 2)
                .likeRight(FileInfo::getStoragePath, pathPrefix + "/")
        );
        int count = 0;
        for (FileInfo f : files) {
            f.setStatus(1);
            f.setUpdatedAt(LocalDateTime.now());
            fileInfoMapper.updateById(f);
            count++;
        }
        return count;
    }

    @Transactional
    public int permanentDeleteByPathPrefix(String pathPrefix, SysUser user) {
        if (pathPrefix != null && !pathPrefix.startsWith(filesPath + "/")) {
            pathPrefix = filesPath + "/" + pathPrefix;
        }
        List<FileInfo> files = fileInfoMapper.selectList(
            new LambdaQueryWrapper<FileInfo>()
                .eq(FileInfo::getDeleted, 0)
                .eq(FileInfo::getStatus, 2)
                .likeRight(FileInfo::getStoragePath, pathPrefix + "/")
        );
        int count = 0;
        for (FileInfo f : files) {
            try {
                storageService.delete(f.getStoragePath());
            } catch (Exception e) {
                log.warn("[permanent-delete] MinIO delete failed: {}", e.getMessage());
            }
            f.setDeleted(1);
            f.setUpdatedAt(LocalDateTime.now());
            fileInfoMapper.updateById(f);
            count++;
        }
        return count;
    }

    // FIX BUG1: only owner can move to trash (non-owner deleting causes file to "disappear" since trash only shows owner's files)
    @Transactional
    public void moveToTrash(Long fileId, SysUser user) {
        FileInfo info = fileInfoMapper.selectById(fileId);
        if (info == null || info.getDeleted() == 1) throw new RuntimeException("file not found");
        boolean isAdminUser = user.getRoleId() != null && user.getRoleId() == 1;
        boolean canManageScoped = isAdminUser && info.getScope() != null && (info.getScope() == 2 || info.getScope() == 3);
        boolean canDel = info.getUploaderId().equals(user.getId())
                || canManageScoped
                || checkFolderOwner(info.getFolderId(), user.getId())
                || (info.getFolderId() != null && info.getFolderId() > 0 && permissionService.hasFolderPermission(info.getFolderId(), user, "can_delete"));
        if (!canDel) throw new RuntimeException("no delete permission");
        info.setStatus(2);
        info.setUpdatedAt(LocalDateTime.now());
        fileInfoMapper.updateById(info);
        auditAsync("delete", 1, fileId, info.getFileName(), user, null);
    }

    public String resolveFullPathPrefix(String pathPrefix, int scope) {
        if (pathPrefix.startsWith(filesPath)) return pathPrefix;
        if (scope == 3) return filesPath + "/company/" + pathPrefix;
        if (scope == 2) return filesPath + "/dept/" + pathPrefix;
        return pathPrefix;
    }

    @Transactional
    public int moveToTrashByPathPrefix(String pathPrefix, SysUser user) {
        List<FileInfo> files = fileInfoMapper.selectList(
            new LambdaQueryWrapper<FileInfo>()
                .eq(FileInfo::getDeleted, 0)
                .eq(FileInfo::getStatus, 1)
                .likeRight(FileInfo::getStoragePath, pathPrefix + "/")
        );
        int count = 0;
        for (FileInfo f : files) {
            try {
                moveToTrash(f.getId(), user);
                count++;
            } catch (Exception e) {
                log.warn("[delete-by-path] file {} failed: {}", f.getId(), e.getMessage());
            }
        }
        return count;
    }

    @Transactional
    public int batchMoveToTrash(List<Long> fileIds, SysUser user) {
        int count = 0;
        for (Long fileId : fileIds) {
            try {
                moveToTrash(fileId, user);
                count++;
            } catch (Exception e) {
                log.warn("[batch-delete] file {} delete failed: {}", fileId, e.getMessage());
            }
        }
        return count;
    }

    @Transactional
    public int batchPermanentDelete(List<Long> fileIds, SysUser user) {
        int count = 0;
        for (Long fileId : fileIds) {
            try {
                permanentDelete(fileId, user);
                count++;
            } catch (Exception e) {
                log.warn("[batch-permanent-delete] file {} delete failed: {}", fileId, e.getMessage());
            }
        }
        return count;
    }

    /**
     * Batch move files to target folder
     * 
     * Logic:
     * - If file is owned by current user (uploader_id == user.id): perform real move
     * - If file is shared by others: perform copy (save a copy to own directory, original file unchanged)
     */
    @Transactional
    public int batchMoveFiles(List<Long> fileIds, Long targetFolderId, SysUser user) {
        // FIX BUG7: check target folder permission (must be owner or root=0)
        if (targetFolderId != null && targetFolderId > 0) {
            FileFolder targetFolder = folderMapper.selectById(targetFolderId);
            if (targetFolder == null || targetFolder.getDeleted() == 1) throw new RuntimeException("target folder not found");
            if (!targetFolder.getOwnerId().equals(user.getId())) throw new RuntimeException("can only move files to your own folders");
        }

        int count = 0;
        for (Long fileId : fileIds) {
            try {
                FileInfo info = fileInfoMapper.selectById(fileId);
                if (info == null || info.getDeleted() == 1) continue;

                boolean isOwner = info.getUploaderId().equals(user.getId());
                boolean hasPermission = permissionService.hasFilePermission(fileId, user, "can_view");

                if (!isOwner && !hasPermission) {
                    log.warn("[batch-move] file {} no permission", fileId);
                    continue;
                }

                String userDir = buildUserDir(user);
                String newFolderPath = buildFolderNamePath(targetFolderId);
                String oldPath = info.getStoragePath();
                String fileName = oldPath.substring(oldPath.lastIndexOf('/') + 1);
                StringBuilder sb = new StringBuilder(filesPath).append("/").append(userDir);
                if (newFolderPath != null && !newFolderPath.isEmpty()) sb.append("/").append(newFolderPath);
                sb.append("/").append(fileName);
                String newPath = sb.toString();

                if (isOwner) {
                    // Own file: real move
                    if (!oldPath.equals(newPath)) {
                        storageService.move(oldPath, newPath);
                        log.info("[batch-move] MinIO move: {} -> {}", oldPath, newPath);
                    }
                    info.setFolderId(targetFolderId);
                    info.setStoragePath(newPath);
                    info.setUpdatedAt(LocalDateTime.now());
                    fileInfoMapper.updateById(info);

                    FileVersion currentVersion = versionMapper.selectByFileIdAndVersion(fileId, info.getVersion());
                    if (currentVersion != null) {
                        currentVersion.setStoragePath(newPath);
                        versionMapper.updateById(currentVersion);
                    }
                    auditAsync("move", 1, fileId, info.getFileName(), user, "move to folder ID: " + targetFolderId);
                } else {
                    // Shared file: copy to own directory (original file unchanged)
                    storageService.copyTo(oldPath, newPath);
                    log.info("[batch-move] MinIO copy (shared file): {} -> {}", oldPath, newPath);

                    // Create new file record owned by current user
                    FileInfo newInfo = new FileInfo();
                    newInfo.setFolderId(targetFolderId);
                    newInfo.setFileName(info.getFileName());
                    newInfo.setFileExt(info.getFileExt());
                    newInfo.setFileSize(info.getFileSize());
                    newInfo.setMimeType(info.getMimeType());
                    newInfo.setStorageBucket(info.getStorageBucket());
                    newInfo.setStoragePath(newPath);
                    newInfo.setMd5(info.getMd5());
                    newInfo.setVersion(1);
                    newInfo.setUploaderId(user.getId());
                    newInfo.setUploaderName(user.getRealName());
                    newInfo.setDeptId(user.getDeptId());
                    newInfo.setDeptName(user.getDeptName());
                    newInfo.setDescription(info.getDescription());
                    newInfo.setDownloadCount(0);
                    newInfo.setViewCount(0);
                    newInfo.setStatus(1);
                    newInfo.setDeleted(0);
                    newInfo.setCreatedAt(LocalDateTime.now());
                    newInfo.setUpdatedAt(LocalDateTime.now());
                    fileInfoMapper.insert(newInfo);

                    // Create version record
                    FileVersion newVersion = new FileVersion();
                    newVersion.setFileId(newInfo.getId());
                    newVersion.setVersion(1);
                    newVersion.setFileName(info.getFileName());
                    newVersion.setFileSize(info.getFileSize());
                    newVersion.setStoragePath(newPath);
                    newVersion.setUploaderId(user.getId());
                    newVersion.setUploaderName(user.getRealName());
                    newVersion.setRemark("saved from shared file");
                    newVersion.setCreatedAt(LocalDateTime.now());
                    versionMapper.insert(newVersion);

                    // Grant owner permission
                    permissionService.grantOwnerPermission(FilePermissionService.TARGET_FILE, newInfo.getId(), user);
                    auditAsync("copy", 1, newInfo.getId(), newInfo.getFileName(), user, "copied from shared file, original ID: " + fileId);
                }
                count++;
            } catch (Exception e) {
                log.warn("[batch-move] file {} operation failed: {}", fileId, e.getMessage());
            }
        }
        return count;
    }

    @Transactional
    public void restore(Long fileId, SysUser user) {
        FileInfo info = fileInfoMapper.selectById(fileId);
        if (info == null || info.getStatus() != 2) throw new RuntimeException("file not in trash");
        boolean isAdmin = user.getRoleId() != null && user.getRoleId() == 1;
        boolean canManageScoped = isAdmin && info.getScope() != null && (info.getScope() == 2 || info.getScope() == 3);
        if (!info.getUploaderId().equals(user.getId()) && !canManageScoped) throw new RuntimeException("only uploader can restore");
        info.setStatus(1);
        info.setUpdatedAt(LocalDateTime.now());
        fileInfoMapper.updateById(info);
    }

    @Transactional
    public boolean toggleFavorite(Long targetId, Integer targetType, SysUser user) {
        if (targetType == null) targetType = 1;
        int count = favoriteMapper.countByUserAndTarget(user.getId(), targetType, targetId);
        if (count > 0) {
            favoriteMapper.deleteByUserAndTarget(user.getId(), targetType, targetId);
            return false;
        }
        FileFavorite fav = new FileFavorite();
        fav.setUserId(user.getId());
        fav.setTargetType(targetType);
        fav.setTargetId(targetId);
        fav.setCreatedAt(LocalDateTime.now());
        favoriteMapper.insert(fav);
        return true;
    }

    public List<FileVersion> getVersions(Long fileId, SysUser user) {
        FileInfo info = fileInfoMapper.selectById(fileId);
        if (info == null) throw new RuntimeException("file not found");
        // owner always can view versions; non-owner needs can_view
        if (!info.getUploaderId().equals(user.getId()) && !permissionService.hasFilePermission(fileId, user, "can_view")) throw new RuntimeException("no view permission");
        List<FileVersion> versions = versionMapper.selectByFileId(fileId);
        for (FileVersion v : versions) v.setFileSizeStr(FileStorageService.formatSize(v.getFileSize() != null ? v.getFileSize() : 0L));
        return versions;
    }

    // FIX BUG6: only owner can rollback versions (non-owner rolling back modifies original file)
    @Transactional
    public void rollback(Long fileId, Integer version, SysUser user) {
        FileInfo info = fileInfoMapper.selectById(fileId);
        if (info == null) throw new RuntimeException("file not found");
        if (!info.getUploaderId().equals(user.getId())) throw new RuntimeException("only file owner can rollback version");
        FileVersion fv = versionMapper.selectByFileIdAndVersion(fileId, version);
        if (fv == null) throw new RuntimeException("version not found");
        info.setVersion(version);
        info.setStoragePath(fv.getStoragePath());
        info.setFileName(fv.getFileName());
        info.setFileExt(extractExt(fv.getFileName()));
        info.setFileSize(fv.getFileSize());
        info.setUpdatedAt(LocalDateTime.now());
        fileInfoMapper.updateById(info);
        auditAsync("edit", 1, fileId, info.getFileName(), user, "rollback to version v" + version);
    }

    public void recordDownload(Long fileId, SysUser user) {
        fileInfoMapper.incrementDownloadCount(fileId);
        FileInfo info = fileInfoMapper.selectById(fileId);
        String fileName = info != null ? info.getFileName() : null;
        auditAsync("download", 1, fileId, fileName, user, null);
    }

    public void recordView(Long fileId, SysUser user) {
        fileInfoMapper.incrementViewCount(fileId);
        FileInfo info = fileInfoMapper.selectById(fileId);
        String fileName = info != null ? info.getFileName() : null;
        auditAsync("view", 1, fileId, fileName, user, null);
    }

    // FIX: only owner can update tags
    @Transactional
    public void updateTags(Long fileId, String tagIds, SysUser user) {
        FileInfo info = fileInfoMapper.selectById(fileId);
        if (info == null || info.getDeleted() == 1) throw new RuntimeException("file not found");
        if (!info.getUploaderId().equals(user.getId())) throw new RuntimeException("only file owner can update tags");
        info.setTagIds(tagIds);
        info.setUpdatedAt(LocalDateTime.now());
        fileInfoMapper.updateById(info);
    }

    private void fillPermission(FileInfo f, SysUser user) {
        boolean isUploader = f.getUploaderId().equals(user.getId());
        boolean isFolderOwner = checkFolderOwner(f.getFolderId(), user.getId());
        boolean isOwner = isUploader || isFolderOwner;
        boolean isAdmin = user.getRoleId() != null && user.getRoleId() == 1;
        int scope = f.getScope() != null ? f.getScope() : 1;

        if (scope == 2) {
            f.setIsOwner(isUploader);
            f.setCanView(true);
            f.setCanDownload(true);
            f.setCanEdit(isUploader || isAdmin);
            f.setCanDelete(isUploader || isAdmin);
            f.setCanShare(false);
            f.setCanGrant(false);
        } else if (scope == 3) {
            f.setIsOwner(isAdmin);
            f.setCanView(true);
            f.setCanDownload(true);
            f.setCanEdit(isAdmin);
            f.setCanDelete(isAdmin);
            f.setCanShare(false);
            f.setCanGrant(false);
        } else {
            boolean folderCanEdit = f.getFolderId() != null && f.getFolderId() > 0
                    && permissionService.hasFolderPermission(f.getFolderId(), user, "can_edit");
            boolean folderCanDelete = f.getFolderId() != null && f.getFolderId() > 0
                    && permissionService.hasFolderPermission(f.getFolderId(), user, "can_delete");

            f.setIsOwner(isOwner);
            f.setCanView(isOwner || permissionService.hasFilePermission(f.getId(), user, "can_view")
                    || (f.getFolderId() != null && f.getFolderId() > 0 && permissionService.hasFolderPermission(f.getFolderId(), user, "can_view")));
            f.setCanDownload(isOwner || permissionService.hasFilePermission(f.getId(), user, "can_download")
                    || (f.getFolderId() != null && f.getFolderId() > 0 && permissionService.hasFolderPermission(f.getFolderId(), user, "can_download")));
            f.setCanEdit(isOwner || folderCanEdit);
            f.setCanDelete(isUploader || isFolderOwner || folderCanDelete);
            f.setCanShare(isOwner || permissionService.hasFilePermission(f.getId(), user, "can_share")
                    || (f.getFolderId() != null && f.getFolderId() > 0 && permissionService.hasFolderPermission(f.getFolderId(), user, "can_share")));
            f.setCanGrant(isUploader || isFolderOwner || permissionService.hasFilePermission(f.getId(), user, "can_grant"));
        }
        f.setFileSizeStr(FileStorageService.formatSize(f.getFileSize() != null ? f.getFileSize() : 0L));
        f.setIsFavorite(favoriteMapper.countByUserAndTarget(user.getId(), 1, f.getId()) > 0);
    }

    @Async
    public void auditAsync(String action, Integer targetType, Long targetId, String targetName, SysUser user, String detail) {
        FileAuditLog auditLog = new FileAuditLog();
        auditLog.setUserId(user.getId());
        auditLog.setUserName(user.getRealName());
        auditLog.setAction(action);
        auditLog.setTargetType(targetType);
        auditLog.setTargetId(targetId);
        auditLog.setTargetName(targetName);
        auditLog.setDetail(detail);
        auditLog.setCreatedAt(LocalDateTime.now());
        auditMapper.insert(auditLog);
    }

    public List<FileInfo> getFavoriteFiles(SysUser user) {
        List<FileInfo> list = fileInfoMapper.selectFavoritesByUser(user.getId());
        list.forEach(f -> fillPermission(f, user));
        return list;
    }

    public List<FileInfo> getRecentFiles(SysUser user, int limit) {
        List<FileInfo> list = fileInfoMapper.selectRecentByUser(user.getId(), limit);
        list.forEach(f -> fillPermission(f, user));
        return list;
    }

    private String buildFolderNamePath(Long folderId) {
        if (folderId == null || folderId <= 0) return null;
        java.util.List<String> parts = new java.util.ArrayList<>();
        Long currentId = folderId;
        while (currentId != null && currentId > 0) {
            FileFolder folder = folderMapper.selectById(currentId);
            if (folder == null) break;
            parts.add(0, folder.getName());
            currentId = folder.getParentId();
        }
        return parts.isEmpty() ? null : String.join("/", parts);
    }

    private String buildRenamedObjectPath(String oldStoragePath, String newName) {
        int slash = oldStoragePath.lastIndexOf('/');
        String dir = slash >= 0 ? oldStoragePath.substring(0, slash + 1) : "";
        String base = slash >= 0 ? oldStoragePath.substring(slash + 1) : oldStoragePath;
        int underscore = base.indexOf('_');
        String prefix = underscore > 0 ? base.substring(0, underscore) : String.valueOf(System.currentTimeMillis());
        return dir + prefix + "_" + storageService.sanitizeFileName(newName);
    }

    private String extractExt(String filename) {
        if (filename == null || !filename.contains(".")) return "";
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }

    private String guessMimeType(String ext) {
        if (ext == null || ext.isEmpty()) return "application/octet-stream";
        switch (ext.toLowerCase()) {
            case "pdf": return "application/pdf";
            case "doc": return "application/msword";
            case "docx": return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xls": return "application/vnd.ms-excel";
            case "xlsx": return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "ppt": return "application/vnd.ms-powerpoint";
            case "pptx": return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "jpg": case "jpeg": return "image/jpeg";
            case "png": return "image/png";
            case "gif": return "image/gif";
            case "bmp": return "image/bmp";
            case "svg": return "image/svg+xml";
            case "txt": return "text/plain";
            case "csv": return "text/csv";
            case "html": return "text/html";
            case "zip": return "application/zip";
            case "rar": return "application/x-rar-compressed";
            case "mp4": return "video/mp4";
            case "mp3": return "audio/mpeg";
            default: return "application/octet-stream";
        }
    }
}
