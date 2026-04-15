package com.hr.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.HrOffer;
import com.hr.mapper.HrOfferMapper;
import org.springframework.stereotype.Service;

@Service
public class OfferService extends ServiceImpl<HrOfferMapper, HrOffer> {
    
    public HrOffer getByCandidateId(Long candidateId) {
        return baseMapper.selectByCandidateId(candidateId);
    }
    
    public void saveOrUpdateByCandidateId(HrOffer offer) {
        HrOffer existing = baseMapper.selectByCandidateId(offer.getCandidateId());
        if (existing != null) {
            offer.setId(existing.getId());
            updateById(offer);
        } else {
            save(offer);
        }
    }
}
