package com.hr.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hr.common.Result;
import com.hr.entity.SatisfactionResponse;
import com.hr.entity.SatisfactionSurvey;
import com.hr.service.SatisfactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 满意度调查控制器
 */
@RestController
@RequestMapping("/api/satisfaction")
@RequiredArgsConstructor
public class SatisfactionController {
    
    private final SatisfactionService satisfactionService;
    
    // ==================== 调查管理 ====================
    
    /**
     * 分页查询调查列表
     */
    @GetMapping("/survey/list")
    public Result<Map<String, Object>> listSurveys(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        IPage<SatisfactionSurvey> result = satisfactionService.listSurveys(page, size, status, keyword);
        Map<String, Object> data = new HashMap<>();
        data.put("list", result.getRecords());
        data.put("total", result.getTotal());
        return Result.success(data);
    }
    
    /**
     * 获取调查详情
     */
    @GetMapping("/survey/{id}")
    public Result<SatisfactionSurvey> getSurveyDetail(@PathVariable Long id) {
        SatisfactionSurvey survey = satisfactionService.getSurveyDetail(id);
        if (survey == null) {
            return Result.error("调查不存在");
        }
        return Result.success(survey);
    }
    
    /**
     * 创建调查
     */
    @PostMapping("/survey")
    public Result<SatisfactionSurvey> createSurvey(@RequestBody SatisfactionSurvey survey) {
        SatisfactionSurvey created = satisfactionService.createSurvey(survey);
        return Result.success("创建成功", created);
    }
    
    /**
     * 更新调查
     */
    @PutMapping("/survey/{id}")
    public Result<SatisfactionSurvey> updateSurvey(@PathVariable Long id, @RequestBody SatisfactionSurvey survey) {
        survey.setId(id);
        SatisfactionSurvey updated = satisfactionService.updateSurvey(survey);
        return Result.success("更新成功", updated);
    }
    
    /**
     * 删除调查
     */
    @DeleteMapping("/survey/{id}")
    public Result<Void> deleteSurvey(@PathVariable Long id) {
        satisfactionService.deleteSurvey(id);
        return Result.success("删除成功", null);
    }
    
    /**
     * 发布调查
     * @param targetUsers 目标用户列表，每个元素包含 userId 或 username
     */
    @PostMapping("/survey/{id}/publish")
    public Result<Void> publishSurvey(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> targetUsers = body != null 
            ? (List<Map<String, Object>>) body.get("targetUsers") 
            : null;
        satisfactionService.publishSurvey(id, targetUsers);
        return Result.success("发布成功", null);
    }
    
    /**
     * 结束调查
     */
    @PostMapping("/survey/{id}/end")
    public Result<Void> endSurvey(@PathVariable Long id) {
        satisfactionService.endSurvey(id);
        return Result.success("已结束", null);
    }
    
    // ==================== 员工填写 ====================
    
    /**
     * 获取可参与的调查列表
     */
    @GetMapping("/active")
    public Result<List<SatisfactionSurvey>> getActiveSurveys(@RequestParam Long employeeId) {
        List<SatisfactionSurvey> surveys = satisfactionService.getActiveSurveys(employeeId);
        return Result.success(surveys);
    }
    
    /**
     * 检查是否已参与
     */
    @GetMapping("/check-participated")
    public Result<Boolean> checkParticipated(
            @RequestParam Long surveyId,
            @RequestParam Long employeeId) {
        boolean participated = satisfactionService.hasParticipated(surveyId, employeeId);
        return Result.success(participated);
    }
    
    /**
     * 提交答卷
     */
    @PostMapping("/response")
    public Result<SatisfactionResponse> submitResponse(@RequestBody SatisfactionResponse response) {
        try {
            SatisfactionResponse submitted = satisfactionService.submitResponse(response);
            return Result.success("提交成功", submitted);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
    
    // ==================== 统计分析 ====================
    
    /**
     * 获取调查统计数据
     */
    @GetMapping("/survey/{id}/stats")
    public Result<Map<String, Object>> getSurveyStats(@PathVariable Long id) {
        Map<String, Object> stats = satisfactionService.getSurveyStats(id);
        return Result.success(stats);
    }
    
    /**
     * 按部门分析调查数据
     * @param id 调查ID
     * @param deptId 部门ID(可选)
     * @param employeeName 员工姓名(可选)
     */
    @GetMapping("/survey/{id}/analyze-by-dept")
    public Result<Map<String, Object>> analyzeSurveyByDept(
            @PathVariable Long id,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) String employeeName) {
        try {
            Map<String, Object> analysis = satisfactionService.analyzeSurveyByDept(id, deptId, employeeName);
            return Result.success(analysis);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
    
    // ==================== OA流程数据分析 ====================
    
    /**
     * 从OA获取满意度调查流程数据并按部门分析
     * @param processKey OA流程标识（如 PROC-N7Z1J6915670RZYT1RWMZNJ8CSQUZB）
     * @param deptName 部门名称筛选（可选）
     * @param employeeName 员工姓名筛选（可选）
     */
    @GetMapping("/oa/analyze/{processKey}")
    public Result<Map<String, Object>> analyzeOaSurveyByDept(
            @PathVariable String processKey,
            @RequestParam(required = false) String deptName,
            @RequestParam(required = false) String employeeName) {
        try {
            Map<String, Object> analysis = satisfactionService.analyzeOaSurveyByDept(processKey, deptName, employeeName);
            return Result.success(analysis);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
    
    /**
     * 从OA获取满意度调查明细数据
     * @param processKey OA流程标识
     * @param deptName 部门名称筛选（可选）
     * @param employeeName 员工姓名筛选（可选）
     */
    @GetMapping("/oa/detail/{processKey}")
    public Result<Map<String, Object>> getOaSurveyDetail(
            @PathVariable String processKey,
            @RequestParam(required = false) String deptName,
            @RequestParam(required = false) String employeeName,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            Map<String, Object> detail = satisfactionService.getOaSurveyDetail(processKey, deptName, employeeName, startDate, endDate, page, size);
            return Result.success(detail);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
    
    /**
     * 获取OA部门列表（带排序信息）
     */
    @GetMapping("/oa/depts")
    public Result<List<Map<String, Object>>> getOaDepts() {
        try {
            List<Map<String, Object>> depts = satisfactionService.getOaDepts();
            return Result.success(depts);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}
