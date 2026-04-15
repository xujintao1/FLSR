package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.entity.HrWorkflowTodo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface HrWorkflowTodoMapper extends BaseMapper<HrWorkflowTodo> {
    
    @Select("<script>" +
            "SELECT t.*, i.title, i.status as instance_status, i.create_time as instance_create_time, " +
            "d.workflow_name, u.real_name as applicant_name, n.node_name " +
            "FROM hr_workflow_todo t " +
            "LEFT JOIN hr_workflow_instance i ON t.instance_id = i.id " +
            "LEFT JOIN hr_workflow_def d ON i.workflow_def_id = d.id " +
            "LEFT JOIN sys_user u ON i.applicant_id = u.id " +
            "LEFT JOIN sys_workflow_node n ON t.node_id = n.id " +
            "WHERE t.user_id = #{userId} AND t.status = 'pending' " +
            "<if test='workflowType != null and workflowType != \"\"'> AND d.workflow_type = #{workflowType}</if> " +
            "ORDER BY t.create_time DESC" +
            "</script>")
    Page<HrWorkflowTodo> selectTodoPage(Page<HrWorkflowTodo> page,
                                        @Param("userId") Long userId,
                                        @Param("workflowType") String workflowType);
    
    @Select("<script>" +
            "SELECT t.*, i.title, i.status as instance_status, i.create_time as instance_create_time, " +
            "d.workflow_name, u.real_name as applicant_name, n.node_name " +
            "FROM hr_workflow_todo t " +
            "LEFT JOIN hr_workflow_instance i ON t.instance_id = i.id " +
            "LEFT JOIN hr_workflow_def d ON i.workflow_def_id = d.id " +
            "LEFT JOIN sys_user u ON i.applicant_id = u.id " +
            "LEFT JOIN sys_workflow_node n ON t.node_id = n.id " +
            "WHERE t.user_id = #{userId} AND t.status = 'done' " +
            "<if test='workflowType != null and workflowType != \"\"'> AND d.workflow_type = #{workflowType}</if> " +
            "ORDER BY t.handle_time DESC" +
            "</script>")
    Page<HrWorkflowTodo> selectDonePage(Page<HrWorkflowTodo> page,
                                        @Param("userId") Long userId,
                                        @Param("workflowType") String workflowType);
    
    @Select("SELECT COUNT(*) FROM hr_workflow_todo WHERE user_id = #{userId} AND status = 'pending'")
    int countPending(@Param("userId") Long userId);
}
