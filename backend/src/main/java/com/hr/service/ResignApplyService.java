package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.HrResignApply;
import com.hr.mapper.HrResignApplyMapper;
import org.springframework.stereotype.Service;

@Service
public class ResignApplyService extends ServiceImpl<HrResignApplyMapper, HrResignApply> {

    public HrResignApply getByCandidateId(Long candidateId) {
        return this.getOne(new LambdaQueryWrapper<HrResignApply>()
                .eq(HrResignApply::getCandidateId, candidateId)
                .orderByDesc(HrResignApply::getCreateTime)
                .last("LIMIT 1"));
    }
}
