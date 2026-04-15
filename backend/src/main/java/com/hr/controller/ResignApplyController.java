package com.hr.controller;

import com.hr.common.Result;
import com.hr.entity.HrResignApply;
import com.hr.service.ResignApplyService;
import com.hr.service.HrOaWorkflowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/recruit/resign")
public class ResignApplyController {

    @Autowired
    private ResignApplyService resignApplyService;
    
    @Autowired
    private HrOaWorkflowService hrOaWorkflowService;

    @GetMapping("/{candidateId}")
    public Result<?> getByCandidateId(@PathVariable Long candidateId) {
        return Result.success(resignApplyService.getByCandidateId(candidateId));
    }

    @PostMapping
    public Result<?> save(@RequestBody HrResignApply apply) {
        resignApplyService.save(apply);
        return Result.success(apply);
    }

    @PutMapping
    public Result<?> update(@RequestBody HrResignApply apply) {
        resignApplyService.updateById(apply);
        return Result.success("更新成功");
    }
    
    /**
     * 提交离职审批
     */
    @PostMapping("/submit-approval")
    public Result<?> submitApproval(@RequestBody Map<String, Object> params) {
        Long employeeId = Long.valueOf(params.get("employeeId").toString());
        String leaveDate = (String) params.getOrDefault("leaveDate", "");
        String reason = (String) params.getOrDefault("reason", "");
        String employeeNo = (String) params.getOrDefault("employeeNo", "");
        String employeeName = (String) params.getOrDefault("employeeName", "");
        String departmentName = (String) params.getOrDefault("departmentName", "");
        
        Map<String, Object> result = hrOaWorkflowService.startLeaveApproval(employeeId, leaveDate, reason, employeeNo, employeeName, departmentName);
        
        if (Boolean.TRUE.equals(result.get("success"))) {
            return Result.success(result);
        } else {
            return Result.error((String) result.get("message"));
        }
    }
}
