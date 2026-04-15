package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.entity.HrPerformance;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface HrPerformanceMapper extends BaseMapper<HrPerformance> {
    
    @Select("<script>" +
            "SELECT p.*, u.real_name as emp_name " +
            "FROM hr_performance p " +
            "LEFT JOIN sys_user u ON p.emp_id = u.id " +
            "WHERE 1=1 " +
            "<if test='empId != null'> AND p.emp_id = #{empId}</if> " +
            "<if test='period != null and period != \"\"'> AND p.period = #{period}</if> " +
            "ORDER BY p.create_time DESC" +
            "</script>")
    IPage<HrPerformance> selectPageWithEmpName(Page<HrPerformance> page, @Param("empId") Long empId, @Param("period") String period);

    @Select("<script>" +
            "SELECT p.*, u.real_name as emp_name " +
            "FROM hr_performance p " +
            "LEFT JOIN sys_user u ON p.emp_id = u.id " +
            "WHERE 1=1 " +
            "<if test='empId != null'> AND p.emp_id = #{empId}</if> " +
            "<if test='period != null and period != \"\"'> AND p.period = #{period}</if> " +
            "<if test='status != null and status != \"\"'> AND p.status = #{status}</if> " +
            "<if test='viewType == \"myReview\" and evaluatorId != null'> AND p.evaluator_id = #{evaluatorId}</if> " +
            "ORDER BY p.create_time DESC" +
            "</script>")
    IPage<HrPerformance> selectPageWithFilter(Page<HrPerformance> page, 
            @Param("empId") Long empId, 
            @Param("period") String period,
            @Param("status") String status,
            @Param("viewType") String viewType,
            @Param("evaluatorId") Long evaluatorId);
}
