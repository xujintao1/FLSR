package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.*;
import com.hr.service.OaSyncService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * OA系统对接控制器
 * 提供人力系统与外部OA系统的审批流互通接口
 */
@RestController
@RequestMapping("/api/oa")
public class OaSyncController {

    @Autowired
    private OaSyncService oaSyncService;

    // ==================== OA配置管理 ====================

    /**
     * 获取OA配置列表
     */
    @GetMapping("/config/list")
    public Result<List<HrOaConfig>> listConfigs() {
        return Result.success(oaSyncService.listConfigs());
    }

    /**
     * 获取启用的OA配置
     */
    @GetMapping("/config/enabled")
    public Result<List<HrOaConfig>> listEnabledConfigs() {
        return Result.success(oaSyncService.listEnabledConfigs());
    }

    /**
     * 保存OA配置
     */
    @PostMapping("/config")
    public Result<?> saveConfig(@RequestBody HrOaConfig config) {
        oaSyncService.saveConfig(config);
        return Result.success("保存成功");
    }

    /**
     * 删除OA配置
     */
    @DeleteMapping("/config/{id}")
    public Result<?> deleteConfig(@PathVariable Long id) {
        oaSyncService.deleteConfig(id);
        return Result.success("删除成功");
    }

    // ==================== 同步记录管理 ====================

    /**
     * 分页查询同步记录
     */
    @GetMapping("/sync/page")
    public Result<?> pageSyncRecords(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String oaCode,
            @RequestParam(required = false) String syncStatus,
            @RequestParam(required = false) String keyword) {
        Page<HrOaSync> page = new Page<>(current, size);
        return Result.success(oaSyncService.pageSyncRecords(page, oaCode, syncStatus, keyword));
    }

    /**
     * 获取流程实例的OA同步状态
     */
    @GetMapping("/sync/instance/{instanceId}")
    public Result<HrOaSync> getSyncByInstanceId(@PathVariable Long instanceId) {
        return Result.success(oaSyncService.getSyncByInstanceId(instanceId));
    }

    /**
     * 获取完整审批进度（合并本地和OA记录）
     */
    @GetMapping("/progress/{instanceId}")
    public Result<Map<String, Object>> getApprovalProgress(@PathVariable Long instanceId) {
        return Result.success(oaSyncService.getApprovalProgress(instanceId));
    }
    
    /**
     * 获取OA系统的实际审批进度
     * 直接从OA系统获取流程的任务列表和审批状态
     * @param instanceId OA流程实例ID（UUID）或候选人ID
     * @param external 是否通过外部ID（候选人ID）查询
     */
    @GetMapping("/oa-progress/{instanceId}")
    public Result<Map<String, Object>> getOaApprovalProgress(
            @PathVariable String instanceId,
            @RequestParam(required = false, defaultValue = "false") boolean external) {
        System.out.println("[OaSyncController] getOaApprovalProgress called, instanceId=" + instanceId + ", external=" + external);
        Map<String, Object> progress = oaApiClient.getApprovalProgress(instanceId, external);
        System.out.println("[OaSyncController] OA progress result: " + progress);
        if (progress == null) {
            return Result.error("未找到对应的OA流程记录");
        }
        return Result.success(progress);
    }

    /**
     * 手动重试同步
     */
    @PostMapping("/sync/retry/{syncId}")
    public Result<?> retrySyncToOa(@PathVariable Long syncId) {
        oaSyncService.retrySyncToOa(syncId);
        return Result.success("已发起重试");
    }

    // ==================== OA系统回调接口 ====================

    /**
     * OA系统回调 - 更新审批状态
     * OA系统审批完成后调用此接口通知人力系统
     */
    @PostMapping("/callback/status")
    public Result<?> callbackUpdateStatus(@RequestBody Map<String, Object> params) {
        String oaInstanceId = (String) params.get("oaInstanceId");
        String oaStatus = (String) params.get("oaStatus");
        String message = (String) params.get("message");
        
        oaSyncService.updateSyncStatus(oaInstanceId, oaStatus, message);
        return Result.success("状态更新成功");
    }

    /**
     * OA系统回调 - 推送审批记录
     * OA系统每个节点审批后调用此接口推送审批明细
     */
    @PostMapping("/callback/record")
    public Result<?> callbackApprovalRecord(@RequestBody HrOaApprovalRecord record) {
        oaSyncService.receiveApprovalRecord(record);
        return Result.success("记录接收成功");
    }

    // ==================== 提供给OA系统的查询接口 ====================

    /**
     * OA系统查询 - 根据员工工号查询待审批流程
     * OA系统可调用此接口获取员工相关的待审批信息
     */
    @GetMapping("/query/pending")
    public Result<List<Map<String, Object>>> queryPendingByEmployee(
            @RequestParam String employeeNo) {
        return Result.success(oaSyncService.queryPendingByEmployee(employeeNo));
    }

    /**
     * OA系统查询 - 获取流程实例详情
     */
    @GetMapping("/query/instance/{instanceId}")
    public Result<Map<String, Object>> queryInstanceDetail(@PathVariable Long instanceId) {
        return Result.success(oaSyncService.getApprovalProgress(instanceId));
    }

    /**
     * OA系统查询 - 获取OA审批记录
     */
    @GetMapping("/query/records/{instanceId}")
    public Result<List<HrOaApprovalRecord>> queryOaRecords(@PathVariable Long instanceId) {
        return Result.success(oaSyncService.getOaApprovalRecords(instanceId));
    }

    // ==================== 流程映射配置管理 ====================

    /**
     * 获取所有流程映射配置
     * 配置人力系统流程类型与OA系统流程标识的对应关系
     */
    @GetMapping("/mapping/list")
    public Result<List<HrOaWorkflowMapping>> listWorkflowMappings() {
        return Result.success(oaSyncService.listWorkflowMappings());
    }

    /**
     * 获取单个流程映射配置
     */
    @GetMapping("/mapping/{hrWorkflowType}")
    public Result<HrOaWorkflowMapping> getWorkflowMapping(@PathVariable String hrWorkflowType) {
        return Result.success(oaSyncService.getWorkflowMapping(hrWorkflowType));
    }

    /**
     * 保存流程映射配置
     */
    @PostMapping("/mapping")
    public Result<?> saveWorkflowMapping(@RequestBody HrOaWorkflowMapping mapping) {
        oaSyncService.saveWorkflowMapping(mapping);
        return Result.success("保存成功");
    }

    /**
     * 删除流程映射配置
     */
    @DeleteMapping("/mapping/{id}")
    public Result<?> deleteWorkflowMapping(@PathVariable Long id) {
        oaSyncService.deleteWorkflowMapping(id);
        return Result.success("删除成功");
    }
    
    // ==================== OA审批流预览接口 ====================
    
    @Autowired
    private com.hr.service.OaApiClient oaApiClient;
    
    /**
     * 预览OA审批流程
     * 在提交前调用此接口预览审批流程节点
     */
    @GetMapping("/preview/{processKey}")
    public Result<Map<String, Object>> previewApprovalFlow(@PathVariable String processKey) {
        Map<String, Object> preview = oaApiClient.previewApprovalFlow(processKey);
        if (preview == null) {
            return Result.error("未找到对应的流程定义或OA系统不可用");
        }
        return Result.success(preview);
    }
    
    /**
     * 获取OA可用流程定义列表
     */
    @GetMapping("/definitions")
    public Result<List<Map<String, Object>>> getOaProcessDefinitions() {
        List<Map<String, Object>> definitions = oaApiClient.getProcessDefinitions();
        return Result.success(definitions);
    }
    
    /**
     * 根据表单数据匹配审批流程
     * 在提交前根据填写的数据选择对应的审批分支
     */
    @PostMapping("/match/{processKey}")
    public Result<Map<String, Object>> matchApprovalFlow(
            @PathVariable String processKey,
            @RequestBody Map<String, Object> formData) {
        Map<String, Object> matchedFlow = oaApiClient.matchApprovalFlow(processKey, formData);
        if (matchedFlow == null) {
            return Result.error("未找到对应的流程定义或OA系统不可用");
        }
        return Result.success(matchedFlow);
    }
}
