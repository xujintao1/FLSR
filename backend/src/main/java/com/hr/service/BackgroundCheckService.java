package com.hr.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.HrBackgroundCheck;
import com.hr.mapper.HrBackgroundCheckMapper;
import org.springframework.stereotype.Service;

@Service
public class BackgroundCheckService extends ServiceImpl<HrBackgroundCheckMapper, HrBackgroundCheck> {
    
    public HrBackgroundCheck getByCandidateId(Long candidateId) {
        return baseMapper.selectByCandidateId(candidateId);
    }
    
    public void saveOrUpdateByCandidateId(HrBackgroundCheck check) {
        HrBackgroundCheck existing = baseMapper.selectByCandidateId(check.getCandidateId());
        if (existing != null) {
            check.setId(existing.getId());
            updateById(check);
        } else {
            save(check);
        }
    }
}
