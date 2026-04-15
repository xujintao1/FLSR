package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.entity.HrEmployee;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface HrEmployeeMapper extends BaseMapper<HrEmployee> {
    
    @Select("<script>" +
            "SELECT e.*, d.dept_name, COALESCE(p.project_name, cp.project_name) as project_name FROM hr_employee e " +
            "LEFT JOIN sys_dept d ON e.dept_id = d.id " +
            "LEFT JOIN biz_project p ON e.project_id = p.id " +
            "LEFT JOIN hr_candidate c ON c.emp_id = e.id " +
            "LEFT JOIN biz_project cp ON c.project_id = cp.id " +
            "<where>" +
            "<if test='name != null and name != \"\"'> AND (e.name LIKE CONCAT('%',#{name},'%') OR e.emp_no LIKE CONCAT('%',#{name},'%'))</if>" +
            "<if test='deptId != null'> AND e.dept_id = #{deptId}</if>" +
            "<if test='status != null and status != \"\"'> AND e.status = #{status}</if>" +
            "</where>" +
            "ORDER BY e.create_time DESC" +
            "</script>")
    IPage<HrEmployee> selectPageWithDept(Page<HrEmployee> page, 
                                          @Param("name") String name, 
                                          @Param("deptId") Long deptId, 
                                          @Param("status") String status);
}
