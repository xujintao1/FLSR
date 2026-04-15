package com.hr.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.HrInterview;
import com.hr.mapper.HrInterviewMapper;
import org.springframework.stereotype.Service;

@Service
public class InterviewService extends ServiceImpl<HrInterviewMapper, HrInterview> {
    
    public HrInterview getByCandidateId(Long candidateId) {
        return baseMapper.selectByCandidateId(candidateId);
    }
    
    public void saveOrUpdateByCandidateId(HrInterview interview) {
        HrInterview existing = baseMapper.selectByCandidateId(interview.getCandidateId());
        if (existing != null) {
            interview.setId(existing.getId());
            updateById(interview);
        } else {
            save(interview);
        }
    }
}
