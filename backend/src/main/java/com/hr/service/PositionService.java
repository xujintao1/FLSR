package com.hr.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.SysPosition;
import com.hr.mapper.SysPositionMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PositionService extends ServiceImpl<SysPositionMapper, SysPosition> {

    public IPage<SysPosition> getPage(int page, int size, String keyword) {
        return baseMapper.selectPageWithDept(new Page<>(page, size), keyword);
    }
    
    public List<SysPosition> getByProjectAndDept(Long projectId, Long deptId) {
        return baseMapper.selectByProjectAndDept(projectId, deptId);
    }
}
