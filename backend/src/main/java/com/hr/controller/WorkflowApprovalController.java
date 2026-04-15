package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.*;
import com.hr.service.OaSyncService;
import com.hr.service.WorkflowApprovalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.CompletableFuture;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/workflow/approval")
public class WorkflowApprovalController {

    @Autowired
    private WorkflowApprovalService approvalService;
    
    @Autowired
    private OaSyncService oaSyncService;

    /**
     * 启动流程
     */
    @PostMapping("/start")
    public Result<?> startWorkflow(@RequestBody Map<String, Object> params) {
        Long workflowDefId = params.get("workflowDefId") != null ? 
                Long.parseLong(params.get("workflowDefId").toString()) : null;
        String workflowCode = (String) params.get("workflowCode");
        String workflowType = (String) params.get("workflowType");
        String title = (String) params.get("title");
        Long applicantId = Long.parseLong(params.get("applicantId").toString());
        Long businessId = params.get("businessId") != null ? 
                Long.parseLong(params.get("businessId").toString()) : null;
        String businessType = (String) params.get("businessType");
        String formData = (String) params.get("formData");
        
        SysWorkflowInstance instance;
        if (workflowDefId != null) {
            instance = approvalService.startWorkflow(workflowDefId, title, applicantId, 
                    businessId, businessType, formData);
        } else if (workflowCode != null && !workflowCode.isEmpty()) {
            instance = approvalService.startWorkflowByCode(workflowCode, title, applicantId, 
                    businessId, businessType, formData);
        } else if (workflowType != null && !workflowType.isEmpty()) {
            instance = approvalService.startWorkflowByType(workflowType, title, applicantId, 
                    businessId, businessType, formData);
        } else {
            return Result.error("必须指定流程定义ID、流程编码或流程类型");
        }
        
        // 流程提交成功后，异步同步到OA系统
        if (instance != null) {
            final Long instanceId = instance.getId();
            CompletableFuture.runAsync(() -> {
                try {
                    oaSyncService.syncProcessToOa(instanceId);
                } catch (Exception e) {
                    System.out.println("OA同步失败: " + e.getMessage());
                }
            });
        }
        
        return Result.success(instance);
    }

    /**
     * 审批通过
     */
    @PostMapping("/approve")
    public Result<?> approve(@RequestBody Map<String, Object> params) {
        Long instanceId = Long.parseLong(params.get("instanceId").toString());
        Long approverId = Long.parseLong(params.get("approverId").toString());
        String comment = (String) params.getOrDefault("comment", "同意");
        approvalService.approve(instanceId, approverId, comment);
        return Result.success("审批通过");
    }

    /**
     * 审批拒绝
     */
    @PostMapping("/reject")
    public Result<?> reject(@RequestBody Map<String, Object> params) {
        Long instanceId = Long.parseLong(params.get("instanceId").toString());
        Long approverId = Long.parseLong(params.get("approverId").toString());
        String comment = (String) params.getOrDefault("comment", "拒绝");
        approvalService.reject(instanceId, approverId, comment);
        return Result.success("已拒绝");
    }

    /**
     * 退回上一节点
     */
    @PostMapping("/return")
    public Result<?> returnToPrev(@RequestBody Map<String, Object> params) {
        Long instanceId = Long.parseLong(params.get("instanceId").toString());
        Long approverId = Long.parseLong(params.get("approverId").toString());
        String comment = (String) params.getOrDefault("comment", "退回");
        approvalService.returnToPrev(instanceId, approverId, comment);
        return Result.success("已退回");
    }

    /**
     * 转办
     */
    @PostMapping("/transfer")
    public Result<?> transfer(@RequestBody Map<String, Object> params) {
        Long instanceId = Long.parseLong(params.get("instanceId").toString());
        Long fromUserId = Long.parseLong(params.get("fromUserId").toString());
        Long toUserId = Long.parseLong(params.get("toUserId").toString());
        String comment = (String) params.getOrDefault("comment", "");
        approvalService.transfer(instanceId, fromUserId, toUserId, comment);
        return Result.success("已转办");
    }

    /**
     * 撤回申请
     */
    @PostMapping("/withdraw")
    public Result<?> withdraw(@RequestBody Map<String, Object> params) {
        Long instanceId = Long.parseLong(params.get("instanceId").toString());
        Long applicantId = Long.parseLong(params.get("applicantId").toString());
        approvalService.withdraw(instanceId, applicantId);
        return Result.success("已撤回");
    }

    /**
     * 我的待办列表
     */
    @GetMapping("/todo")
    public Result<?> myTodo(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam Long userId,
            @RequestParam(required = false) String workflowType) {
        Page<HrWorkflowTodo> page = new Page<>(current, size);
        return Result.success(approvalService.getMyTodo(page, userId, workflowType));
    }

    /**
     * 我的已办列表
     */
    @GetMapping("/done")
    public Result<?> myDone(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam Long userId,
            @RequestParam(required = false) String workflowType) {
        Page<HrWorkflowTodo> page = new Page<>(current, size);
        return Result.success(approvalService.getMyDone(page, userId, workflowType));
    }

    /**
     * 我的申请列表
     */
    @GetMapping("/applications")
    public Result<?> myApplications(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam Long applicantId,
            @RequestParam(required = false) String workflowType,
            @RequestParam(required = false) String status) {
        Page<SysWorkflowInstance> page = new Page<>(current, size);
        return Result.success(approvalService.getMyApplications(page, applicantId, workflowType, status));
    }

    /**
     * 待办数量
     */
    @GetMapping("/todo/count")
    public Result<?> todoCount(@RequestParam Long userId) {
        Map<String, Object> result = new HashMap<>();
        result.put("count", approvalService.getTodoCount(userId));
        return Result.success(result);
    }

    /**
     * 流程实例详情
     */
    @GetMapping("/instance/{id}")
    public Result<?> instanceDetail(@PathVariable Long id) {
        return Result.success(approvalService.getInstanceDetail(id));
    }

    /**
     * 审批记录
     */
    @GetMapping("/instance/{id}/records")
    public Result<?> approvalRecords(@PathVariable Long id) {
        return Result.success(approvalService.getApprovalRecords(id));
    }
}
