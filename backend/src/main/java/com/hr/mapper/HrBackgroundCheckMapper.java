package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hr.entity.HrBackgroundCheck;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface HrBackgroundCheckMapper extends BaseMapper<HrBackgroundCheck> {
    
    @Select("SELECT * FROM hr_background_check WHERE candidate_id = #{candidateId} ORDER BY id DESC LIMIT 1")
    HrBackgroundCheck selectByCandidateId(Long candidateId);
}
