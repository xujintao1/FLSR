package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.HrRegularApply;
import com.hr.mapper.HrRegularApplyMapper;
import org.springframework.stereotype.Service;

@Service
public class RegularApplyService extends ServiceImpl<HrRegularApplyMapper, HrRegularApply> {

    public HrRegularApply getByCandidateId(Long candidateId) {
        return this.getOne(new LambdaQueryWrapper<HrRegularApply>()
                .eq(HrRegularApply::getCandidateId, candidateId)
                .orderByDesc(HrRegularApply::getCreateTime)
                .last("LIMIT 1"));
    }
}
