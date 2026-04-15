package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.HrRecruitDemand;
import com.hr.entity.SysWorkflowInstance;
import com.hr.service.RecruitDemandService;
import com.hr.service.WorkflowApprovalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/recruit/demand")
public class RecruitDemandController {

    @Autowired
    private RecruitDemandService demandService;
    
    @Autowired
    private WorkflowApprovalService approvalService;

    /**
     * 分页查询招聘需求
     */
    @GetMapping("/page")
    public Result<?> page(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) String keyword) {
        Page<HrRecruitDemand> page = new Page<>(current, size);
        return Result.success(demandService.pageDemands(page, status, deptId, keyword));
    }

    /**
     * 获取详情
     */
    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        return Result.success(demandService.getById(id));
    }

    /**
     * 新增招聘需求（草稿）
     */
    @PostMapping
    public Result<?> save(@RequestBody HrRecruitDemand demand) {
        demand.setStatus("draft");
        demandService.save(demand);
        return Result.success(demand);
    }

    /**
     * 更新招聘需求
     */
    @PutMapping
    public Result<?> update(@RequestBody HrRecruitDemand demand) {
        demandService.updateById(demand);
        return Result.success("更新成功");
    }

    /**
     * 删除招聘需求
     */
    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        HrRecruitDemand demand = demandService.getById(id);
        if (demand != null && !"draft".equals(demand.getStatus())) {
            return Result.error("只能删除草稿状态的需求");
        }
        demandService.removeById(id);
        return Result.success("删除成功");
    }

    /**
     * 提交审批
     */
    @PostMapping("/{id}/submit")
    public Result<?> submit(@PathVariable Long id, @RequestParam Long applicantId) {
        HrRecruitDemand demand = demandService.getById(id);
        if (demand == null) {
            return Result.error("需求不存在");
        }
        if (!"draft".equals(demand.getStatus()) && !"rejected".equals(demand.getStatus())) {
            return Result.error("只能提交草稿或被拒绝的需求");
        }
        
        try {
            // 启动审批流程
            SysWorkflowInstance instance = approvalService.startWorkflowByType(
                    "recruit_demand",
                    "招聘需求申请: " + demand.getPositionName(),
                    applicantId,
                    demand.getId(),
                    "recruit_demand",
                    null
            );
            
            // 更新需求状态
            demand.setStatus("pending");
            demand.setWorkflowInstanceId(instance.getId());
            demand.setApplicantId(applicantId);
            demandService.updateById(demand);
            
            return Result.success("提交成功");
        } catch (Exception e) {
            return Result.error("提交失败: " + e.getMessage());
        }
    }

    /**
     * 审批通过回调
     */
    @PostMapping("/{id}/approve")
    public Result<?> approve(@PathVariable Long id) {
        HrRecruitDemand demand = demandService.getById(id);
        if (demand != null) {
            demand.setStatus("recruiting");
            demand.setApprovedTime(LocalDateTime.now());
            demandService.updateById(demand);
        }
        return Result.success("已批准");
    }

    /**
     * 审批拒绝回调
     */
    @PostMapping("/{id}/reject")
    public Result<?> reject(@PathVariable Long id) {
        HrRecruitDemand demand = demandService.getById(id);
        if (demand != null) {
            demand.setStatus("rejected");
            demandService.updateById(demand);
        }
        return Result.success("已拒绝");
    }

    /**
     * 完成招聘
     */
    @PostMapping("/{id}/complete")
    public Result<?> complete(@PathVariable Long id) {
        HrRecruitDemand demand = demandService.getById(id);
        if (demand != null) {
            demand.setStatus("completed");
            demandService.updateById(demand);
        }
        return Result.success("已完成");
    }

    /**
     * 取消需求
     */
    @PostMapping("/{id}/cancel")
    public Result<?> cancel(@PathVariable Long id) {
        HrRecruitDemand demand = demandService.getById(id);
        if (demand != null) {
            demand.setStatus("cancelled");
            demandService.updateById(demand);
        }
        return Result.success("已取消");
    }

    /**
     * 统计数据
     */
    @GetMapping("/statistics")
    public Result<?> statistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", demandService.count());
        stats.put("draft", demandService.lambdaQuery().eq(HrRecruitDemand::getStatus, "draft").count());
        stats.put("pending", demandService.lambdaQuery().eq(HrRecruitDemand::getStatus, "pending").count());
        stats.put("recruiting", demandService.lambdaQuery().eq(HrRecruitDemand::getStatus, "recruiting").count());
        stats.put("completed", demandService.lambdaQuery().eq(HrRecruitDemand::getStatus, "completed").count());
        return Result.success(stats);
    }
}
