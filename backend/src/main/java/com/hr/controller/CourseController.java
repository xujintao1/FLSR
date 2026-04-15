package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.TrainCourse;
import com.hr.service.CourseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/train/course")
public class CourseController {

    @Autowired
    private CourseService courseService;

    @GetMapping("/page")
    public Result<?> getPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String courseName,
            @RequestParam(required = false) Long categoryId) {
        return Result.success(courseService.getPage(new Page<>(current, size), courseName, categoryId));
    }

    @GetMapping("/{id}")
    public Result<TrainCourse> getById(@PathVariable Long id) {
        TrainCourse course = courseService.getById(id);
        if (course != null) {
            course.setViewCount(course.getViewCount() + 1);
            courseService.updateById(course);
        }
        return Result.success(course);
    }

    @PostMapping
    public Result<?> create(@RequestBody TrainCourse course) {
        return courseService.save(course) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping
    public Result<?> update(@RequestBody TrainCourse course) {
        return courseService.updateById(course) ? Result.success() : Result.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        return courseService.removeById(id) ? Result.success() : Result.error("删除失败");
    }
}
