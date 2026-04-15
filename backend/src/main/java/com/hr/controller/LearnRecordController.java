package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.LearnCourse;
import com.hr.entity.LearnPlan;
import com.hr.entity.LearnRecord;
import com.hr.service.LearnCourseService;
import com.hr.service.LearnPlanService;
import com.hr.service.LearnRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/learn/record")
public class LearnRecordController {

    @Autowired
    private LearnRecordService recordService;
    
    @Autowired
    private LearnCourseService courseService;
    
    @Autowired
    private LearnPlanService planService;

    @GetMapping("/page")
    public Result<?> page(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) String status) {
        
        LambdaQueryWrapper<LearnRecord> wrapper = new LambdaQueryWrapper<>();
        if (userName != null && !userName.isEmpty()) {
            wrapper.like(LearnRecord::getUserName, userName);
        }
        if (courseId != null) {
            wrapper.eq(LearnRecord::getCourseId, courseId);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(LearnRecord::getStatus, status);
        }
        wrapper.orderByDesc(LearnRecord::getUpdateTime);
        
        Page<LearnRecord> page = recordService.page(new Page<>(current, size), wrapper);
        
        // 填充课程和计划名称
        if (!page.getRecords().isEmpty()) {
            List<Long> courseIds = page.getRecords().stream()
                .map(LearnRecord::getCourseId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
            
            List<Long> planIds = page.getRecords().stream()
                .map(LearnRecord::getPlanId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
            
            Map<Long, String> courseMap = new HashMap<>();
            Map<Long, String> planMap = new HashMap<>();
            
            if (!courseIds.isEmpty()) {
                courseMap = courseService.listByIds(courseIds).stream()
                    .collect(Collectors.toMap(LearnCourse::getId, LearnCourse::getTitle));
            }
            
            if (!planIds.isEmpty()) {
                planMap = planService.listByIds(planIds).stream()
                    .collect(Collectors.toMap(LearnPlan::getId, LearnPlan::getTitle));
            }
            
            Map<Long, String> finalCourseMap = courseMap;
            Map<Long, String> finalPlanMap = planMap;
            
            page.getRecords().forEach(record -> {
                if (record.getCourseId() != null) {
                    record.setCourseTitle(finalCourseMap.get(record.getCourseId()));
                }
                if (record.getPlanId() != null) {
                    record.setPlanTitle(finalPlanMap.get(record.getPlanId()));
                }
            });
        }
        
        return Result.success(page);
    }

    @GetMapping("/my")
    public Result<?> myRecords(
            @RequestParam Long userId,
            @RequestParam(required = false) String status) {
        
        LambdaQueryWrapper<LearnRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LearnRecord::getUserId, userId);
        if (status != null && !status.isEmpty()) {
            wrapper.eq(LearnRecord::getStatus, status);
        }
        wrapper.orderByDesc(LearnRecord::getUpdateTime);
        
        List<LearnRecord> records = recordService.list(wrapper);
        
        // 填充课程名称
        if (!records.isEmpty()) {
            List<Long> courseIds = records.stream()
                .map(LearnRecord::getCourseId)
                .distinct()
                .collect(Collectors.toList());
            
            Map<Long, String> courseMap = courseService.listByIds(courseIds).stream()
                .collect(Collectors.toMap(LearnCourse::getId, LearnCourse::getTitle));
            
            records.forEach(record -> {
                record.setCourseTitle(courseMap.get(record.getCourseId()));
            });
        }
        
        return Result.success(records);
    }

    @GetMapping("/stats")
    public Result<?> stats(@RequestParam(required = false) Long userId) {
        Map<String, Object> stats = new HashMap<>();
        
        LambdaQueryWrapper<LearnRecord> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) {
            wrapper.eq(LearnRecord::getUserId, userId);
        }
        
        long total = recordService.count(wrapper);
        
        LambdaQueryWrapper<LearnRecord> completedWrapper = new LambdaQueryWrapper<>();
        if (userId != null) {
            completedWrapper.eq(LearnRecord::getUserId, userId);
        }
        completedWrapper.eq(LearnRecord::getStatus, "completed");
        long completed = recordService.count(completedWrapper);
        
        LambdaQueryWrapper<LearnRecord> learningWrapper = new LambdaQueryWrapper<>();
        if (userId != null) {
            learningWrapper.eq(LearnRecord::getUserId, userId);
        }
        learningWrapper.eq(LearnRecord::getStatus, "learning");
        long learning = recordService.count(learningWrapper);
        
        stats.put("total", total);
        stats.put("completed", completed);
        stats.put("learning", learning);
        
        return Result.success(stats);
    }

    @PostMapping("/start")
    public Result<?> startLearning(@RequestBody LearnRecord record) {
        // 检查是否已有记录
        LambdaQueryWrapper<LearnRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LearnRecord::getUserId, record.getUserId());
        wrapper.eq(LearnRecord::getCourseId, record.getCourseId());
        
        LearnRecord existing = recordService.getOne(wrapper);
        if (existing != null) {
            existing.setUpdateTime(LocalDateTime.now());
            recordService.updateById(existing);
            return Result.success(existing.getId());
        }
        
        record.setProgress(0);
        record.setStudyDuration(0);
        record.setStatus("learning");
        record.setStartTime(LocalDateTime.now());
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        recordService.save(record);
        
        return Result.success(record.getId());
    }

    @PutMapping("/progress")
    public Result<?> updateProgress(@RequestBody LearnRecord record) {
        LearnRecord existing = recordService.getById(record.getId());
        if (existing != null) {
            existing.setProgress(record.getProgress());
            existing.setStudyDuration(existing.getStudyDuration() + (record.getStudyDuration() != null ? record.getStudyDuration() : 0));
            existing.setUpdateTime(LocalDateTime.now());
            
            if (record.getProgress() >= 100) {
                existing.setStatus("completed");
                existing.setCompleteTime(LocalDateTime.now());
            }
            
            recordService.updateById(existing);
        }
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        recordService.removeById(id);
        return Result.success();
    }
}
