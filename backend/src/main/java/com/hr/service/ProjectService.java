package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.BizProject;
import com.hr.mapper.BizProjectMapper;
import org.springframework.stereotype.Service;

@Service
public class ProjectService extends ServiceImpl<BizProjectMapper, BizProject> {

    public IPage<BizProject> getPage(Page<BizProject> page, String projectName, String status) {
        LambdaQueryWrapper<BizProject> wrapper = new LambdaQueryWrapper<>();
        if (projectName != null && !projectName.isEmpty()) {
            wrapper.like(BizProject::getProjectName, projectName);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(BizProject::getStatus, status);
        }
        wrapper.orderByDesc(BizProject::getCreateTime);
        return page(page, wrapper);
    }
}
