package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.LearnCategory;
import com.hr.entity.LearnMaterial;
import com.hr.service.LearnCategoryService;
import com.hr.service.LearnMaterialService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/learn/material")
public class LearnMaterialController {

    @Autowired
    private LearnMaterialService materialService;
    
    @Autowired
    private LearnCategoryService categoryService;

    @GetMapping("/page")
    public Result<?> page(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String fileType,
            @RequestParam(required = false) Integer status) {
        
        LambdaQueryWrapper<LearnMaterial> wrapper = new LambdaQueryWrapper<>();
        if (title != null && !title.isEmpty()) {
            wrapper.like(LearnMaterial::getTitle, title);
        }
        if (categoryId != null) {
            wrapper.eq(LearnMaterial::getCategoryId, categoryId);
        }
        if (fileType != null && !fileType.isEmpty()) {
            wrapper.eq(LearnMaterial::getFileType, fileType);
        }
        if (status != null) {
            wrapper.eq(LearnMaterial::getStatus, status);
        }
        wrapper.orderByDesc(LearnMaterial::getCreateTime);
        
        Page<LearnMaterial> page = materialService.page(new Page<>(current, size), wrapper);
        
        // 填充分类名称
        if (!page.getRecords().isEmpty()) {
            List<Long> categoryIds = page.getRecords().stream()
                .map(LearnMaterial::getCategoryId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
            
            if (!categoryIds.isEmpty()) {
                Map<Long, String> categoryMap = categoryService.listByIds(categoryIds).stream()
                    .collect(Collectors.toMap(LearnCategory::getId, LearnCategory::getName));
                
                page.getRecords().forEach(material -> {
                    if (material.getCategoryId() != null) {
                        material.setCategoryName(categoryMap.get(material.getCategoryId()));
                    }
                });
            }
        }
        
        return Result.success(page);
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        LearnMaterial material = materialService.getById(id);
        if (material != null && material.getCategoryId() != null) {
            LearnCategory category = categoryService.getById(material.getCategoryId());
            if (category != null) {
                material.setCategoryName(category.getName());
            }
        }
        return Result.success(material);
    }

    @PostMapping
    public Result<?> save(@RequestBody LearnMaterial material) {
        material.setDownloadCount(0);
        material.setCreateTime(LocalDateTime.now());
        materialService.save(material);
        return Result.success(material.getId());
    }

    @PutMapping
    public Result<?> update(@RequestBody LearnMaterial material) {
        materialService.updateById(material);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        materialService.removeById(id);
        return Result.success();
    }

    @DeleteMapping("/batch")
    public Result<?> batchDelete(@RequestBody List<Long> ids) {
        materialService.removeByIds(ids);
        return Result.success();
    }

    @PostMapping("/{id}/download")
    public Result<?> incrementDownload(@PathVariable Long id) {
        LearnMaterial material = materialService.getById(id);
        if (material != null) {
            material.setDownloadCount(material.getDownloadCount() + 1);
            materialService.updateById(material);
        }
        return Result.success();
    }

    @PutMapping("/{id}/status")
    public Result<?> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        LearnMaterial material = new LearnMaterial();
        material.setId(id);
        material.setStatus(status);
        materialService.updateById(material);
        return Result.success();
    }
}
