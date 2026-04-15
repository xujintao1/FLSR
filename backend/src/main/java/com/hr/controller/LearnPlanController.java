package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.LearnCourse;
import com.hr.entity.LearnPlan;
import com.hr.entity.LearnPlanCourse;
import com.hr.service.LearnCourseService;
import com.hr.service.LearnPlanCourseService;
import com.hr.service.LearnPlanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/learn/plan")
public class LearnPlanController {

    @Autowired
    private LearnPlanService planService;
    
    @Autowired
    private LearnPlanCourseService planCourseService;
    
    @Autowired
    private LearnCourseService courseService;

    @GetMapping("/page")
    public Result<?> page(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String status) {
        
        LambdaQueryWrapper<LearnPlan> wrapper = new LambdaQueryWrapper<>();
        if (title != null && !title.isEmpty()) {
            wrapper.like(LearnPlan::getTitle, title);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(LearnPlan::getStatus, status);
        }
        wrapper.orderByDesc(LearnPlan::getCreateTime);
        
        Page<LearnPlan> page = planService.page(new Page<>(current, size), wrapper);
        
        // 填充课程数量
        if (!page.getRecords().isEmpty()) {
            List<Long> planIds = page.getRecords().stream()
                .map(LearnPlan::getId)
                .collect(Collectors.toList());
            
            List<LearnPlanCourse> planCourses = planCourseService.list(
                new LambdaQueryWrapper<LearnPlanCourse>().in(LearnPlanCourse::getPlanId, planIds)
            );
            
            Map<Long, Long> courseCountMap = planCourses.stream()
                .collect(Collectors.groupingBy(LearnPlanCourse::getPlanId, Collectors.counting()));
            
            page.getRecords().forEach(plan -> {
                plan.setCourseCount(courseCountMap.getOrDefault(plan.getId(), 0L).intValue());
                if (plan.getTargetUsers() != null && !plan.getTargetUsers().isEmpty()) {
                    plan.setUserCount(plan.getTargetUsers().split(",").length);
                } else {
                    plan.setUserCount(0);
                }
            });
        }
        
        return Result.success(page);
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        LearnPlan plan = planService.getById(id);
        if (plan != null) {
            // 获取关联课程
            List<LearnPlanCourse> planCourses = planCourseService.list(
                new LambdaQueryWrapper<LearnPlanCourse>()
                    .eq(LearnPlanCourse::getPlanId, id)
                    .orderByAsc(LearnPlanCourse::getSortOrder)
            );
            
            if (!planCourses.isEmpty()) {
                List<Long> courseIds = planCourses.stream()
                    .map(LearnPlanCourse::getCourseId)
                    .collect(Collectors.toList());
                List<LearnCourse> courses = courseService.listByIds(courseIds);
                plan.setCourses(courses);
            }
        }
        return Result.success(plan);
    }

    @PostMapping
    public Result<?> save(@RequestBody Map<String, Object> params) {
        LearnPlan plan = new LearnPlan();
        plan.setTitle((String) params.get("title"));
        plan.setDescription((String) params.get("description"));
        
        String startDate = (String) params.get("startDate");
        String endDate = (String) params.get("endDate");
        if (startDate != null && !startDate.isEmpty()) {
            plan.setStartDate(java.time.LocalDate.parse(startDate));
        }
        if (endDate != null && !endDate.isEmpty()) {
            plan.setEndDate(java.time.LocalDate.parse(endDate));
        }
        
        plan.setTargetDept((String) params.get("targetDept"));
        plan.setTargetUsers((String) params.get("targetUsers"));
        plan.setStatus("draft");
        plan.setCreateBy((String) params.get("createBy"));
        plan.setCreateTime(LocalDateTime.now());
        plan.setUpdateTime(LocalDateTime.now());
        
        planService.save(plan);
        
        // 保存关联课程
        @SuppressWarnings("unchecked")
        List<Number> courseIds = (List<Number>) params.get("courseIds");
        if (courseIds != null && !courseIds.isEmpty()) {
            int order = 0;
            for (Number courseId : courseIds) {
                LearnPlanCourse pc = new LearnPlanCourse();
                pc.setPlanId(plan.getId());
                pc.setCourseId(courseId.longValue());
                pc.setIsRequired(1);
                pc.setSortOrder(order++);
                planCourseService.save(pc);
            }
        }
        
        return Result.success(plan.getId());
    }

    @PutMapping
    public Result<?> update(@RequestBody Map<String, Object> params) {
        Long id = ((Number) params.get("id")).longValue();
        
        LearnPlan plan = new LearnPlan();
        plan.setId(id);
        plan.setTitle((String) params.get("title"));
        plan.setDescription((String) params.get("description"));
        
        String startDate = (String) params.get("startDate");
        String endDate = (String) params.get("endDate");
        if (startDate != null && !startDate.isEmpty()) {
            plan.setStartDate(java.time.LocalDate.parse(startDate));
        }
        if (endDate != null && !endDate.isEmpty()) {
            plan.setEndDate(java.time.LocalDate.parse(endDate));
        }
        
        plan.setTargetDept((String) params.get("targetDept"));
        plan.setTargetUsers((String) params.get("targetUsers"));
        plan.setUpdateTime(LocalDateTime.now());
        
        planService.updateById(plan);
        
        // 更新关联课程
        planCourseService.remove(
            new LambdaQueryWrapper<LearnPlanCourse>().eq(LearnPlanCourse::getPlanId, id)
        );
        
        @SuppressWarnings("unchecked")
        List<Number> courseIds = (List<Number>) params.get("courseIds");
        if (courseIds != null && !courseIds.isEmpty()) {
            int order = 0;
            for (Number courseId : courseIds) {
                LearnPlanCourse pc = new LearnPlanCourse();
                pc.setPlanId(id);
                pc.setCourseId(courseId.longValue());
                pc.setIsRequired(1);
                pc.setSortOrder(order++);
                planCourseService.save(pc);
            }
        }
        
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        planCourseService.remove(
            new LambdaQueryWrapper<LearnPlanCourse>().eq(LearnPlanCourse::getPlanId, id)
        );
        planService.removeById(id);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    public Result<?> updateStatus(@PathVariable Long id, @RequestParam String status) {
        LearnPlan plan = new LearnPlan();
        plan.setId(id);
        plan.setStatus(status);
        plan.setUpdateTime(LocalDateTime.now());
        planService.updateById(plan);
        return Result.success();
    }
}
