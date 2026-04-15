package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.entity.SysWorkflowInstance;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface SysWorkflowInstanceMapper extends BaseMapper<SysWorkflowInstance> {
    
    @Select("<script>" +
            "SELECT i.*, d.workflow_name, u.real_name as applicant_name, n.node_name as current_node_name " +
            "FROM hr_workflow_instance i " +
            "LEFT JOIN hr_workflow_def d ON i.workflow_def_id = d.id " +
            "LEFT JOIN sys_user u ON i.applicant_id = u.id " +
            "LEFT JOIN sys_workflow_node n ON i.current_node_id = n.id " +
            "WHERE 1=1 " +
            "<if test='workflowType != null and workflowType != \"\"'> AND d.workflow_type = #{workflowType}</if> " +
            "<if test='status != null and status != \"\"'> AND i.status = #{status}</if> " +
            "<if test='keyword != null and keyword != \"\"'> AND (i.title LIKE CONCAT('%',#{keyword},'%') OR u.real_name LIKE CONCAT('%',#{keyword},'%'))</if> " +
            "ORDER BY i.create_time DESC" +
            "</script>")
    Page<SysWorkflowInstance> selectPageWithDetails(Page<SysWorkflowInstance> page,
                                                     @Param("workflowType") String workflowType,
                                                     @Param("status") String status,
                                                     @Param("keyword") String keyword);

    @Select("SELECT i.id, i.title, i.status, i.create_time, i.business_type, " +
            "d.workflow_name, d.workflow_type, u.real_name as applicant_name, e.employee_no " +
            "FROM hr_workflow_instance i " +
            "LEFT JOIN hr_workflow_def d ON i.workflow_def_id = d.id " +
            "LEFT JOIN sys_user u ON i.applicant_id = u.id " +
            "LEFT JOIN hr_employee e ON i.target_emp_id = e.id " +
            "WHERE i.status = 'pending' AND e.employee_no = #{employeeNo} " +
            "ORDER BY i.create_time DESC")
    List<Map<String, Object>> selectPendingByEmployeeNo(@Param("employeeNo") String employeeNo);

    /**
     * 获取完整的流程实例信息（包含关联数据，用于OA同步）
     */
    @Select("SELECT i.*, " +
            "d.workflow_name, d.workflow_type, " +
            "u.real_name as applicant_name, " +
            "COALESCE(dept.dept_name, '') as dept_name, " +
            "n.node_name as current_node_name " +
            "FROM hr_workflow_instance i " +
            "LEFT JOIN hr_workflow_def d ON i.workflow_def_id = d.id " +
            "LEFT JOIN sys_user u ON i.applicant_id = u.id " +
            "LEFT JOIN sys_dept dept ON u.dept_id = dept.id " +
            "LEFT JOIN sys_workflow_node n ON i.current_node_id = n.id " +
            "WHERE i.id = #{instanceId}")
    SysWorkflowInstance selectInstanceWithDetails(@Param("instanceId") Long instanceId);
}
