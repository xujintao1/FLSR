package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.entity.SysPosition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysPositionMapper extends BaseMapper<SysPosition> {
    
    @Select("<script>" +
            "SELECT p.*, d.dept_name, proj.dept_name as project_name FROM sys_position p " +
            "LEFT JOIN sys_dept d ON p.dept_id = d.id " +
            "LEFT JOIN sys_dept proj ON p.project_id = proj.id " +
            "WHERE 1=1 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            "AND p.position_name LIKE CONCAT('%', #{keyword}, '%') " +
            "</if>" +
            "ORDER BY p.id DESC" +
            "</script>")
    IPage<SysPosition> selectPageWithDept(Page<SysPosition> page, @Param("keyword") String keyword);
    
    @Select("<script>" +
            "SELECT p.*, d.dept_name, proj.dept_name as project_name FROM sys_position p " +
            "LEFT JOIN sys_dept d ON p.dept_id = d.id " +
            "LEFT JOIN sys_dept proj ON p.project_id = proj.id " +
            "WHERE p.status = 1 " +
            "<if test='projectId != null'>" +
            "AND p.project_id = #{projectId} " +
            "</if>" +
            "<if test='deptId != null'>" +
            "AND p.dept_id = #{deptId} " +
            "</if>" +
            "ORDER BY p.id DESC" +
            "</script>")
    List<SysPosition> selectByProjectAndDept(@Param("projectId") Long projectId, @Param("deptId") Long deptId);
}
