package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.entity.HrRecruitDemand;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface HrRecruitDemandMapper extends BaseMapper<HrRecruitDemand> {
    
    @Select("<script>" +
            "SELECT d.*, dept.dept_name, u.real_name as applicant_name " +
            "FROM hr_recruit_demand d " +
            "LEFT JOIN sys_dept dept ON d.dept_id = dept.id " +
            "LEFT JOIN sys_user u ON d.applicant_id = u.id " +
            "WHERE 1=1 " +
            "<if test='status != null and status != \"\"'> AND d.status = #{status}</if> " +
            "<if test='deptId != null'> AND d.dept_id = #{deptId}</if> " +
            "<if test='keyword != null and keyword != \"\"'> AND (d.title LIKE CONCAT('%',#{keyword},'%') OR d.position_name LIKE CONCAT('%',#{keyword},'%'))</if> " +
            "ORDER BY d.create_time DESC" +
            "</script>")
    Page<HrRecruitDemand> selectPageWithDetails(Page<HrRecruitDemand> page,
                                                 @Param("status") String status,
                                                 @Param("deptId") Long deptId,
                                                 @Param("keyword") String keyword);
}
