package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.TrainExamPaper;
import com.hr.service.ExamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/train/exam")
public class ExamController {

    @Autowired
    private ExamService examService;

    @GetMapping("/page")
    public Result<?> getPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String paperName) {
        return Result.success(examService.getPage(new Page<>(current, size), paperName));
    }

    @GetMapping("/{id}")
    public Result<TrainExamPaper> getById(@PathVariable Long id) {
        return Result.success(examService.getById(id));
    }

    @PostMapping
    public Result<?> create(@RequestBody TrainExamPaper paper) {
        return examService.save(paper) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping
    public Result<?> update(@RequestBody TrainExamPaper paper) {
        return examService.updateById(paper) ? Result.success() : Result.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        return examService.removeById(id) ? Result.success() : Result.error("删除失败");
    }
}
