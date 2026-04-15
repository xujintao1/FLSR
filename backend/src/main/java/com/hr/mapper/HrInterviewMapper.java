package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hr.entity.HrInterview;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface HrInterviewMapper extends BaseMapper<HrInterview> {
    
    @Select("SELECT * FROM hr_interview WHERE candidate_id = #{candidateId} ORDER BY id DESC LIMIT 1")
    HrInterview selectByCandidateId(Long candidateId);
}
