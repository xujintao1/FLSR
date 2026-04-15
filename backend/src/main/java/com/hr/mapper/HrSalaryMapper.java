package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.entity.HrSalary;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface HrSalaryMapper extends BaseMapper<HrSalary> {
    
    @Select("<script>" +
            "SELECT s.*, e.name as emp_name, e.emp_no, d.dept_name " +
            "FROM hr_salary s " +
            "LEFT JOIN hr_employee e ON s.emp_id = e.id " +
            "LEFT JOIN sys_dept d ON e.dept_id = d.id " +
            "WHERE 1=1 " +
            "<if test='empId != null'> AND s.emp_id = #{empId}</if> " +
            "<if test='month != null and month != \"\"'> AND s.month = #{month}</if> " +
            "ORDER BY s.month DESC, s.create_time DESC" +
            "</script>")
    IPage<HrSalary> selectPageWithEmpInfo(Page<HrSalary> page, @Param("empId") Long empId, @Param("month") String month);
}
