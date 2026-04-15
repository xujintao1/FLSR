package com.hr.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hr.entity.HrCandidate;
import com.hr.entity.HrEmployee;
import com.hr.mapper.CandidateMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * HR OA审批流程对接服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HrOaWorkflowService {

    private final ObjectMapper objectMapper;
    private final ConfigService configService;
    private final CandidateMapper candidateMapper;
    private final EmployeeService employeeService;

    @Value("${server.port:8080}")
    private int serverPort;

    /**
     * 获取OA API地址
     */
    private String getOaApiBaseUrl() {
        return configService.getConfig("oa_api_url", "http://localhost:7101/api");
    }

    /**
     * 是否启用审批流程
     */
    private boolean isWorkflowEnabled() {
        String enabled = configService.getConfig("workflow_enabled", "true");
        return "true".equalsIgnoreCase(enabled);
    }

    /**
     * 获取面试记录审批流程标识
     */
    private String getInterviewWorkflowType() {
        return configService.getConfig("interview_workflow_type", "HR_INTERVIEW");
    }

    /**
     * 获取入职审批流程标识
     */
    private String getOnboardWorkflowType() {
        return configService.getConfig("onboard_workflow_type", "HR_ONBOARD");
    }

    /**
     * 获取转正审批流程标识
     */
    private String getRegularWorkflowType() {
        return configService.getConfig("regular_workflow_type", "HR_REGULAR");
    }

    /**
     * 获取调转审批流程标识
     */
    private String getTransferWorkflowType() {
        return configService.getConfig("transfer_workflow_type", "HR_TRANSFER");
    }

    /**
     * 获取离职审批流程标识
     */
    private String getLeaveWorkflowType() {
        return configService.getConfig("leave_workflow_type", "HR_LEAVE");
    }

    /**
     * 获取续签审批流程标识
     */
    private String getRenewalWorkflowType() {
        return configService.getConfig("renewal_workflow_type", "HR_RENEWAL");
    }

    /**
     * 发起面试记录审批
     */
    public Map<String, Object> startInterviewApproval(Long candidateId, String employeeNo, String employeeName, String departmentName) {
        if (!isWorkflowEnabled()) {
            return skipApprovalResult("面试记录审批已跳过（OA审批未启用）");
        }
        
        HrCandidate candidate = candidateMapper.selectById(candidateId);
        if (candidate == null) {
            throw new RuntimeException("候选人不存在: " + candidateId);
        }

        Map<String, Object> formData = buildCandidateFormData(candidate);
        formData.put("actionType", "interview");

        String title = String.format("【面试记录】%s - %s", candidate.getName(), candidate.getApplyPosition());

        return startApproval(candidateId, getInterviewWorkflowType(), title, formData, employeeNo, employeeName, departmentName);
    }

    /**
     * 发起入职审批
     */
    public Map<String, Object> startOnboardApproval(Long candidateId, String employeeNo, String employeeName, String departmentName) {
        return startOnboardApproval(candidateId, employeeNo, employeeName, departmentName, null, null);
    }
    
    /**
     * 发起入职审批（带自选审批人）
     */
    public Map<String, Object> startOnboardApproval(Long candidateId, String employeeNo, String employeeName, String departmentName, java.util.List<Map<String, Object>> approvers) {
        return startOnboardApproval(candidateId, employeeNo, employeeName, departmentName, approvers, null);
    }
    
    /**
     * 发起入职审批（带自选审批人和完整表单数据）
     */
    public Map<String, Object> startOnboardApproval(Long candidateId, String employeeNo, String employeeName, String departmentName, java.util.List<Map<String, Object>> approvers, Map<String, Object> fullFormData) {
        return startOnboardApproval(candidateId, employeeNo, employeeName, departmentName, approvers, fullFormData, null);
    }
    
    /**
     * 发起入职审批（带自选审批人、完整表单数据和审批节点信息）
     */
    public Map<String, Object> startOnboardApproval(Long candidateId, String employeeNo, String employeeName, String departmentName, java.util.List<Map<String, Object>> approvers, Map<String, Object> fullFormData, java.util.List<Map<String, Object>> approvalNodes) {
        if (!isWorkflowEnabled()) {
            return skipApprovalResult("入职审批已跳过（OA审批未启用）");
        }
        
        HrCandidate candidate = candidateMapper.selectById(candidateId);
        if (candidate == null) {
            throw new RuntimeException("候选人不存在: " + candidateId);
        }

        Map<String, Object> formData = buildCandidateFormData(candidate);
        formData.put("actionType", "onboard");
        
        // 合并完整表单数据
        if (fullFormData != null) {
            formData.putAll(fullFormData);
        }

        String title = String.format("【入职审批】%s - %s", candidate.getName(), candidate.getApplyPosition());

        return startApproval(candidateId, getOnboardWorkflowType(), title, formData, employeeNo, employeeName, departmentName, approvers, approvalNodes);
    }

    /**
     * 发起转正审批
     */
    public Map<String, Object> startRegularApproval(Long employeeId, String reason, String employeeNo, String employeeName, String departmentName) {
        return startRegularApprovalWithNodes(employeeId, reason, employeeNo, employeeName, departmentName, null, null, null);
    }
    
    /**
     * 发起转正审批（带自选审批人、完整表单数据和审批节点信息）
     */
    public Map<String, Object> startRegularApprovalWithNodes(Long employeeId, String reason,
                                                              String employeeNo, String employeeName, String departmentName,
                                                              java.util.List<Map<String, Object>> approvers,
                                                              Map<String, Object> fullFormData,
                                                              java.util.List<Map<String, Object>> approvalNodes) {
        if (!isWorkflowEnabled()) {
            return skipApprovalResult("转正审批已跳过（OA审批未启用）");
        }
        
        HrEmployee employee = employeeService.getById(employeeId);
        if (employee == null) {
            throw new RuntimeException("员工不存在: " + employeeId);
        }

        Map<String, Object> formData = buildEmployeeFormData(employee);
        formData.put("actionType", "regular");
        formData.put("reason", reason);
        
        // 合并完整表单数据
        if (fullFormData != null) {
            formData.putAll(fullFormData);
        }

        String title = String.format("【转正审批】%s - %s", employee.getName(), employee.getPosition());

        return startApproval(employeeId, getRegularWorkflowType(), title, formData, employeeNo, employeeName, departmentName, approvers, approvalNodes);
    }

    /**
     * 发起调转审批
     */
    public Map<String, Object> startTransferApproval(Long employeeId, String newDept, String newPosition, String reason,
                                                      String employeeNo, String employeeName, String departmentName) {
        if (!isWorkflowEnabled()) {
            return skipApprovalResult("调转审批已跳过（OA审批未启用）");
        }
        
        HrEmployee employee = employeeService.getById(employeeId);
        if (employee == null) {
            throw new RuntimeException("员工不存在: " + employeeId);
        }

        Map<String, Object> formData = buildEmployeeFormData(employee);
        formData.put("actionType", "transfer");
        formData.put("newDept", newDept);
        formData.put("newPosition", newPosition);
        formData.put("reason", reason);

        String title = String.format("【调转审批】%s - %s → %s", employee.getName(), employee.getPosition(), newPosition);

        return startApproval(employeeId, getTransferWorkflowType(), title, formData, employeeNo, employeeName, departmentName);
    }

    /**
     * 发起离职审批
     */
    public Map<String, Object> startLeaveApproval(Long employeeId, String leaveDate, String reason,
                                                   String employeeNo, String employeeName, String departmentName) {
        return startLeaveApprovalWithNodes(employeeId, leaveDate, reason, employeeNo, employeeName, departmentName, null, null, null);
    }
    
    /**
     * 发起离职审批（带自选审批人、完整表单数据和审批节点信息）
     */
    public Map<String, Object> startLeaveApprovalWithNodes(Long employeeId, String leaveDate, String reason,
                                                            String employeeNo, String employeeName, String departmentName,
                                                            java.util.List<Map<String, Object>> approvers,
                                                            Map<String, Object> fullFormData,
                                                            java.util.List<Map<String, Object>> approvalNodes) {
        if (!isWorkflowEnabled()) {
            return skipApprovalResult("离职审批已跳过（OA审批未启用）");
        }
        
        HrEmployee employee = employeeService.getById(employeeId);
        if (employee == null) {
            throw new RuntimeException("员工不存在: " + employeeId);
        }

        Map<String, Object> formData = buildEmployeeFormData(employee);
        formData.put("actionType", "leave");
        formData.put("leaveDate", leaveDate);
        formData.put("reason", reason);
        
        // 合并完整表单数据
        if (fullFormData != null) {
            formData.putAll(fullFormData);
        }

        String title = String.format("【离职审批】%s - %s", employee.getName(), employee.getPosition());

        return startApproval(employeeId, getLeaveWorkflowType(), title, formData, employeeNo, employeeName, departmentName, approvers, approvalNodes);
    }

    /**
     * 发起续签审批
     */
    public Map<String, Object> startRenewalApproval(Long employeeId, String newContractEndDate, String reason,
                                                     String employeeNo, String employeeName, String departmentName) {
        return startRenewalApprovalWithNodes(employeeId, newContractEndDate, reason, employeeNo, employeeName, departmentName, null, null, null);
    }
    
    /**
     * 发起续签审批（带自选审批人、完整表单数据和审批节点信息）
     */
    public Map<String, Object> startRenewalApprovalWithNodes(Long employeeId, String newContractEndDate, String reason,
                                                              String employeeNo, String employeeName, String departmentName,
                                                              java.util.List<Map<String, Object>> approvers,
                                                              Map<String, Object> fullFormData,
                                                              java.util.List<Map<String, Object>> approvalNodes) {
        if (!isWorkflowEnabled()) {
            return skipApprovalResult("续签审批已跳过（OA审批未启用）");
        }
        
        HrEmployee employee = employeeService.getById(employeeId);
        if (employee == null) {
            throw new RuntimeException("员工不存在: " + employeeId);
        }

        Map<String, Object> formData = buildEmployeeFormData(employee);
        formData.put("actionType", "renewal");
        formData.put("newContractEndDate", newContractEndDate);
        formData.put("reason", reason);
        
        // 合并完整表单数据
        if (fullFormData != null) {
            formData.putAll(fullFormData);
        }

        String title = String.format("【续签审批】%s - %s", employee.getName(), employee.getPosition());

        return startApproval(employeeId, getRenewalWorkflowType(), title, formData, employeeNo, employeeName, departmentName, approvers, approvalNodes);
    }

    /**
     * 构建候选人表单数据
     */
    private Map<String, Object> buildCandidateFormData(HrCandidate candidate) {
        Map<String, Object> formData = new HashMap<>();
        formData.put("candidateId", candidate.getId());
        formData.put("name", candidate.getName());
        formData.put("phone", candidate.getPhone());
        formData.put("applyPosition", candidate.getApplyPosition());
        formData.put("education", candidate.getEducation());
        formData.put("school", candidate.getSchool());
        formData.put("workYears", candidate.getWorkYears());
        formData.put("expectedSalary", candidate.getExpectedSalary());
        formData.put("projectId", candidate.getProjectId());
        formData.put("status", candidate.getStatus());
        
        // 添加附件信息
        if (candidate.getEntryAttachments() != null && !candidate.getEntryAttachments().isEmpty()) {
            try {
                // 将JSON字符串解析为对象列表
                Object attachments = objectMapper.readValue(candidate.getEntryAttachments(), Object.class);
                formData.put("attachments", attachments);
                log.info("添加附件到formData: candidateId={}, attachments={}", candidate.getId(), candidate.getEntryAttachments());
            } catch (Exception e) {
                log.warn("解析附件JSON失败: {}", e.getMessage());
            }
        }
        
        return formData;
    }

    /**
     * 构建员工表单数据
     */
    private Map<String, Object> buildEmployeeFormData(HrEmployee employee) {
        Map<String, Object> formData = new HashMap<>();
        formData.put("employeeId", employee.getId());
        formData.put("empNo", employee.getEmpNo());
        formData.put("name", employee.getName());
        formData.put("phone", employee.getPhone());
        formData.put("position", employee.getPosition());
        formData.put("deptId", employee.getDeptId());
        formData.put("deptName", employee.getDeptName());
        formData.put("entryDate", employee.getEntryDate() != null ? employee.getEntryDate().toString() : null);
        formData.put("regularDate", employee.getRegularDate() != null ? employee.getRegularDate().toString() : null);
        formData.put("contractStart", employee.getContractStart() != null ? employee.getContractStart().toString() : null);
        formData.put("contractEnd", employee.getContractEnd() != null ? employee.getContractEnd().toString() : null);
        formData.put("status", employee.getStatus());
        return formData;
    }

    /**
     * 发起审批流程（无自选审批人）
     */
    private Map<String, Object> startApproval(Long businessId, String workflowType, String title,
                                               Map<String, Object> formData,
                                               String employeeNo, String employeeName, String departmentName) {
        return startApproval(businessId, workflowType, title, formData, employeeNo, employeeName, departmentName, null, null);
    }
    
    /**
     * 发起审批流程（带自选审批人）
     */
    private Map<String, Object> startApproval(Long businessId, String workflowType, String title,
                                               Map<String, Object> formData,
                                               String employeeNo, String employeeName, String departmentName,
                                               java.util.List<Map<String, Object>> approvers) {
        return startApproval(businessId, workflowType, title, formData, employeeNo, employeeName, departmentName, approvers, null);
    }
    
    /**
     * 发起审批流程（带自选审批人和审批节点信息）
     */
    private Map<String, Object> startApproval(Long businessId, String workflowType, String title,
                                               Map<String, Object> formData,
                                               String employeeNo, String employeeName, String departmentName,
                                               java.util.List<Map<String, Object>> approvers,
                                               java.util.List<Map<String, Object>> approvalNodes) {
        try {
            RestTemplate restTemplate = new RestTemplate();

            // 构建回调URL
            String callbackUrl = String.format("http://localhost:%d/api/oa/callback/status", serverPort);

            // 构建请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("externalInstanceId", businessId);
            requestBody.put("workflowType", workflowType);
            requestBody.put("title", title);
            requestBody.put("employeeNo", employeeNo);
            requestBody.put("employeeName", employeeName);
            requestBody.put("departmentName", departmentName);
            requestBody.put("formData", formData);
            requestBody.put("callbackUrl", callbackUrl);
            requestBody.put("sourceSystem", "FILE_SHARE");
            
            // 添加自选审批人
            if (approvers != null && !approvers.isEmpty()) {
                requestBody.put("approvers", approvers);
                log.info("自选审批人: {}", approvers);
            } else {
                log.warn("未收到自选审批人数据, approvers={}", approvers);
            }
            
            // 添加审批节点信息（包含加签/换人/跳过）
            if (approvalNodes != null && !approvalNodes.isEmpty()) {
                requestBody.put("approvalNodes", approvalNodes);
                log.info("审批节点信息: {}", approvalNodes);
            }

            log.info("发起OA审批流程: workflowType={}, businessId={}, requestBody={}", workflowType, businessId, requestBody);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(requestBody), headers);

            String url = getOaApiBaseUrl() + "/open-api/process/start";
            String response = restTemplate.postForObject(url, entity, String.class);

            JsonNode root = objectMapper.readTree(response);

            if (root.has("code") && root.get("code").asInt() == 200) {
                JsonNode data = root.get("data");
                log.info("OA API返回数据: {}", data);  // 打印完整响应以查看字段名
                Map<String, Object> result = new HashMap<>();
                result.put("success", true);
                // OA系统返回的字段名是 oaProcessInstanceId
                String instanceId = null;
                if (data.has("oaProcessInstanceId")) {
                    instanceId = data.get("oaProcessInstanceId").asText();
                } else if (data.has("processInstanceId")) {
                    instanceId = data.get("processInstanceId").asText();
                } else if (data.has("instanceId")) {
                    instanceId = data.get("instanceId").asText();
                }
                result.put("processInstanceId", instanceId);
                result.put("processCode", data.has("processCode") ? data.get("processCode").asText() : null);
                result.put("message", "审批流程已发起");

                log.info("OA审批流程发起成功: businessId={}, processInstanceId={}", businessId, instanceId);
                return result;
            } else {
                String errorMsg = root.has("message") ? root.get("message").asText() : "未知错误";
                log.error("OA审批流程发起失败: {}", errorMsg);
                Map<String, Object> result = new HashMap<>();
                result.put("success", false);
                result.put("message", errorMsg);
                return result;
            }

        } catch (Exception e) {
            log.error("发起OA审批流程异常", e);
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "发起审批失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 跳过审批返回结果
     */
    private Map<String, Object> skipApprovalResult(String message) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("skipped", true);
        result.put("message", message);
        return result;
    }
}
