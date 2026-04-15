package com.hr.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.HrPerformance;
import com.hr.mapper.HrPerformanceMapper;
import com.hr.util.SecurityUtils;
import org.springframework.stereotype.Service;

@Service
public class PerformanceService extends ServiceImpl<HrPerformanceMapper, HrPerformance> {

    public IPage<HrPerformance> getPage(Page<HrPerformance> page, Long empId, String period, String status, String viewType, Long evaluatorId) {
        return baseMapper.selectPageWithFilter(page, empId, period, status, viewType, evaluatorId);
    }
}
