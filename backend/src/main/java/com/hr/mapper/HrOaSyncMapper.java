package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.entity.HrOaSync;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface HrOaSyncMapper extends BaseMapper<HrOaSync> {
    
    @Select("<script>" +
            "SELECT s.*, i.title, i.status as local_status, d.workflow_name, u.real_name as applicant_name " +
            "FROM hr_oa_sync s " +
            "LEFT JOIN hr_workflow_instance i ON s.instance_id = i.id " +
            "LEFT JOIN hr_workflow_def d ON i.workflow_def_id = d.id " +
            "LEFT JOIN sys_user u ON i.applicant_id = u.id " +
            "WHERE 1=1 " +
            "<if test='oaCode != null and oaCode != \"\"'> AND s.oa_code = #{oaCode}</if> " +
            "<if test='syncStatus != null and syncStatus != \"\"'> AND s.sync_status = #{syncStatus}</if> " +
            "<if test='keyword != null and keyword != \"\"'> AND (i.title LIKE CONCAT('%',#{keyword},'%') OR u.real_name LIKE CONCAT('%',#{keyword},'%'))</if> " +
            "ORDER BY s.create_time DESC" +
            "</script>")
    Page<HrOaSync> selectPageWithDetails(Page<HrOaSync> page, 
                                          @Param("oaCode") String oaCode,
                                          @Param("syncStatus") String syncStatus,
                                          @Param("keyword") String keyword);
}
