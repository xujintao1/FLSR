package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.entity.HrPerformanceConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface HrPerformanceConfigMapper extends BaseMapper<HrPerformanceConfig> {
    
    @Select("SELECT c.*, u1.real_name as emp_name, u2.real_name as evaluator_name " +
            "FROM hr_performance_config c " +
            "LEFT JOIN sys_user u1 ON c.emp_id = u1.id " +
            "LEFT JOIN sys_user u2 ON c.evaluator_id = u2.id " +
            "ORDER BY c.create_time DESC")
    IPage<HrPerformanceConfig> selectPageWithNames(Page<HrPerformanceConfig> page);

    @Select("SELECT c.*, u1.real_name as emp_name, u2.real_name as evaluator_name " +
            "FROM hr_performance_config c " +
            "LEFT JOIN sys_user u1 ON c.emp_id = u1.id " +
            "LEFT JOIN sys_user u2 ON c.evaluator_id = u2.id " +
            "WHERE c.enabled = 1 " +
            "ORDER BY c.create_time DESC")
    List<HrPerformanceConfig> selectEnabledList();

    @Select("SELECT c.*, u2.real_name as evaluator_name " +
            "FROM hr_performance_config c " +
            "LEFT JOIN sys_user u2 ON c.evaluator_id = u2.id " +
            "WHERE c.emp_id = #{empId} AND c.enabled = 1")
    HrPerformanceConfig selectByEmpId(@Param("empId") Long empId);
}
