package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hr.entity.HrOffer;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface HrOfferMapper extends BaseMapper<HrOffer> {
    
    @Select("SELECT * FROM hr_offer WHERE candidate_id = #{candidateId} ORDER BY id DESC LIMIT 1")
    HrOffer selectByCandidateId(Long candidateId);
}
