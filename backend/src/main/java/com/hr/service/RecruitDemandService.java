package com.hr.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.HrRecruitDemand;
import com.hr.mapper.HrRecruitDemandMapper;
import org.springframework.stereotype.Service;

@Service
public class RecruitDemandService extends ServiceImpl<HrRecruitDemandMapper, HrRecruitDemand> {

    public Page<HrRecruitDemand> pageDemands(Page<HrRecruitDemand> page, String status, 
                                              Long deptId, String keyword) {
        return baseMapper.selectPageWithDetails(page, status, deptId, keyword);
    }
}
