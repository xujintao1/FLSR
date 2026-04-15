package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.config.MinioConfig;
import com.hr.entity.FileFolder;
import com.hr.entity.FileInfo;
import com.hr.entity.FileVersion;
import com.hr.entity.SysUser;
import com.hr.mapper.FileFolderMapper;
import com.hr.mapper.FileInfoMapper;
import com.hr.mapper.FileVersionMapper;
import io.minio.CopyObjectArgs;
import io.minio.CopySource;
import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.Result;
import io.minio.messages.Item;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class FileFolderService extends ServiceImpl<FileFolderMapper, FileFolder> {

    @Autowired private FileFolderMapper folderMapper;
    @Autowired private FilePermissionService permissionService;
    @Autowired private UserService userService;
    @Autowired private FileInfoMapper fileInfoMapper;
    @Autowired private FileVersionMapper fileVersionMapper;
    @Autowired private MinioClient minioClient;
    @Autowired private MinioConfig minioConfig;
    @Autowired private FileStorageService storageService;
    @Value("${minio.files-path:fileshare}")
    private String filesPath;

    public List<FileFolder> getMyTree(Long parentId, SysUser user) {
        List<FileFolder> folders = folderMapper.selectByParentIdAndOwner(parentId == null ? 0L : parentId, user.getId());
        for (FileFolder folder : folders) {
            folder.setCanView(true);
            folder.setCanUpload(true);
            folder.setCanDelete(true);
            folder.setCanShare(true);
            folder.setCanGrant(true);
            folder.setChildren(getMyTree(folder.getId(), user));
        }
        return folders;
    }

    public List<FileFolder> getTree(Long parentId, SysUser user) {
        Long permUserId = user.getOaUserId() != null ? user.getOaUserId() : user.getId();
        Long permDeptId = user.getOaDeptId() != null ? user.getOaDeptId() : user.getDeptId();
        List<FileFolder> folders = folderMapper.selectByParentIdWithPermission(parentId == null ? 0L : parentId, permUserId, permDeptId, user.getRoleId());
        for (FileFolder folder : folders) {
            boolean isOwner = folder.getOwnerId().equals(user.getId());
            folder.setCanView(true);
            folder.setCanUpload(isOwner || permissionService.hasFolderPermission(folder.getId(), user, "can_upload"));
            folder.setCanDelete(isOwner);
            folder.setCanShare(isOwner || permissionService.hasFolderPermission(folder.getId(), user, "can_share"));
            folder.setCanGrant(isOwner || permissionService.hasFolderPermission(folder.getId(), user, "can_grant"));
            folder.setChildren(getTree(folder.getId(), user));
        }
        return folders;
    }

    public List<FileFolder> getTrash(SysUser user) {
        List<FileFolder> folders = folderMapper.selectTrashRoots(user.getId());
        for (FileFolder folder : folders) {
            folder.setCanView(true);
            folder.setCanDelete(true);
        }
        return folders;
    }

    public FileFolder findByParentAndName(Long parentId, String name, Long ownerId) {
        return folderMapper.selectOne(new LambdaQueryWrapper<FileFolder>()
                .eq(FileFolder::getParentId, parentId)
                .eq(FileFolder::getName, name)
                .eq(FileFolder::getOwnerId, ownerId)
                .eq(FileFolder::getDeleted, 0)
                .last("LIMIT 1"));
    }

    @Transactional
    public FileFolder create(FileFolder folder, SysUser creator) {
        folder.setOwnerId(creator.getId());
        folder.setOwnerName(creator.getRealName());
        folder.setDeptId(creator.getDeptId());
        folder.setDeleted(0);
        folder.setCreatedAt(LocalDateTime.now());
        folder.setUpdatedAt(LocalDateTime.now());
        if (folder.getParentId() == null) folder.setParentId(0L);
        folderMapper.insert(folder);
        String levelCode = folder.getParentId() == 0L ? "0/" + folder.getId() : buildLevelCode(folder.getParentId(), folder.getId());
        folder.setLevelCode(levelCode);
        folderMapper.updateById(folder);
        permissionService.grantOwnerPermission(FilePermissionService.TARGET_FOLDER, folder.getId(), creator);
        try {
            String minioPath = buildMinioFolderPath(folder, creator);
            ByteArrayInputStream emptyStream = new ByteArrayInputStream(new byte[0]);
            minioClient.putObject(PutObjectArgs.builder().bucket(resolveBucket()).object(minioPath).stream(emptyStream, 0, -1).build());
            log.info("[folder-create] MinIO dir created: {}", minioPath);
        } catch (Exception e) {
            log.error("[folder-create] MinIO dir create failed: {}", e.getMessage());
        }
        return folder;
    }

    @Transactional
    public void rename(Long id, String newName, SysUser user) {
        FileFolder folder = folderMapper.selectById(id);
        if (folder == null || folder.getDeleted() == 1) throw new RuntimeException("folder not found");
        if (!folder.getOwnerId().equals(user.getId())) throw new RuntimeException("only folder owner can rename");
        if (newName == null || newName.trim().isEmpty()) throw new RuntimeException("folder name cannot be empty");
        SysUser owner = userService.getById(folder.getOwnerId());
        if (owner == null) owner = user;
        String oldPrefix = buildMinioFolderPrefix(folder, owner);
        folder.setName(newName.trim());
        folder.setUpdatedAt(LocalDateTime.now());
        folderMapper.updateById(folder);
        String newPrefix = buildMinioFolderPrefix(folder, owner);
        log.info("[folder-rename] id={}, oldPrefix={}, newPrefix={}", id, oldPrefix, newPrefix);
        migrateMinioObjects(oldPrefix, newPrefix);
        updateStoragePaths(oldPrefix, newPrefix);
    }

    @Transactional
    public void move(Long id, Long newParentId, SysUser user) {
        FileFolder folder = folderMapper.selectById(id);
        if (folder == null || folder.getDeleted() == 1) throw new RuntimeException("folder not found");
        if (!folder.getOwnerId().equals(user.getId())) throw new RuntimeException("only folder owner can move");
        if (newParentId == null) newParentId = 0L;
        if (folder.getParentId().equals(newParentId)) return;
        if (newParentId > 0) {
            FileFolder target = folderMapper.selectById(newParentId);
            if (target == null || target.getDeleted() == 1) throw new RuntimeException("target folder not found");
            if (target.getLevelCode() != null && target.getLevelCode().contains("/" + id + "/")) throw new RuntimeException("cannot move to own subfolder");
            if (target.getId().equals(id)) throw new RuntimeException("cannot move to self");
        }
        SysUser owner = userService.getById(folder.getOwnerId());
        if (owner == null) owner = user;
        String oldPrefix = buildMinioFolderPrefixFromMemory(folder, owner);
        log.info("[folder-move] id={}, name={}, oldParentId={}, newParentId={}, oldPrefix={}", id, folder.getName(), folder.getParentId(), newParentId, oldPrefix);
        folder.setParentId(newParentId);
        folder.setUpdatedAt(LocalDateTime.now());
        folderMapper.updateById(folder);
        rebuildLevelCodes(folder);
        String newPrefix = buildMinioFolderPrefixFromMemory(folder, owner);
        log.info("[folder-move] newPrefix={}", newPrefix);
        if (oldPrefix.equals(newPrefix)) { log.info("[folder-move] oldPrefix == newPrefix, skip migration"); return; }
        migrateMinioObjects(oldPrefix, newPrefix);
        updateStoragePaths(oldPrefix, newPrefix);
        log.info("[folder-move] move completed: id={}, newParentId={}", id, newParentId);
    }

    @Transactional
    public void delete(Long id, SysUser user) {
        FileFolder folder = baseMapper.selectOne(new LambdaQueryWrapper<FileFolder>().eq(FileFolder::getId, id));
        if (folder == null || folder.getDeleted() == 1) throw new RuntimeException("folder not found");
        if (!folder.getOwnerId().equals(user.getId())) throw new RuntimeException("only folder owner can delete");
        List<FileFolder> subtree = loadSubtree(folder);
        for (FileFolder item : subtree) { item.setDeleted(1); item.setUpdatedAt(LocalDateTime.now()); folderMapper.updateById(item); }
        List<Long> folderIds = getFolderIds(subtree);
        List<FileInfo> files = fileInfoMapper.selectList(new LambdaQueryWrapper<FileInfo>().in(FileInfo::getFolderId, folderIds));
        for (FileInfo file : files) { file.setStatus(2); file.setUpdatedAt(LocalDateTime.now()); fileInfoMapper.updateById(file); }
    }

    @Transactional
    public void restore(Long id, SysUser user) {
        FileFolder folder = baseMapper.selectOne(new LambdaQueryWrapper<FileFolder>().eq(FileFolder::getId, id));
        if (folder == null || folder.getDeleted() != 1) throw new RuntimeException("folder not in trash");
        if (!folder.getOwnerId().equals(user.getId())) throw new RuntimeException("only owner can restore");
        List<FileFolder> subtree = loadSubtreeAll(folder);
        for (FileFolder item : subtree) { item.setDeleted(0); item.setUpdatedAt(LocalDateTime.now()); folderMapper.updateById(item); }
        List<Long> folderIds = getFolderIds(subtree);
        List<FileInfo> files = fileInfoMapper.selectList(new LambdaQueryWrapper<FileInfo>().in(FileInfo::getFolderId, folderIds));
        for (FileInfo file : files) { file.setStatus(1); file.setUpdatedAt(LocalDateTime.now()); fileInfoMapper.updateById(file); }
    }

    @Transactional
    public void permanentDelete(Long id, SysUser user) {
        FileFolder folder = baseMapper.selectOne(new LambdaQueryWrapper<FileFolder>().eq(FileFolder::getId, id));
        if (folder == null || folder.getDeleted() != 1) throw new RuntimeException("folder not in trash");
        if (!folder.getOwnerId().equals(user.getId())) throw new RuntimeException("only owner can permanently delete");
        List<FileFolder> subtree = loadSubtreeAll(folder);
        List<Long> folderIds = getFolderIds(subtree);
        List<FileInfo> files = fileInfoMapper.selectList(new LambdaQueryWrapper<FileInfo>().in(FileInfo::getFolderId, folderIds));
        for (FileInfo file : files) deleteFilePhysical(file);
        SysUser owner = userService.getById(folder.getOwnerId());
        if (owner == null) owner = user;
        deleteMinioPrefix(buildMinioFolderPrefix(folder, owner));
        for (int i = subtree.size() - 1; i >= 0; i--) {
            Long folderId = subtree.get(i).getId();
            permissionService.deleteByTarget(FilePermissionService.TARGET_FOLDER, folderId);
            folderMapper.deleteById(folderId);
        }
    }

    public List<FileFolder> getSharedToMe(SysUser user) {
        Long oaUserId = user.getOaUserId() != null ? user.getOaUserId() : user.getId();
        Long permDeptId = user.getOaDeptId() != null ? user.getOaDeptId() : user.getDeptId();
        List<FileFolder> folders = folderMapper.selectSharedToUser(oaUserId, permDeptId, user.getId());
        for (FileFolder folder : folders) {
            folder.setCanView(true);
            folder.setCanUpload(permissionService.hasFolderPermission(folder.getId(), user, "can_upload"));
            folder.setCanDelete(false);
            folder.setCanShare(permissionService.hasFolderPermission(folder.getId(), user, "can_share"));
            folder.setCanGrant(permissionService.hasFolderPermission(folder.getId(), user, "can_grant"));
        }
        return folders;
    }

    public List<FileFolder> getSubFolders(Long parentId, SysUser user) {
        List<FileFolder> folders = folderMapper.selectSubFolders(parentId);
        List<FileFolder> result = new ArrayList<>();
        for (FileFolder folder : folders) {
            if (!permissionService.hasFolderPermission(folder.getId(), user, "can_view")) continue;
            boolean isOwner = folder.getOwnerId().equals(user.getId());
            folder.setCanView(true);
            folder.setCanUpload(isOwner || permissionService.hasFolderPermission(folder.getId(), user, "can_upload"));
            folder.setCanDelete(isOwner);
            folder.setCanShare(isOwner || permissionService.hasFolderPermission(folder.getId(), user, "can_share"));
            folder.setCanGrant(isOwner || permissionService.hasFolderPermission(folder.getId(), user, "can_grant"));
            result.add(folder);
        }
        return result;
    }

    public long getUsedStorage(Long userId) {
        Long used = fileInfoMapper.sumFileSizeByUser(userId);
        return used != null ? used : 0L;
    }

    /**
     * Copy a shared folder (and all its files) to current user's directory.
     * Creates new folder records owned by current user and copies MinIO objects.
     */
    @Transactional
    public void copySharedFolder(Long sourceFolderId, Long targetFolderId, SysUser user) {
        FileFolder sourceFolder = folderMapper.selectById(sourceFolderId);
        if (sourceFolder == null || sourceFolder.getDeleted() == 1) throw new RuntimeException("source folder not found");
        if (sourceFolder.getOwnerId().equals(user.getId())) throw new RuntimeException("cannot copy your own folder");
        if (!permissionService.hasFolderPermission(sourceFolderId, user, "can_view"))
            throw new RuntimeException("no permission to view this folder");

        // Create new folder for current user
        copyFolderRecursive(sourceFolder, targetFolderId, user);
        log.info("[copy-shared-folder] completed: sourceFolderId={}, targetFolderId={}, userId={}", sourceFolderId, targetFolderId, user.getId());
    }

    private void copyFolderRecursive(FileFolder sourceFolder, Long targetParentId, SysUser user) {
        // Create new folder
        FileFolder newFolder = new FileFolder();
        newFolder.setName(sourceFolder.getName());
        newFolder.setParentId(targetParentId);
        newFolder.setOwnerId(user.getId());
        newFolder.setOwnerName(user.getRealName());
        newFolder.setDeptId(user.getDeptId());
        newFolder.setDeleted(0);
        newFolder.setCreatedAt(LocalDateTime.now());
        newFolder.setUpdatedAt(LocalDateTime.now());
        folderMapper.insert(newFolder);
        String levelCode = targetParentId == 0L ? "0/" + newFolder.getId() : buildLevelCode(targetParentId, newFolder.getId());
        newFolder.setLevelCode(levelCode);
        folderMapper.updateById(newFolder);
        permissionService.grantOwnerPermission(FilePermissionService.TARGET_FOLDER, newFolder.getId(), user);

        // Create MinIO dir
        try {
            String minioPath = buildMinioFolderPath(newFolder, user);
            ByteArrayInputStream emptyStream = new ByteArrayInputStream(new byte[0]);
            minioClient.putObject(PutObjectArgs.builder().bucket(resolveBucket()).object(minioPath).stream(emptyStream, 0, -1).build());
        } catch (Exception e) {
            log.error("[copy-shared-folder] MinIO dir create failed: {}", e.getMessage());
        }

        // Copy files in this folder
        List<FileInfo> files = fileInfoMapper.selectList(new LambdaQueryWrapper<FileInfo>()
                .eq(FileInfo::getFolderId, sourceFolder.getId())
                .eq(FileInfo::getDeleted, 0)
                .eq(FileInfo::getStatus, 1));
        String userDir = buildUserDir(user);
        String newFolderPath = buildFolderNamePath(newFolder.getId());
        for (FileInfo srcFile : files) {
            try {
                String oldPath = srcFile.getStoragePath();
                String fileName = oldPath.substring(oldPath.lastIndexOf('/') + 1);
                StringBuilder sb = new StringBuilder(filesPath).append("/").append(userDir);
                if (newFolderPath != null && !newFolderPath.isEmpty()) sb.append("/").append(newFolderPath);
                sb.append("/").append(fileName);
                String newPath = sb.toString();

                storageService.copyTo(oldPath, newPath);

                FileInfo newInfo = new FileInfo();
                newInfo.setFolderId(newFolder.getId());
                newInfo.setFileName(srcFile.getFileName());
                newInfo.setFileExt(srcFile.getFileExt());
                newInfo.setFileSize(srcFile.getFileSize());
                newInfo.setMimeType(srcFile.getMimeType());
                newInfo.setStorageBucket(srcFile.getStorageBucket());
                newInfo.setStoragePath(newPath);
                newInfo.setMd5(srcFile.getMd5());
                newInfo.setVersion(1);
                newInfo.setUploaderId(user.getId());
                newInfo.setUploaderName(user.getRealName());
                newInfo.setDeptId(user.getDeptId());
                newInfo.setDeptName(user.getDeptName());
                newInfo.setDescription(srcFile.getDescription());
                newInfo.setDownloadCount(0);
                newInfo.setViewCount(0);
                newInfo.setStatus(1);
                newInfo.setDeleted(0);
                newInfo.setCreatedAt(LocalDateTime.now());
                newInfo.setUpdatedAt(LocalDateTime.now());
                fileInfoMapper.insert(newInfo);

                FileVersion newVersion = new FileVersion();
                newVersion.setFileId(newInfo.getId());
                newVersion.setVersion(1);
                newVersion.setFileName(srcFile.getFileName());
                newVersion.setFileSize(srcFile.getFileSize());
                newVersion.setStoragePath(newPath);
                newVersion.setUploaderId(user.getId());
                newVersion.setUploaderName(user.getRealName());
                newVersion.setRemark("copied from shared folder");
                newVersion.setCreatedAt(LocalDateTime.now());
                fileVersionMapper.insert(newVersion);

                permissionService.grantOwnerPermission(FilePermissionService.TARGET_FILE, newInfo.getId(), user);
                log.info("[copy-shared-folder] file copied: {} -> {}", oldPath, newPath);
            } catch (Exception e) {
                log.error("[copy-shared-folder] file copy failed: {}", e.getMessage());
            }
        }

        // Recursively copy sub-folders
        List<FileFolder> subFolders = folderMapper.selectSubFolders(sourceFolder.getId());
        for (FileFolder sub : subFolders) {
            copyFolderRecursive(sub, newFolder.getId(), user);
        }
    }

    private String buildUserDir(SysUser user) {
        Long oaId = user.getOaUserId() != null ? user.getOaUserId() : user.getId();
        String name = user.getUsername() != null ? user.getUsername() : "unknown";
        return oaId + "_" + name;
    }

    private String buildFolderNamePath(Long folderId) {
        if (folderId == null || folderId <= 0) return null;
        List<String> parts = new ArrayList<>();
        Long currentId = folderId;
        while (currentId != null && currentId > 0) {
            FileFolder folder = folderMapper.selectById(currentId);
            if (folder == null) break;
            parts.add(0, folder.getName());
            currentId = folder.getParentId();
        }
        return parts.isEmpty() ? null : String.join("/", parts);
    }

    private String buildLevelCode(Long parentId, Long folderId) {
        FileFolder parent = folderMapper.selectById(parentId);
        if (parent == null || parent.getLevelCode() == null) return "0/" + folderId;
        return parent.getLevelCode() + "/" + folderId;
    }

    private void rebuildLevelCodes(FileFolder folder) {
        String newLevelCode = folder.getParentId() == 0L ? "0/" + folder.getId() : buildLevelCode(folder.getParentId(), folder.getId());
        folder.setLevelCode(newLevelCode);
        folderMapper.updateById(folder);
        List<FileFolder> children = folderMapper.selectByParentIdAndOwner(folder.getId(), folder.getOwnerId());
        for (FileFolder child : children) rebuildLevelCodes(child);
    }

    private String buildMinioFolderPath(FileFolder folder, SysUser user) {
        return buildMinioFolderPrefix(folder, user) + ".keep";
    }

    private String buildMinioFolderPrefix(FileFolder folder, SysUser owner) {
        Long oaId = owner.getOaUserId() != null ? owner.getOaUserId() : owner.getId();
        String userDir = oaId + "_" + owner.getUsername();
        List<String> pathParts = new ArrayList<>();
        pathParts.add(folder.getName());
        Long pid = folder.getParentId();
        while (pid != null && pid > 0) {
            FileFolder p = baseMapper.selectOne(new LambdaQueryWrapper<FileFolder>().eq(FileFolder::getId, pid));
            if (p == null) break;
            pathParts.add(0, p.getName());
            pid = p.getParentId();
        }
        StringBuilder sb = new StringBuilder(filesPath);
        sb.append("/").append(userDir);
        for (String part : pathParts) sb.append("/").append(part);
        sb.append("/");
        return sb.toString();
    }

    private String buildMinioFolderPrefixFromMemory(FileFolder folder, SysUser owner) {
        Long oaId = owner.getOaUserId() != null ? owner.getOaUserId() : owner.getId();
        String userDir = oaId + "_" + owner.getUsername();
        List<String> pathParts = new ArrayList<>();
        pathParts.add(folder.getName());
        Long pid = folder.getParentId();
        while (pid != null && pid > 0) {
            FileFolder p = baseMapper.selectOne(new LambdaQueryWrapper<FileFolder>().eq(FileFolder::getId, pid));
            if (p == null) break;
            pathParts.add(0, p.getName());
            pid = p.getParentId();
        }
        StringBuilder sb = new StringBuilder(filesPath);
        sb.append("/").append(userDir);
        for (String part : pathParts) sb.append("/").append(part);
        sb.append("/");
        return sb.toString();
    }

    private void migrateMinioObjects(String oldPrefix, String newPrefix) {
        if (oldPrefix == null || newPrefix == null || oldPrefix.equals(newPrefix)) { log.info("[minio-migrate] skip"); return; }
        try {
            String bucket = resolveBucket();
            Iterable<Result<Item>> objects = minioClient.listObjects(ListObjectsArgs.builder().bucket(bucket).prefix(oldPrefix).recursive(true).build());
            int count = 0;
            for (Result<Item> result : objects) {
                Item item = result.get();
                String oldObject = item.objectName();
                String newObject = newPrefix + oldObject.substring(oldPrefix.length());
                minioClient.copyObject(CopyObjectArgs.builder().bucket(bucket).object(newObject).source(CopySource.builder().bucket(bucket).object(oldObject).build()).build());
                minioClient.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(oldObject).build());
                count++;
            }
            log.info("[minio-migrate] migrated {} objects: {} -> {}", count, oldPrefix, newPrefix);
        } catch (Exception e) {
            log.error("[minio-migrate] FAILED: {}", e.getMessage(), e);
            throw new RuntimeException("MinIO path migration failed: " + e.getMessage(), e);
        }
    }

    private void updateStoragePaths(String oldPrefix, String newPrefix) {
        List<FileInfo> files = fileInfoMapper.selectList(new LambdaQueryWrapper<FileInfo>().likeRight(FileInfo::getStoragePath, oldPrefix));
        for (FileInfo file : files) {
            String oldPath = file.getStoragePath();
            file.setStoragePath(newPrefix + oldPath.substring(oldPrefix.length()));
            file.setUpdatedAt(LocalDateTime.now());
            fileInfoMapper.updateById(file);
        }
        List<FileVersion> versions = fileVersionMapper.selectList(new LambdaQueryWrapper<FileVersion>().likeRight(FileVersion::getStoragePath, oldPrefix));
        for (FileVersion version : versions) {
            String oldPath = version.getStoragePath();
            version.setStoragePath(newPrefix + oldPath.substring(oldPrefix.length()));
            fileVersionMapper.updateById(version);
        }
    }

    private List<FileFolder> loadSubtree(FileFolder folder) {
        List<FileFolder> subtree = new ArrayList<>();
        subtree.add(folder);
        subtree.addAll(folderMapper.selectByLevelCodePrefix(folder.getLevelCode() + "/"));
        return subtree;
    }

    private List<FileFolder> loadSubtreeAll(FileFolder folder) {
        List<FileFolder> subtree = new ArrayList<>();
        subtree.add(folder);
        subtree.addAll(baseMapper.selectList(new LambdaQueryWrapper<FileFolder>().likeRight(FileFolder::getLevelCode, folder.getLevelCode() + "/")));
        return subtree;
    }

    private List<Long> getFolderIds(List<FileFolder> folders) {
        List<Long> ids = new ArrayList<>();
        for (FileFolder folder : folders) ids.add(folder.getId());
        return ids;
    }

    private void deleteFilePhysical(FileInfo file) {
        Set<String> deletedPaths = new HashSet<>();
        List<FileVersion> versions = fileVersionMapper.selectList(new LambdaQueryWrapper<FileVersion>().eq(FileVersion::getFileId, file.getId()));
        for (FileVersion version : versions) {
            if (version.getStoragePath() != null && deletedPaths.add(version.getStoragePath())) {
                try { minioClient.removeObject(RemoveObjectArgs.builder().bucket(resolveBucket()).object(version.getStoragePath()).build()); } catch (Exception e) { log.error("[delete] version delete failed: {}", e.getMessage()); }
            }
        }
        if (file.getStoragePath() != null && deletedPaths.add(file.getStoragePath())) {
            try { minioClient.removeObject(RemoveObjectArgs.builder().bucket(resolveBucket()).object(file.getStoragePath()).build()); } catch (Exception e) { log.error("[delete] file delete failed: {}", e.getMessage()); }
        }
        fileVersionMapper.delete(new LambdaQueryWrapper<FileVersion>().eq(FileVersion::getFileId, file.getId()));
        permissionService.deleteByTarget(FilePermissionService.TARGET_FILE, file.getId());
        fileInfoMapper.deleteById(file.getId());
    }

    private void deleteMinioPrefix(String prefix) {
        try {
            Iterable<Result<Item>> objects = minioClient.listObjects(ListObjectsArgs.builder().bucket(resolveBucket()).prefix(prefix).recursive(true).build());
            for (Result<Item> result : objects) { minioClient.removeObject(RemoveObjectArgs.builder().bucket(resolveBucket()).object(result.get().objectName()).build()); }
        } catch (Exception e) { log.error("[delete] prefix delete failed: {}", e.getMessage()); }
    }

    private String resolveBucket() {
        return minioConfig.getBucket() != null ? minioConfig.getBucket() : "zhongheng";
    }
}
