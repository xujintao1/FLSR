package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hr.common.Result;
import com.hr.entity.HrCandidate;
import com.hr.entity.SysWorkflowInstance;
import com.hr.mapper.CandidateMapper;
import com.hr.service.OaSyncService;
import com.hr.service.WorkflowApprovalService;
import com.hr.service.WorkflowService;
import com.hr.service.HrOaWorkflowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.CompletableFuture;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/hr/workflow")
public class HrWorkflowController {

    @Autowired
    private CandidateMapper candidateMapper;
    
    @Autowired
    private WorkflowApprovalService workflowApprovalService;
    
    @Autowired
    private WorkflowService workflowService;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Autowired
    private OaSyncService oaSyncService;
    
    @Autowired
    private HrOaWorkflowService hrOaWorkflowService;

    /**
     * 启动HR流程（保存入职办理等数据并创建流程实例）
     */
    @PostMapping("/start")
    public Result<?> startWorkflow(@RequestBody Map<String, Object> data) {
        String workflowType = (String) data.get("workflowType");
        
        if ("entry".equals(workflowType)) {
            // 入职办理流程 - 保存合同信息到候选人表
            Long candidateId = data.get("candidateId") != null ? 
                Long.parseLong(data.get("candidateId").toString()) : null;
            
            if (candidateId != null) {
                HrCandidate candidate = candidateMapper.selectById(candidateId);
                if (candidate != null) {
                    // 更新合同相关信息
                    if (data.get("contractNo") != null) {
                        candidate.setContractNo((String) data.get("contractNo"));
                    }
                    if (data.get("entryDate") != null) {
                        candidate.setEntryDate(LocalDate.parse((String) data.get("entryDate")));
                    }
                    if (data.get("contractPeriod") != null) {
                        @SuppressWarnings("unchecked")
                        java.util.List<String> period = (java.util.List<String>) data.get("contractPeriod");
                        if (period != null && period.size() >= 2) {
                            candidate.setContractStartDate(LocalDate.parse(period.get(0)));
                            candidate.setContractEndDate(LocalDate.parse(period.get(1)));
                        }
                    }
                    if (data.get("probationPeriod") != null) {
                        @SuppressWarnings("unchecked")
                        java.util.List<String> period = (java.util.List<String>) data.get("probationPeriod");
                        if (period != null && period.size() >= 2) {
                            candidate.setProbationStartDate(LocalDate.parse(period.get(0)));
                            candidate.setProbationEndDate(LocalDate.parse(period.get(1)));
                        }
                    }
                    
                    // 入职流程扩展字段
                    if (data.get("staffType") != null) {
                        candidate.setStaffType((String) data.get("staffType"));
                    }
                    if (data.get("signDate") != null) {
                        candidate.setSignDate(LocalDate.parse((String) data.get("signDate")));
                    }
                    if (data.get("contractType") != null) {
                        candidate.setContractType((String) data.get("contractType"));
                    }
                    if (data.get("contractDuration") != null) {
                        candidate.setContractDuration(Integer.parseInt(data.get("contractDuration").toString()));
                    }
                    if (data.get("probationDuration") != null) {
                        candidate.setProbationDuration(Integer.parseInt(data.get("probationDuration").toString()));
                    }
                    if (data.get("socialInsurance") != null) {
                        candidate.setSocialInsurance((String) data.get("socialInsurance"));
                    }
                    if (data.get("salaryLevel") != null) {
                        candidate.setSalaryLevel((String) data.get("salaryLevel"));
                    }
                    if (data.get("address") != null) {
                        candidate.setAddress((String) data.get("address"));
                    }
                    if (data.get("idCardAddress") != null) {
                        candidate.setIdCardAddress((String) data.get("idCardAddress"));
                    }
                    if (data.get("workTask") != null) {
                        candidate.setWorkTask((String) data.get("workTask"));
                    }
                    if (data.get("positionId") != null) {
                        candidate.setPositionId(Long.parseLong(data.get("positionId").toString()));
                    }
                    // 保存附件信息为JSON
                    if (data.get("attachments") != null) {
                        try {
                            candidate.setEntryAttachments(objectMapper.writeValueAsString(data.get("attachments")));
                        } catch (Exception e) {
                            System.out.println("附件序列化失败: " + e.getMessage());
                        }
                    }
                    
                    candidateMapper.updateById(candidate);
                    
                    // 发起OA入职审批
                    try {
                        String employeeNo = (String) data.getOrDefault("employeeNo", "");
                        String employeeName = (String) data.getOrDefault("employeeName", "");
                        String departmentName = (String) data.getOrDefault("departmentName", "");
                        
                        System.out.println("[HrWorkflowController] 接收到发起人信息: employeeNo=" + employeeNo + ", employeeName=" + employeeName);
                        
                        @SuppressWarnings("unchecked")
                        java.util.List<Map<String, Object>> approvers = (java.util.List<Map<String, Object>>) data.get("approvers");
                        @SuppressWarnings("unchecked")
                        java.util.List<Map<String, Object>> approvalNodes = (java.util.List<Map<String, Object>>) data.get("approvalNodes");
                        
                        System.out.println("[HrWorkflowController] 接收到approvers: " + approvers);
                        System.out.println("[HrWorkflowController] 接收到approvalNodes: " + approvalNodes);
                        
                        // 复制表单数据，转换字段值以匹配OA条件配置
                        Map<String, Object> oaFormData = new HashMap<>(data);
                        // 将 staffType 的值转换为中文标签（OA条件判断使用的是标签文字）
                        if (oaFormData.containsKey("staffType")) {
                            String staffTypeValue = (String) oaFormData.get("staffType");
                            String label = convertStaffTypeToLabel(staffTypeValue);
                            oaFormData.put("staffType", label); // 直接替换值
                            oaFormData.put("人员类型", label);   // 同时添加中文字段名
                            System.out.println("[HrWorkflowController] staffType转换: " + staffTypeValue + " -> " + label);
                        }
                        
                        // 传递完整表单数据给OA（包含approvalNodes）
                        Map<String, Object> oaResult = hrOaWorkflowService.startOnboardApproval(
                            candidateId, employeeNo, employeeName, departmentName, approvers, oaFormData, approvalNodes
                        );
                        
                        if (Boolean.TRUE.equals(oaResult.get("success"))) {
                            // 更新候选人状态为"入职办理中"
                            candidate.setStatus("onboarding");
                            candidate.setOaApprovalStatus("pending");
                            // 保存OA流程实例ID（UUID格式）
                            if (oaResult.get("processInstanceId") != null) {
                                candidate.setOaInstanceId(oaResult.get("processInstanceId").toString());
                            }
                            candidateMapper.updateById(candidate);
                            
                            if (Boolean.TRUE.equals(oaResult.get("skipped"))) {
                                return Result.success("入职办理保存成功（OA审批未启用）");
                            }
                            return Result.success(oaResult.get("message"));
                        } else {
                            return Result.error("入职审批发起失败: " + oaResult.get("message"));
                        }
                    } catch (Exception e) {
                        System.out.println("OA入职审批发起失败: " + e.getMessage());
                        return Result.success("入职办理保存成功（OA审批失败：" + e.getMessage() + "）");
                    }
                }
            }
            return Result.error("候选人不存在");
        }
        
        // 离职流程 - 对接OA系统
        if ("resign".equals(workflowType) || "leave".equals(workflowType)) {
            Long employeeId = data.get("employeeId") != null ? 
                Long.parseLong(data.get("employeeId").toString()) : null;
            if (employeeId != null) {
                try {
                    String employeeNo = (String) data.getOrDefault("employeeNo", "");
                    String employeeName = (String) data.getOrDefault("employeeName", "");
                    String departmentName = (String) data.getOrDefault("departmentName", "");
                    String leaveDate = (String) data.getOrDefault("expectedLeaveDate", "");
                    String reason = (String) data.getOrDefault("resignReason", "");
                    
                    @SuppressWarnings("unchecked")
                    java.util.List<Map<String, Object>> approvers = (java.util.List<Map<String, Object>>) data.get("approvers");
                    @SuppressWarnings("unchecked")
                    java.util.List<Map<String, Object>> approvalNodes = (java.util.List<Map<String, Object>>) data.get("approvalNodes");
                    
                    // 构建完整表单数据
                    Map<String, Object> oaFormData = new HashMap<>(data);
                    
                    Map<String, Object> oaResult = hrOaWorkflowService.startLeaveApprovalWithNodes(
                        employeeId, leaveDate, reason, employeeNo, employeeName, departmentName, 
                        approvers, oaFormData, approvalNodes
                    );
                    
                    if (Boolean.TRUE.equals(oaResult.get("success"))) {
                        return Result.success(oaResult.get("message"));
                    } else {
                        return Result.error("离职审批发起失败: " + oaResult.get("message"));
                    }
                } catch (Exception e) {
                    System.out.println("OA离职审批发起失败: " + e.getMessage());
                    return Result.error("离职审批发起失败: " + e.getMessage());
                }
            }
            return Result.error("员工ID不能为空");
        }
        
        // 转正流程 - 对接OA系统
        if ("regular".equals(workflowType)) {
            Long employeeId = data.get("employeeId") != null ? 
                Long.parseLong(data.get("employeeId").toString()) : null;
            if (employeeId != null) {
                try {
                    String employeeNo = (String) data.getOrDefault("employeeNo", "");
                    String employeeName = (String) data.getOrDefault("employeeName", "");
                    String departmentName = (String) data.getOrDefault("departmentName", "");
                    String reason = (String) data.getOrDefault("selfEvaluation", "");
                    
                    @SuppressWarnings("unchecked")
                    java.util.List<Map<String, Object>> approvers = (java.util.List<Map<String, Object>>) data.get("approvers");
                    @SuppressWarnings("unchecked")
                    java.util.List<Map<String, Object>> approvalNodes = (java.util.List<Map<String, Object>>) data.get("approvalNodes");
                    
                    // 构建完整表单数据
                    Map<String, Object> oaFormData = new HashMap<>(data);
                    
                    Map<String, Object> oaResult = hrOaWorkflowService.startRegularApprovalWithNodes(
                        employeeId, reason, employeeNo, employeeName, departmentName,
                        approvers, oaFormData, approvalNodes
                    );
                    
                    if (Boolean.TRUE.equals(oaResult.get("success"))) {
                        return Result.success(oaResult.get("message"));
                    } else {
                        return Result.error("转正审批发起失败: " + oaResult.get("message"));
                    }
                } catch (Exception e) {
                    System.out.println("OA转正审批发起失败: " + e.getMessage());
                    return Result.error("转正审批发起失败: " + e.getMessage());
                }
            }
            return Result.error("员工ID不能为空");
        }
        
        // 续签流程 - 对接OA系统
        if ("renewal".equals(workflowType)) {
            Long employeeId = data.get("employeeId") != null ? 
                Long.parseLong(data.get("employeeId").toString()) : null;
            if (employeeId != null) {
                try {
                    String employeeNo = (String) data.getOrDefault("employeeNo", "");
                    String employeeName = (String) data.getOrDefault("employeeName", "");
                    String departmentName = (String) data.getOrDefault("departmentName", "");
                    String newContractEndDate = (String) data.getOrDefault("newContractEndDate", "");
                    String reason = (String) data.getOrDefault("reason", "");
                    
                    @SuppressWarnings("unchecked")
                    java.util.List<Map<String, Object>> approvers = (java.util.List<Map<String, Object>>) data.get("approvers");
                    @SuppressWarnings("unchecked")
                    java.util.List<Map<String, Object>> approvalNodes = (java.util.List<Map<String, Object>>) data.get("approvalNodes");
                    
                    // 构建完整表单数据
                    Map<String, Object> oaFormData = new HashMap<>(data);
                    
                    Map<String, Object> oaResult = hrOaWorkflowService.startRenewalApprovalWithNodes(
                        employeeId, newContractEndDate, reason, employeeNo, employeeName, departmentName,
                        approvers, oaFormData, approvalNodes
                    );
                    
                    if (Boolean.TRUE.equals(oaResult.get("success"))) {
                        return Result.success(oaResult.get("message"));
                    } else {
                        return Result.error("续签审批发起失败: " + oaResult.get("message"));
                    }
                } catch (Exception e) {
                    System.out.println("OA续签审批发起失败: " + e.getMessage());
                    return Result.error("续签审批发起失败: " + e.getMessage());
                }
            }
            return Result.error("员工ID不能为空");
        }
        
        return Result.success("流程已启动");
    }
    
    /**
     * 获取流程实例列表（按类型分页）
     */
    @GetMapping("/list")
    public Result<?> listWorkflows(
            @RequestParam String type,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Page<SysWorkflowInstance> pageParam = new Page<>(page, size);
        Page<SysWorkflowInstance> result = workflowService.pageInstances(pageParam, type, status, name);
        Map<String, Object> data = new HashMap<>();
        data.put("records", result.getRecords());
        data.put("total", result.getTotal());
        return Result.success(data);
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
}
