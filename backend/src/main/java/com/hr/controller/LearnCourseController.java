package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.LearnCategory;
import com.hr.entity.LearnChapter;
import com.hr.entity.LearnCourse;
import com.hr.service.LearnCategoryService;
import com.hr.service.LearnChapterService;
import com.hr.service.LearnCourseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/learn/course")
public class LearnCourseController {

    @Autowired
    private LearnCourseService courseService;
    
    @Autowired
    private LearnCategoryService categoryService;
    
    @Autowired
    private LearnChapterService chapterService;

    @GetMapping("/page")
    public Result<?> page(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String courseType,
            @RequestParam(required = false) Integer status) {
        
        LambdaQueryWrapper<LearnCourse> wrapper = new LambdaQueryWrapper<>();
        if (title != null && !title.isEmpty()) {
            wrapper.like(LearnCourse::getTitle, title);
        }
        if (categoryId != null) {
            wrapper.eq(LearnCourse::getCategoryId, categoryId);
        }
        if (courseType != null && !courseType.isEmpty()) {
            wrapper.eq(LearnCourse::getCourseType, courseType);
        }
        if (status != null) {
            wrapper.eq(LearnCourse::getStatus, status);
        }
        wrapper.orderByDesc(LearnCourse::getCreateTime);
        
        Page<LearnCourse> page = courseService.page(new Page<>(current, size), wrapper);
        
        // 填充分类名称
        if (!page.getRecords().isEmpty()) {
            List<Long> categoryIds = page.getRecords().stream()
                .map(LearnCourse::getCategoryId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
            
            if (!categoryIds.isEmpty()) {
                Map<Long, String> categoryMap = categoryService.listByIds(categoryIds).stream()
                    .collect(Collectors.toMap(LearnCategory::getId, LearnCategory::getName));
                
                page.getRecords().forEach(course -> {
                    if (course.getCategoryId() != null) {
                        course.setCategoryName(categoryMap.get(course.getCategoryId()));
                    }
                });
            }
        }
        
        return Result.success(page);
    }

    @GetMapping("/list")
    public Result<?> list(@RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<LearnCourse> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(LearnCourse::getStatus, status);
        }
        wrapper.orderByDesc(LearnCourse::getCreateTime);
        return Result.success(courseService.list(wrapper));
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        LearnCourse course = courseService.getById(id);
        if (course != null && course.getCategoryId() != null) {
            LearnCategory category = categoryService.getById(course.getCategoryId());
            if (category != null) {
                course.setCategoryName(category.getName());
            }
        }
        return Result.success(course);
    }

    @GetMapping("/{id}/chapters")
    public Result<?> getChapters(@PathVariable Long id) {
        List<LearnChapter> chapters = chapterService.list(
            new LambdaQueryWrapper<LearnChapter>()
                .eq(LearnChapter::getCourseId, id)
                .orderByAsc(LearnChapter::getSortOrder)
        );
        return Result.success(chapters);
    }

    @PostMapping
    public Result<?> save(@RequestBody LearnCourse course) {
        course.setViewCount(0);
        course.setCreateTime(LocalDateTime.now());
        course.setUpdateTime(LocalDateTime.now());
        courseService.save(course);
        return Result.success(course.getId());
    }

    @PutMapping
    public Result<?> update(@RequestBody LearnCourse course) {
        course.setUpdateTime(LocalDateTime.now());
        courseService.updateById(course);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        // 删除关联章节
        chapterService.remove(
            new LambdaQueryWrapper<LearnChapter>().eq(LearnChapter::getCourseId, id)
        );
        courseService.removeById(id);
        return Result.success();
    }

    @DeleteMapping("/batch")
    public Result<?> batchDelete(@RequestBody List<Long> ids) {
        chapterService.remove(
            new LambdaQueryWrapper<LearnChapter>().in(LearnChapter::getCourseId, ids)
        );
        courseService.removeByIds(ids);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    public Result<?> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        LearnCourse course = new LearnCourse();
        course.setId(id);
        course.setStatus(status);
        course.setUpdateTime(LocalDateTime.now());
        courseService.updateById(course);
        return Result.success();
    }

    @PostMapping("/{id}/view")
    public Result<?> incrementView(@PathVariable Long id) {
        LearnCourse course = courseService.getById(id);
        if (course != null) {
            course.setViewCount(course.getViewCount() + 1);
            courseService.updateById(course);
        }
        return Result.success();
    }

    // 章节管理
    @PostMapping("/{courseId}/chapter")
    public Result<?> saveChapter(@PathVariable Long courseId, @RequestBody LearnChapter chapter) {
        chapter.setCourseId(courseId);
        chapter.setCreateTime(LocalDateTime.now());
        chapterService.save(chapter);
        return Result.success();
    }

    @PutMapping("/chapter")
    public Result<?> updateChapter(@RequestBody LearnChapter chapter) {
        chapterService.updateById(chapter);
        return Result.success();
    }

    @DeleteMapping("/chapter/{id}")
    public Result<?> deleteChapter(@PathVariable Long id) {
        chapterService.removeById(id);
        return Result.success();
    }
}
