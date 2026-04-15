package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hr.entity.HrOaWorkflowMapping;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface HrOaWorkflowMappingMapper extends BaseMapper<HrOaWorkflowMapping> {
    
    /**
     * 根据人力系统流程类型查询OA流程映射
     */
    @Select("SELECT * FROM hr_oa_workflow_mapping WHERE hr_workflow_type = #{hrWorkflowType} AND status = 1")
    HrOaWorkflowMapping selectByHrWorkflowType(@Param("hrWorkflowType") String hrWorkflowType);
}
