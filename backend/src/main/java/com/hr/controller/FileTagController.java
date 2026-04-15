package com.hr.controller;

import com.hr.common.Result;
import com.hr.entity.FileTag;
import com.hr.entity.SysUser;
import com.hr.mapper.FileTagMapper;
import com.hr.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/tags")
public class FileTagController {

    @Autowired private FileTagMapper tagMapper;
    @Autowired private UserService userService;

    private SysUser currentUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userService.getByUsername(username);
    }

    @GetMapping
    public Result<List<FileTag>> list() {
        return Result.success(tagMapper.selectAll());
    }

    @PostMapping
    public Result<FileTag> create(@RequestBody FileTag tag) {
        try {
            SysUser user = currentUser();
            tag.setCreatorId(user.getId());
            tag.setUseCount(0);
            tag.setCreatedAt(LocalDateTime.now());
            tagMapper.insert(tag);
            return Result.success(tag);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody FileTag tag) {
        try {
            FileTag existing = tagMapper.selectById(id);
            if (existing == null) return Result.error("标签不存在");
            existing.setName(tag.getName());
            existing.setColor(tag.getColor());
            tagMapper.updateById(existing);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            tagMapper.deleteById(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
