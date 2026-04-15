package com.hr.controller;

import com.hr.common.Result;
import com.hr.entity.HrRegularApply;
import com.hr.service.RegularApplyService;
import com.hr.service.HrOaWorkflowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/recruit/regular")
public class RegularApplyController {

    @Autowired
    private RegularApplyService regularApplyService;
    
    @Autowired
    private HrOaWorkflowService hrOaWorkflowService;

    @GetMapping("/{candidateId}")
    public Result<?> getByCandidateId(@PathVariable Long candidateId) {
        return Result.success(regularApplyService.getByCandidateId(candidateId));
    }

    @PostMapping
    public Result<?> save(@RequestBody HrRegularApply apply) {
        regularApplyService.save(apply);
        return Result.success(apply);
    }

    @PutMapping
    public Result<?> update(@RequestBody HrRegularApply apply) {
        regularApplyService.updateById(apply);
        return Result.success("更新成功");
    }
    
    /**
     * 提交转正审批
     */
    @PostMapping("/submit-approval")
    public Result<?> submitApproval(@RequestBody Map<String, Object> params) {
        Long employeeId = Long.valueOf(params.get("employeeId").toString());
        String reason = (String) params.getOrDefault("reason", "");
        String employeeNo = (String) params.getOrDefault("employeeNo", "");
        String employeeName = (String) params.getOrDefault("employeeName", "");
        String departmentName = (String) params.getOrDefault("departmentName", "");
        
        Map<String, Object> result = hrOaWorkflowService.startRegularApproval(employeeId, reason, employeeNo, employeeName, departmentName);
        
        if (Boolean.TRUE.equals(result.get("success"))) {
            return Result.success(result);
        } else {
            return Result.error((String) result.get("message"));
        }
    }
}
