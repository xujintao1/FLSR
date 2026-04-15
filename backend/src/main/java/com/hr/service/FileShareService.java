package com.hr.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.FileShare;
import com.hr.entity.SysUser;
import com.hr.mapper.FileShareMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class FileShareService extends ServiceImpl<FileShareMapper, FileShare> {

    @Autowired private FileShareMapper shareMapper;
    @Autowired private FilePermissionService permissionService;
    @Autowired private PasswordEncoder passwordEncoder;

    /**
     * 创建分享链接
     */
    @Transactional
    public FileShare createShare(FileShare share, SysUser user) {
        Integer targetType = share.getTargetType();
        Long targetId = share.getTargetId();

        boolean canShare = targetType == 1
            ? permissionService.hasFilePermission(targetId, user, "can_share")
            : permissionService.hasFolderPermission(targetId, user, "can_share");
        if (!canShare) throw new RuntimeException("无分享权限");

        share.setToken(UUID.randomUUID().toString().replace("-", ""));
        share.setSharerId(user.getId());
        share.setSharerName(user.getRealName());
        share.setAccessCount(0);
        share.setStatus(1);
        share.setCreatedAt(LocalDateTime.now());

        if (share.getPassword() != null && !share.getPassword().isBlank()) {
            share.setPassword(passwordEncoder.encode(share.getPassword()));
            share.setHasPassword(true);
        } else {
            share.setPassword(null);
        }

        if (share.getAllowView() == null) share.setAllowView(1);
        if (share.getAllowDownload() == null) share.setAllowDownload(0);
        if (share.getAllowUpload() == null) share.setAllowUpload(0);

        shareMapper.insert(share);
        return share;
    }

    /**
     * 验证分享链接访问（校验密码和有效期）
     */
    public FileShare validateShare(String token, String inputPassword) {
        FileShare share = shareMapper.selectByToken(token);
        if (share == null) throw new RuntimeException("分享链接不存在或已失效");
        if (share.getStatus() != 1) throw new RuntimeException("分享链接已撤销");
        if (share.getExpireAt() != null && share.getExpireAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("分享链接已过期");
        }
        if (share.getMaxAccess() != null && share.getAccessCount() >= share.getMaxAccess()) {
            throw new RuntimeException("分享链接访问次数已达上限");
        }
        if (share.getPassword() != null) {
            if (inputPassword == null || inputPassword.isBlank()) {
                throw new RuntimeException("请输入访问密码");
            }
            if (!passwordEncoder.matches(inputPassword, share.getPassword())) {
                throw new RuntimeException("访问密码错误");
            }
        }
        shareMapper.incrementAccessCount(share.getId());
        share.setHasPassword(share.getPassword() != null);
        return share;
    }

    /**
     * 我的分享列表
     */
    public List<FileShare> myShares(SysUser user) {
        List<FileShare> shares = shareMapper.selectBySharerId(user.getId());
        shares.forEach(s -> {
            s.setHasPassword(s.getPassword() != null);
            s.setExpired(s.getExpireAt() != null && s.getExpireAt().isBefore(LocalDateTime.now()));
            s.setPassword(null);
        });
        return shares;
    }

    /**
     * 撤销分享
     */
    @Transactional
    public void revokeShare(Long shareId, SysUser user) {
        FileShare share = shareMapper.selectById(shareId);
        if (share == null) throw new RuntimeException("分享记录不存在");
        if (!share.getSharerId().equals(user.getId())) throw new RuntimeException("无权撤销他人分享");
        share.setStatus(2);
        shareMapper.updateById(share);
    }
}
