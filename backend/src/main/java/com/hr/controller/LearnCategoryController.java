package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hr.common.Result;
import com.hr.entity.LearnCategory;
import com.hr.service.LearnCategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/learn/category")
public class LearnCategoryController {

    @Autowired
    private LearnCategoryService categoryService;

    @GetMapping("/list")
    public Result<?> list(@RequestParam(required = false) String name,
                          @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<LearnCategory> wrapper = new LambdaQueryWrapper<>();
        if (name != null && !name.isEmpty()) {
            wrapper.like(LearnCategory::getName, name);
        }
        if (status != null) {
            wrapper.eq(LearnCategory::getStatus, status);
        }
        wrapper.orderByAsc(LearnCategory::getSortOrder);
        return Result.success(categoryService.list(wrapper));
    }

    @GetMapping("/tree")
    public Result<?> tree() {
        List<LearnCategory> all = categoryService.list(
            new LambdaQueryWrapper<LearnCategory>()
                .eq(LearnCategory::getStatus, 1)
                .orderByAsc(LearnCategory::getSortOrder)
        );
        
        Map<Long, List<LearnCategory>> grouped = all.stream()
            .collect(Collectors.groupingBy(LearnCategory::getParentId));
        
        List<Map<String, Object>> tree = new ArrayList<>();
        List<LearnCategory> roots = grouped.getOrDefault(0L, new ArrayList<>());
        
        for (LearnCategory root : roots) {
            Map<String, Object> node = new java.util.HashMap<>();
            node.put("id", root.getId());
            node.put("label", root.getName());
            node.put("value", root.getId());
            
            List<LearnCategory> children = grouped.getOrDefault(root.getId(), new ArrayList<>());
            if (!children.isEmpty()) {
                List<Map<String, Object>> childNodes = new ArrayList<>();
                for (LearnCategory child : children) {
                    Map<String, Object> childNode = new java.util.HashMap<>();
                    childNode.put("id", child.getId());
                    childNode.put("label", child.getName());
                    childNode.put("value", child.getId());
                    childNodes.add(childNode);
                }
                node.put("children", childNodes);
            }
            tree.add(node);
        }
        return Result.success(tree);
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        return Result.success(categoryService.getById(id));
    }

    @PostMapping
    public Result<?> save(@RequestBody LearnCategory category) {
        category.setCreateTime(LocalDateTime.now());
        category.setUpdateTime(LocalDateTime.now());
        categoryService.save(category);
        return Result.success();
    }

    @PutMapping
    public Result<?> update(@RequestBody LearnCategory category) {
        category.setUpdateTime(LocalDateTime.now());
        categoryService.updateById(category);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        long count = categoryService.count(
            new LambdaQueryWrapper<LearnCategory>().eq(LearnCategory::getParentId, id)
        );
        if (count > 0) {
            return Result.error("存在子分类，无法删除");
        }
        categoryService.removeById(id);
        return Result.success();
    }
}
