package com.hr.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.FileFolder;
import com.hr.entity.FileInfo;
import com.hr.entity.FilePermission;
import com.hr.entity.FilePermissionExclude;
import com.hr.entity.SysUser;
import com.hr.mapper.FileFolderMapper;
import com.hr.mapper.FileInfoMapper;
import com.hr.mapper.FilePermissionMapper;
import com.hr.mapper.FilePermissionExcludeMapper;
import com.hr.mapper.FileShareDismissMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class FilePermissionService extends ServiceImpl<FilePermissionMapper, FilePermission> {

    @Autowired
    private FilePermissionMapper permissionMapper;
    @Autowired
    private FileFolderMapper folderMapper;
    @Autowired
    private FileInfoMapper fileInfoMapper;
    @Autowired
    private UserService userService;
    @Autowired
    private FilePermissionExcludeMapper excludeMapper;
    @Autowired
    private FileShareDismissMapper dismissMapper;

    public static final int TARGET_FILE   = 1;
    public static final int TARGET_FOLDER = 2;
    public static final int GRANTEE_USER  = 1;
    public static final int GRANTEE_DEPT  = 2;
    public static final int GRANTEE_ROLE  = 3;
    public static final int GRANTEE_ALL   = 4;

    /**
     * 判断用户是否有指定文件的某项权限
     */
    public boolean hasFilePermission(Long fileId, SysUser user, String permission) {
        FileInfo file = fileInfoMapper.selectById(fileId);
        if (file == null || file.getDeleted() == 1) return false;
        if (file.getUploaderId().equals(user.getId())) return true;

        // 使用 oaUserId 进行权限匹配（授权时使用的是 OA 用户 ID）
        Long permUserId = userService.getPermissionUserId(user);
        
        Long permDeptId = userService.getPermissionDeptId(user);
        
        // 检查是否被排除（用户或部门或全员）
        if (isExcluded(TARGET_FILE, fileId, GRANTEE_USER, permUserId)) return false;
        if (permDeptId != null && isExcluded(TARGET_FILE, fileId, GRANTEE_DEPT, permDeptId)) return false;
        if (isExcluded(TARGET_FILE, fileId, GRANTEE_ALL, null)) return false;
        
        List<FilePermission> perms = permissionMapper.selectEffectivePermissions(
            TARGET_FILE, fileId, permUserId, permDeptId, user.getRoleId()
        );
        if (perms.isEmpty()) {
            return hasFolderPermissionWithExcludeCheck(file.getFolderId(), user, permission, TARGET_FILE, fileId);
        }
        return mergePermission(perms, permission);
    }

    /**
     * 判断用户是否有指定文件夹的某项权限
     */
    public boolean hasFolderPermission(Long folderId, SysUser user, String permission) {
        return hasFolderPermissionWithExcludeCheck(folderId, user, permission, TARGET_FOLDER, folderId);
    }
    
    /**
     * 判断用户是否有指定文件夹的某项权限（带排除检查）
     * @param originalTargetType 原始请求的目标类型
     * @param originalTargetId 原始请求的目标ID
     */
    private boolean hasFolderPermissionWithExcludeCheck(Long folderId, SysUser user, String permission, 
            Integer originalTargetType, Long originalTargetId) {
        if (folderId == null || folderId == 0L) return false;
        FileFolder folder = folderMapper.selectById(folderId);
        if (folder == null || folder.getDeleted() == 1) return false;
        if (folder.getOwnerId().equals(user.getId())) return true;

        // 使用 oaUserId 进行权限匹配
        Long permUserId = userService.getPermissionUserId(user);
        
        Long permDeptId = userService.getPermissionDeptId(user);
        
        // 检查原始目标是否被排除（当从父级继承权限时检查）
        if (isExcluded(originalTargetType, originalTargetId, GRANTEE_USER, permUserId)) return false;
        if (permDeptId != null && isExcluded(originalTargetType, originalTargetId, GRANTEE_DEPT, permDeptId)) return false;
        if (isExcluded(originalTargetType, originalTargetId, GRANTEE_ALL, null)) return false;
        
        List<FilePermission> perms = permissionMapper.selectEffectivePermissions(
            TARGET_FOLDER, folderId, permUserId, permDeptId, user.getRoleId()
        );
        if (!perms.isEmpty()) {
            boolean hasInherit = perms.stream().anyMatch(p -> p.getInherit() == 1);
            if (mergePermission(perms, permission)) return true;
            if (!hasInherit) return false;
        }
        if (folder.getParentId() != null && folder.getParentId() != 0L) {
            return hasFolderPermissionWithExcludeCheck(folder.getParentId(), user, permission, originalTargetType, originalTargetId);
        }
        return false;
    }

    /**
     * 授予权限（创建者或有 can_grant 的人可以调用）
     */
    @Transactional
    public void grantPermission(FilePermission permission, SysUser grantor) {
        boolean canGrant = false;
        if (permission.getTargetType() == TARGET_FILE) {
            FileInfo file = fileInfoMapper.selectById(permission.getTargetId());
            canGrant = file != null && file.getUploaderId().equals(grantor.getId());
            if (!canGrant) canGrant = hasFilePermission(permission.getTargetId(), grantor, "can_grant");
        } else {
            FileFolder folder = folderMapper.selectById(permission.getTargetId());
            canGrant = folder != null && folder.getOwnerId().equals(grantor.getId());
            if (!canGrant) canGrant = hasFolderPermission(permission.getTargetId(), grantor, "can_grant");
        }
        if (!canGrant) throw new RuntimeException("无授权权限");

        permission.setGrantorId(grantor.getId());
        permission.setGrantorName(grantor.getRealName());
        permission.setCreatedAt(LocalDateTime.now());

        FilePermission existing = permissionMapper.selectOne(
            permission.getTargetType(), permission.getTargetId(),
            permission.getGranteeType(), permission.getGranteeId()
        );
        if (existing != null) {
            permission.setId(existing.getId());
            permissionMapper.updateById(permission);
        } else {
            permissionMapper.insert(permission);
        }

        // 清除相关用户的 dismiss 记录，确保重新授权后用户能看到共享内容
        clearDismissForGrant(permission);
    }

    /**
     * 授权时清除相关用户的 dismiss 记录
     * 场景：用户先 dismiss 了某个共享文件，后来文件所有者重新通过部门/全员授权，
     * 此时需要清除 dismiss 记录使用户能重新看到该文件
     */
    private void clearDismissForGrant(FilePermission permission) {
        Integer targetType = permission.getTargetType();
        Long targetId = permission.getTargetId();
        int granteeType = permission.getGranteeType();

        if (granteeType == GRANTEE_USER) {
            // 授权给个人：根据 OA 用户 ID 找到本地用户，清除其 dismiss
            Long granteeId = permission.getGranteeId();
            SysUser grantee = findLocalUserByOaUserId(granteeId);
            if (grantee != null) {
                dismissMapper.deleteByUserAndTarget(grantee.getId(), targetType, targetId);
            }
        } else if (granteeType == GRANTEE_DEPT || granteeType == GRANTEE_ALL) {
            // 授权给部门或全员：清除该目标的所有 dismiss 记录
            dismissMapper.deleteAllByTarget(targetType, targetId);
        }
    }

    private SysUser findLocalUserByOaUserId(Long oaUserId) {
        if (oaUserId == null) return null;
        return userService.lambdaQuery().eq(SysUser::getOaUserId, oaUserId).one();
    }

    /**
     * 更新权限
     */
    @Transactional
    public void updatePermission(FilePermission permission, SysUser operator) {
        FilePermission existing = permissionMapper.selectById(permission.getId());
        if (existing == null) throw new RuntimeException("权限记录不存在");
        
        // 检查是否有权限修改（授权人或文件所有者）
        boolean canUpdate = existing.getGrantorId().equals(operator.getId());
        if (!canUpdate) {
            if (existing.getTargetType() == TARGET_FILE) {
                FileInfo file = fileInfoMapper.selectById(existing.getTargetId());
                canUpdate = file != null && file.getUploaderId().equals(operator.getId());
            } else {
                FileFolder folder = folderMapper.selectById(existing.getTargetId());
                canUpdate = folder != null && folder.getOwnerId().equals(operator.getId());
            }
        }
        if (!canUpdate) throw new RuntimeException("无权修改此授权");
        
        // 更新权限字段
        existing.setCanView(permission.getCanView());
        existing.setCanDownload(permission.getCanDownload());
        existing.setCanEdit(permission.getCanEdit());
        existing.setCanDelete(permission.getCanDelete());
        existing.setCanShare(permission.getCanShare());
        existing.setCanGrant(permission.getCanGrant());
        existing.setCanUpload(permission.getCanUpload());
        existing.setExpireAt(permission.getExpireAt());
        existing.setInherit(permission.getInherit());
        
        permissionMapper.updateById(existing);
    }

    /**
     * 撤销权限
     */
    @Transactional
    public void revokePermission(Long permissionId, SysUser operator) {
        FilePermission perm = permissionMapper.selectById(permissionId);
        if (perm == null) throw new RuntimeException("权限记录不存在");
        if (!perm.getGrantorId().equals(operator.getId())) {
            boolean isOwner = false;
            if (perm.getTargetType() == TARGET_FILE) {
                FileInfo file = fileInfoMapper.selectById(perm.getTargetId());
                isOwner = file != null && file.getUploaderId().equals(operator.getId());
            } else {
                FileFolder folder = folderMapper.selectById(perm.getTargetId());
                isOwner = folder != null && folder.getOwnerId().equals(operator.getId());
            }
            if (!isOwner) throw new RuntimeException("无权撤销此授权");
        }
        permissionMapper.deleteById(permissionId);
    }

    /**
     * 查询某个目标的所有权限列表
     */
    public List<FilePermission> listPermissions(Integer targetType, Long targetId) {
        return permissionMapper.selectByTarget(targetType, targetId);
    }

    /**
     * 查询权限列表，并标记当前用户是否可以管理每条权限
     * 只有文件/文件夹所有者或授权创建者才能编辑/撤销权限
     * 同时查询从父级文件夹继承的权限
     */
    public List<FilePermission> listPermissionsWithManageFlag(Integer targetType, Long targetId, SysUser currentUser) {
        List<FilePermission> perms = new java.util.ArrayList<>(permissionMapper.selectByTarget(targetType, targetId));
        
        // 标记直接权限
        for (FilePermission perm : perms) {
            perm.setInherited(false);
        }
        
        // 查找父级文件夹的继承权限
        Long parentId = null;
        if (targetType == TARGET_FILE) {
            FileInfo file = fileInfoMapper.selectById(targetId);
            if (file != null) {
                parentId = file.getFolderId();
            }
        } else {
            FileFolder folder = folderMapper.selectById(targetId);
            if (folder != null) {
                parentId = folder.getParentId();
            }
        }
        
        // 收集已有的被授权人（用于去重）
        java.util.Set<String> existingGrantees = new java.util.HashSet<>();
        for (FilePermission perm : perms) {
            existingGrantees.add(perm.getGranteeType() + "_" + perm.getGranteeId());
        }
        
        // 递归查找父级文件夹的继承权限
        while (parentId != null && parentId > 0) {
            FileFolder parentFolder = folderMapper.selectById(parentId);
            if (parentFolder == null) break;
            
            List<FilePermission> parentPerms = permissionMapper.selectByTarget(TARGET_FOLDER, parentId);
            for (FilePermission perm : parentPerms) {
                // 只添加设置了"继承子级"的权限
                if (perm.getInherit() != null && perm.getInherit() == 1) {
                    // 去重：如果已经有这个被授权人的权限，跳过
                    String key = perm.getGranteeType() + "_" + perm.getGranteeId();
                    if (existingGrantees.contains(key)) {
                        continue;
                    }
                    // 检查是否被排除
                    if (isExcluded(targetType, targetId, perm.getGranteeType(), perm.getGranteeId())) {
                        continue;
                    }
                    existingGrantees.add(key);
                    
                    perm.setInherited(true);
                    perm.setInheritedFrom(parentFolder.getName());
                    perms.add(perm);
                }
            }
            parentId = parentFolder.getParentId();
        }
        
        // 判断当前用户是否是所有者
        boolean isOwner = false;
        if (targetType == TARGET_FILE) {
            FileInfo file = fileInfoMapper.selectById(targetId);
            isOwner = file != null && file.getUploaderId().equals(currentUser.getId());
        } else {
            FileFolder folder = folderMapper.selectById(targetId);
            isOwner = folder != null && folder.getOwnerId().equals(currentUser.getId());
        }
        
        // 设置权限的可管理标记
        for (FilePermission perm : perms) {
            if (perm.getInherited() != null && perm.getInherited()) {
                // 继承的权限：所有者可以在子级撤销（创建排除记录），但不能编辑
                perm.setCanManage(isOwner);
            } else {
                // 直接权限：所有者或授权创建者可以管理
                boolean canManage = isOwner || perm.getGrantorId().equals(currentUser.getId());
                perm.setCanManage(canManage);
            }
        }
        
        return perms;
    }

    /**
     * 为新上传的文件自动授予创建者全部权限（内部调用）
     */
    @Transactional
    public void grantOwnerPermission(Integer targetType, Long targetId, SysUser owner) {
        Long permUserId = userService.getPermissionUserId(owner);
        FilePermission perm = new FilePermission();
        perm.setTargetType(targetType);
        perm.setTargetId(targetId);
        perm.setGranteeType(GRANTEE_USER);
        perm.setGranteeId(permUserId);
        perm.setGranteeName(owner.getRealName());
        perm.setGrantorId(owner.getId());
        perm.setGrantorName(owner.getRealName());
        perm.setCanView(1);
        perm.setCanDownload(1);
        perm.setCanUpload(1);
        perm.setCanEdit(1);
        perm.setCanDelete(1);
        perm.setCanShare(1);
        perm.setCanGrant(1);
        perm.setInherit(1);
        perm.setCreatedAt(LocalDateTime.now());
        permissionMapper.insert(perm);
    }

    private boolean mergePermission(List<FilePermission> perms, String field) {
        for (FilePermission p : perms) {
            Integer val = null;
            if ("can_view".equals(field)) val = p.getCanView();
            else if ("can_download".equals(field)) val = p.getCanDownload();
            else if ("can_upload".equals(field)) val = p.getCanUpload();
            else if ("can_edit".equals(field)) val = p.getCanEdit();
            else if ("can_delete".equals(field)) val = p.getCanDelete();
            else if ("can_share".equals(field)) val = p.getCanShare();
            else if ("can_grant".equals(field)) val = p.getCanGrant();
            if (val != null && val == 1) return true;
        }
        return false;
    }

    /**
     * 排除继承的权限（在子级撤销继承权限时调用）
     */
    @Transactional
    public void excludeInheritedPermission(Integer targetType, Long targetId, Integer granteeType, Long granteeId) {
        // 检查是否已存在排除记录
        if (excludeMapper.existsExclude(targetType, targetId, granteeType, granteeId) > 0) {
            return;
        }
        FilePermissionExclude exclude = new FilePermissionExclude();
        exclude.setTargetType(targetType);
        exclude.setTargetId(targetId);
        exclude.setGranteeType(granteeType);
        exclude.setGranteeId(granteeId);
        exclude.setCreatedAt(LocalDateTime.now());
        excludeMapper.insert(exclude);
    }

    /**
     * 取消排除（恢复继承权限）
     */
    @Transactional
    public void cancelExclude(Integer targetType, Long targetId, Integer granteeType, Long granteeId) {
        excludeMapper.deleteExclude(targetType, targetId, granteeType, granteeId);
    }

    /**
     * 检查是否被排除
     */
    public boolean isExcluded(Integer targetType, Long targetId, Integer granteeType, Long granteeId) {
        return excludeMapper.existsExclude(targetType, targetId, granteeType, granteeId) > 0;
    }

    /**
     * 删除指定目标的所有权限记录
     */
    public void deleteByTarget(Integer targetType, Long targetId) {
        permissionMapper.deleteByTarget(targetType, targetId);
    }
}
