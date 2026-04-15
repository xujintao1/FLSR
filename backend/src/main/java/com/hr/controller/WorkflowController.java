package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.*;
import com.hr.service.WorkflowService;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/system/workflow")
public class WorkflowController {

    @Autowired
    private WorkflowService workflowService;

    /**
     * 获取流程定义列表
     */
    @GetMapping("/list")
    public Result<List<SysWorkflowDef>> list() {
        return Result.success(workflowService.listWithNodes());
    }

    /**
     * 获取流程定义详情
     */
    @GetMapping("/{id}")
    public Result<SysWorkflowDef> getById(@PathVariable Long id) {
        return Result.success(workflowService.getByIdWithNodes(id));
    }

    /**
     * 根据流程类型获取流程定义
     */
    @GetMapping("/type/{workflowType}")
    public Result<SysWorkflowDef> getByType(@PathVariable String workflowType) {
        return Result.success(workflowService.getByType(workflowType));
    }

    /**
     * 保存流程定义（含节点）
     */
    @PostMapping
    public Result<?> save(@RequestBody SysWorkflowDef def) {
        workflowService.saveWorkflow(def);
        return Result.success(def);
    }

    /**
     * 更新流程定义
     */
    @PutMapping
    public Result<?> update(@RequestBody SysWorkflowDef def) {
        workflowService.saveWorkflow(def);
        return Result.success("更新成功");
    }

    /**
     * 删除流程定义
     */
    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        workflowService.deleteWorkflow(id);
        return Result.success("删除成功");
    }

    /**
     * 获取流程节点列表
     */
    @GetMapping("/{workflowId}/nodes")
    public Result<List<SysWorkflowNode>> getNodes(@PathVariable Long workflowId) {
        return Result.success(workflowService.getNodesByWorkflowId(workflowId));
    }

    /**
     * 保存节点
     */
    @PostMapping("/node")
    public Result<?> saveNode(@RequestBody SysWorkflowNode node) {
        workflowService.saveNode(node);
        return Result.success("保存成功");
    }

    /**
     * 删除节点
     */
    @DeleteMapping("/node/{id}")
    public Result<?> deleteNode(@PathVariable Long id) {
        workflowService.deleteNode(id);
        return Result.success("删除成功");
    }

    /**
     * 分页查询审批历史
     */
    @GetMapping("/history/page")
    public Result<?> pageHistory(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String workflowType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        Page<SysWorkflowInstance> page = new Page<>(current, size);
        return Result.success(workflowService.pageInstances(page, workflowType, status, keyword));
    }

    /**
     * 获取审批实例详情
     */
    @GetMapping("/instance/{id}")
    public Result<SysWorkflowInstance> getInstanceById(@PathVariable Long id) {
        return Result.success(workflowService.getInstanceById(id));
    }

    /**
     * 获取审批记录
     */
    @GetMapping("/instance/{instanceId}/records")
    public Result<List<SysWorkflowRecord>> getRecords(@PathVariable Long instanceId) {
        return Result.success(workflowService.getRecordsByInstanceId(instanceId));
    }

    /**
     * 根据业务类型获取审批历史
     */
    @GetMapping("/history/type/{workflowType}")
    public Result<List<SysWorkflowInstance>> getHistoryByType(@PathVariable String workflowType) {
        return Result.success(workflowService.getInstancesByWorkflowType(workflowType));
    }

    /**
     * 获取流程表单字段列表
     */
    @GetMapping("/{workflowId}/fields")
    public Result<List<SysWorkflowFormField>> getFormFields(@PathVariable Long workflowId) {
        return Result.success(workflowService.getFormFieldsByWorkflowId(workflowId));
    }

    /**
     * 批量保存流程表单字段
     */
    @PostMapping("/{workflowId}/fields")
    public Result<?> saveFormFields(@PathVariable Long workflowId, @RequestBody List<SysWorkflowFormField> fields) {
        workflowService.saveFormFields(workflowId, fields);
        return Result.success("保存成功");
    }

    /**
     * 保存单个表单字段
     */
    @PostMapping("/field")
    public Result<?> saveFormField(@RequestBody SysWorkflowFormField field) {
        workflowService.saveFormField(field);
        return Result.success("保存成功");
    }

    /**
     * 删除表单字段
     */
    @DeleteMapping("/field/{id}")
    public Result<?> deleteFormField(@PathVariable Long id) {
        workflowService.deleteFormField(id);
        return Result.success("删除成功");
    }

    /**
     * 批量保存流程节点
     */
    @PostMapping("/{workflowId}/nodes")
    public Result<?> saveNodes(@PathVariable Long workflowId, @RequestBody List<SysWorkflowNode> nodes) {
        workflowService.saveNodes(workflowId, nodes);
        return Result.success("保存成功");
    }
}
