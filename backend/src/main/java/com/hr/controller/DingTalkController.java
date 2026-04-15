package com.hr.controller;

import com.hr.common.Result;
import com.hr.entity.HrDingtalkInstance;
import com.hr.entity.HrDingtalkWorkflowMapping;
import com.hr.service.DingTalkService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 钉钉宜搭审批流对接接口
 */
@RestController
@RequestMapping("/api/dingtalk")
public class DingTalkController {

    @Autowired
    private DingTalkService dingTalkService;

    /**
     * 获取宜搭表单/流程模板列表
     */
    @GetMapping("/yida/templates")
    public Result<List<Map<String, Object>>> getYidaTemplates(@RequestParam String appType) {
        return Result.success(dingTalkService.getYidaProcessTemplates(appType));
    }

    /**
     * 获取宜搭流程实例的审批流程
     */
    @GetMapping("/yida/process/{processInstanceId}")
    public Result<Map<String, Object>> getYidaProcessFlow(@PathVariable String processInstanceId) {
        return Result.success(dingTalkService.getYidaProcessFlow(processInstanceId));
    }

    /**
     * 获取钉钉审批流程定义（审批模板配置）
     */
    @GetMapping("/process/scheme")
    public Result<Map<String, Object>> getProcessScheme(@RequestParam String processCode) {
        return Result.success(dingTalkService.getProcessScheme(processCode));
    }

    /**
     * 获取钉钉审批实例详情（包含完整审批流程）
     */
    @GetMapping("/process/instance/{processInstanceId}")
    public Result<Map<String, Object>> getProcessInstance(@PathVariable String processInstanceId) {
        return Result.success(dingTalkService.getProcessInstance(processInstanceId));
    }

    /**
     * 获取用户待审批任务列表
     */
    @GetMapping("/tasks/pending")
    public Result<List<Map<String, Object>>> getPendingTasks(@RequestParam String userId) {
        return Result.success(dingTalkService.getPendingTasks(userId));
    }
    
    /**
     * 搜索钉钉用户
     */
    @GetMapping("/users/search")
    public Result<List<Map<String, Object>>> searchUsers(@RequestParam String keyword) {
        return Result.success(dingTalkService.searchUsers(keyword));
    }

    /**
     * 测试钉钉连接
     */
    @GetMapping("/test")
    public Result<String> testConnection() {
        try {
            String token = dingTalkService.getAccessToken();
            return Result.success("连接成功，AccessToken: " + token.substring(0, 10) + "...");
        } catch (Exception e) {
            return Result.error("连接失败: " + e.getMessage());
        }
    }
    
    // ==================== 流程映射配置管理 ====================
    
    /**
     * 获取流程映射配置列表
     */
    @GetMapping("/mappings")
    public Result<List<HrDingtalkWorkflowMapping>> listMappings(
            @RequestParam(required = false) String businessType) {
        return Result.success(dingTalkService.listMappings(businessType));
    }
    
    /**
     * 保存流程映射配置
     */
    @PostMapping("/mapping")
    public Result<?> saveMapping(@RequestBody HrDingtalkWorkflowMapping mapping) {
        dingTalkService.saveMapping(mapping);
        return Result.success("保存成功");
    }
    
    /**
     * 删除流程映射配置
     */
    @DeleteMapping("/mapping/{id}")
    public Result<?> deleteMapping(@PathVariable Long id) {
        dingTalkService.deleteMapping(id);
        return Result.success("删除成功");
    }
    
    // ==================== 审批流程预览和发起 ====================
    
    /**
     * 根据业务数据预览匹配的审批流程
     */
    @PostMapping("/workflow/preview")
    public Result<Map<String, Object>> previewWorkflow(
            @RequestParam String businessType,
            @RequestBody Map<String, Object> businessData) {
        return Result.success(dingTalkService.getWorkflowNodesPreview(businessType, businessData));
    }
    
    /**
     * 发起钉钉审批流程
     */
    @PostMapping("/workflow/start")
    public Result<HrDingtalkInstance> startWorkflow(
            @RequestParam String businessType,
            @RequestParam Long businessId,
            @RequestParam String applicantUserId,
            @RequestParam String applicantName,
            @RequestParam String title,
            @RequestBody Map<String, Object> formData) {
        HrDingtalkInstance instance = dingTalkService.startApprovalProcess(
                businessType, businessId, applicantUserId, applicantName, title, formData);
        return Result.success(instance);
    }
    
    // ==================== 审批实例管理 ====================
    
    /**
     * 根据业务ID获取审批实例
     */
    @GetMapping("/instance/business")
    public Result<HrDingtalkInstance> getInstanceByBusiness(
            @RequestParam String businessType,
            @RequestParam Long businessId) {
        return Result.success(dingTalkService.getInstanceByBusiness(businessType, businessId));
    }
    
    /**
     * 获取审批实例详情（含审批记录）
     */
    @GetMapping("/instance/{instanceId}/detail")
    public Result<Map<String, Object>> getInstanceDetail(@PathVariable Long instanceId) {
        return Result.success(dingTalkService.getInstanceDetail(instanceId));
    }
    
    /**
     * 手动同步审批状态
     */
    @PostMapping("/instance/{instanceId}/sync")
    public Result<?> syncApprovalStatus(@PathVariable Long instanceId) {
        dingTalkService.syncApprovalStatus(instanceId);
        return Result.success("同步成功");
    }
    
    // ==================== 钉钉回调接口 ====================
    
    /**
     * 钉钉审批回调接口
     */
    @PostMapping("/callback")
    public Result<?> handleCallback(@RequestBody Map<String, Object> callbackData) {
        dingTalkService.handleApprovalCallback(callbackData);
        return Result.success();
    }
}
