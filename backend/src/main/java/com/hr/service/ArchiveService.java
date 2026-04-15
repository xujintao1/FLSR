package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.AdminArchive;
import com.hr.mapper.AdminArchiveMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ArchiveService extends ServiceImpl<AdminArchiveMapper, AdminArchive> {

    public Page<AdminArchive> getPage(Integer current, Integer size, String archiveNo, String archiveName,
                                       String archiveType, String department, String keeper, String status) {
        LambdaQueryWrapper<AdminArchive> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(archiveNo)) {
            wrapper.like(AdminArchive::getArchiveNo, archiveNo);
        }
        if (StringUtils.hasText(archiveName)) {
            wrapper.like(AdminArchive::getArchiveName, archiveName);
        }
        if (StringUtils.hasText(archiveType)) {
            wrapper.eq(AdminArchive::getArchiveType, archiveType);
        }
        if (StringUtils.hasText(department)) {
            wrapper.like(AdminArchive::getDepartment, department);
        }
        if (StringUtils.hasText(keeper)) {
            wrapper.like(AdminArchive::getKeeper, keeper);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(AdminArchive::getStatus, status);
        }
        wrapper.orderByDesc(AdminArchive::getCreateTime);
        return page(new Page<>(current, size), wrapper);
    }

    public java.util.List<AdminArchive> getList(String archiveNo, String archiveName, String archiveType,
                                                  String department, String keeper, String status) {
        LambdaQueryWrapper<AdminArchive> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(archiveNo)) {
            wrapper.like(AdminArchive::getArchiveNo, archiveNo);
        }
        if (StringUtils.hasText(archiveName)) {
            wrapper.like(AdminArchive::getArchiveName, archiveName);
        }
        if (StringUtils.hasText(archiveType)) {
            wrapper.eq(AdminArchive::getArchiveType, archiveType);
        }
        if (StringUtils.hasText(department)) {
            wrapper.like(AdminArchive::getDepartment, department);
        }
        if (StringUtils.hasText(keeper)) {
            wrapper.like(AdminArchive::getKeeper, keeper);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(AdminArchive::getStatus, status);
        }
        wrapper.orderByDesc(AdminArchive::getCreateTime);
        return list(wrapper);
    }
}
