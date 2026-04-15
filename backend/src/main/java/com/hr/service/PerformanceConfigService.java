package com.hr.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.HrPerformanceConfig;
import com.hr.mapper.HrPerformanceConfigMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PerformanceConfigService extends ServiceImpl<HrPerformanceConfigMapper, HrPerformanceConfig> {

    public IPage<HrPerformanceConfig> getPage(Page<HrPerformanceConfig> page) {
        return baseMapper.selectPageWithNames(page);
    }

    public List<HrPerformanceConfig> getEnabledList() {
        return baseMapper.selectEnabledList();
    }

    public HrPerformanceConfig getByEmpId(Long empId) {
        return baseMapper.selectByEmpId(empId);
    }
}
