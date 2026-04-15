package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hr.entity.HrInterviewInvite;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface InterviewInviteMapper extends BaseMapper<HrInterviewInvite> {
    
    @Select("SELECT i.*, c.name as candidate_name, c.apply_position, c.apply_dept_id, " +
            "d.dept_name, u.real_name as inviter_name " +
            "FROM hr_interview_invite i " +
            "LEFT JOIN hr_candidate c ON i.candidate_id = c.id " +
            "LEFT JOIN sys_dept d ON c.apply_dept_id = d.id " +
            "LEFT JOIN sys_user u ON i.inviter_id = u.id " +
            "WHERE c.current_step = 1 " +
            "ORDER BY d.dept_name, c.apply_position, c.name, i.interview_time, u.real_name " +
            "LIMIT #{offset}, #{size}")
    List<HrInterviewInvite> selectInviteListWithDetails(@Param("offset") int offset, @Param("size") int size);
    
    @Select("SELECT COUNT(*) FROM hr_interview_invite i " +
            "LEFT JOIN hr_candidate c ON i.candidate_id = c.id " +
            "WHERE c.current_step = 1")
    long countInviteList();
}
