package com.hr.controller;

import com.hr.common.Result;
import com.hr.service.HrOaWorkflowService;
import com.hr.service.OaApiClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * OA审批流程统一接口
 */
@RestController
@RequestMapping("/api/oa/workflow")
public class OaWorkflowController {

    @Autowired
    private HrOaWorkflowService hrOaWorkflowService;
    
    @Autowired
    private OaApiClient oaApiClient;

    /**
     * 提交面试记录审批
     */
    @PostMapping("/interview/submit")
    public Result<?> submitInterviewApproval(@RequestBody Map<String, Object> params) {
        Long candidateId = Long.valueOf(params.get("candidateId").toString());
        String employeeNo = (String) params.getOrDefault("employeeNo", "");
        String employeeName = (String) params.getOrDefault("employeeName", "");
        String departmentName = (String) params.getOrDefault("departmentName", "");
        
        Map<String, Object> result = hrOaWorkflowService.startInterviewApproval(candidateId, employeeNo, employeeName, departmentName);
        return buildResult(result);
    }

    /**
     * 提交入职审批
     */
    @SuppressWarnings("unchecked")
    @PostMapping("/onboard/submit")
    public Result<?> submitOnboardApproval(@RequestBody Map<String, Object> params) {
        System.out.println("[submitOnboardApproval] 收到请求参数: " + params.keySet());
        System.out.println("[submitOnboardApproval] staffType字段值: " + params.get("staffType"));
        
        Long candidateId = Long.valueOf(params.get("candidateId").toString());
        String employeeNo = (String) params.getOrDefault("employeeNo", "");
        String employeeName = (String) params.getOrDefault("employeeName", "");
        String departmentName = (String) params.getOrDefault("departmentName", "");
        java.util.List<Map<String, Object>> approvers = (java.util.List<Map<String, Object>>) params.get("approvers");
        
        // 构建完整表单数据，并转换字段名以匹配OA条件配置
        Map<String, Object> fullFormData = new java.util.HashMap<>(params);
        // 移除非表单字段
        fullFormData.remove("candidateId");
        fullFormData.remove("employeeNo");
        fullFormData.remove("employeeName");
        fullFormData.remove("departmentName");
        fullFormData.remove("approvers");
        
        // 将 staffType 转换为OA配置的字段名"人员类型"
        if (fullFormData.containsKey("staffType")) {
            String staffTypeValue = (String) fullFormData.get("staffType");
            String label = convertStaffTypeToLabel(staffTypeValue);
            fullFormData.put("人员类型", label);
            System.out.println("[submitOnboardApproval] staffType转换: " + staffTypeValue + " -> " + label);
        } else {
            System.out.println("[submitOnboardApproval] 未找到staffType字段!");
        }
        
        System.out.println("[submitOnboardApproval] fullFormData: " + fullFormData);
        
        Map<String, Object> result = hrOaWorkflowService.startOnboardApproval(candidateId, employeeNo, employeeName, departmentName, approvers, fullFormData);
        return buildResult(result);
    }
    
    /**
     * 将人员类型值转换为显示文字
     */
    private String convertStaffTypeToLabel(String value) {
        if (value == null) return null;
        switch (value) {
            case "staff":
                return "集团公司及子公司经理级（含）以下其他人员";
            case "manager":
                return "集团公司及子公司（副）总监及以上，总经理、副总经理";
            default:
                return value;
        }
    }

    /**
     * 提交转正审批
     */
    @PostMapping("/regular/submit")
    public Result<?> submitRegularApproval(@RequestBody Map<String, Object> params) {
        Long employeeId = Long.valueOf(params.get("employeeId").toString());
        String reason = (String) params.getOrDefault("reason", "");
        String employeeNo = (String) params.getOrDefault("employeeNo", "");
        String employeeName = (String) params.getOrDefault("employeeName", "");
        String departmentName = (String) params.getOrDefault("departmentName", "");
        
        Map<String, Object> result = hrOaWorkflowService.startRegularApproval(employeeId, reason, employeeNo, employeeName, departmentName);
        return buildResult(result);
    }

    /**
     * 提交调转审批
     */
    @PostMapping("/transfer/submit")
    public Result<?> submitTransferApproval(@RequestBody Map<String, Object> params) {
        Long employeeId = Long.valueOf(params.get("employeeId").toString());
        String newDept = (String) params.getOrDefault("newDept", "");
        String newPosition = (String) params.getOrDefault("newPosition", "");
        String reason = (String) params.getOrDefault("reason", "");
        String employeeNo = (String) params.getOrDefault("employeeNo", "");
        String employeeName = (String) params.getOrDefault("employeeName", "");
        String departmentName = (String) params.getOrDefault("departmentName", "");
        
        Map<String, Object> result = hrOaWorkflowService.startTransferApproval(employeeId, newDept, newPosition, reason, employeeNo, employeeName, departmentName);
        return buildResult(result);
    }

    /**
     * 提交离职审批
     */
    @PostMapping("/leave/submit")
    public Result<?> submitLeaveApproval(@RequestBody Map<String, Object> params) {
        Long employeeId = Long.valueOf(params.get("employeeId").toString());
        String leaveDate = (String) params.getOrDefault("leaveDate", "");
        String reason = (String) params.getOrDefault("reason", "");
        String employeeNo = (String) params.getOrDefault("employeeNo", "");
        String employeeName = (String) params.getOrDefault("employeeName", "");
        String departmentName = (String) params.getOrDefault("departmentName", "");
        
        Map<String, Object> result = hrOaWorkflowService.startLeaveApproval(employeeId, leaveDate, reason, employeeNo, employeeName, departmentName);
        return buildResult(result);
    }

    /**
     * 提交续签审批
     */
    @PostMapping("/renewal/submit")
    public Result<?> submitRenewalApproval(@RequestBody Map<String, Object> params) {
        Long employeeId = Long.valueOf(params.get("employeeId").toString());
        String newContractEndDate = (String) params.getOrDefault("newContractEndDate", "");
        String reason = (String) params.getOrDefault("reason", "");
        String employeeNo = (String) params.getOrDefault("employeeNo", "");
        String employeeName = (String) params.getOrDefault("employeeName", "");
        String departmentName = (String) params.getOrDefault("departmentName", "");
        
        Map<String, Object> result = hrOaWorkflowService.startRenewalApproval(employeeId, newContractEndDate, reason, employeeNo, employeeName, departmentName);
        return buildResult(result);
    }

    /**
     * 预览审批流程
     * 根据流程类型获取OA系统的审批流程设计
     */
    @GetMapping("/preview/{workflowType}")
    public Result<?> previewApprovalFlow(@PathVariable String workflowType) {
        Map<String, Object> preview = oaApiClient.previewApprovalFlow(workflowType);
        if (preview != null) {
            return Result.success(preview);
        }
        return Result.error("获取审批流程失败");
    }
    
    /**
     * 匹配审批流程
     * 根据表单数据匹配对应的审批分支
     */
    @PostMapping("/match/{workflowType}")
    public Result<?> matchApprovalFlow(
            @PathVariable String workflowType,
            @RequestBody Map<String, Object> formData) {
        Map<String, Object> matchedFlow = oaApiClient.matchApprovalFlow(workflowType, formData);
        if (matchedFlow != null) {
            return Result.success(matchedFlow);
        }
        return Result.error("匹配审批流程失败");
    }

    /**
     * 统一返回结果处理
     */
    private Result<?> buildResult(Map<String, Object> result) {
        if (Boolean.TRUE.equals(result.get("success"))) {
            return Result.success(result);
        } else {
            return Result.error((String) result.get("message"));
        }
    }
}
