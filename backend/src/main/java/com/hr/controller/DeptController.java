package com.hr.controller;

import com.hr.common.Result;
import com.hr.entity.SysDept;
import com.hr.service.DeptService;
import com.hr.service.OaApiClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/system/dept")
public class DeptController {

    @Autowired
    private DeptService deptService;
    
    @Autowired
    private OaApiClient oaApiClient;

    /**
     * 获取部门树（从OA系统同步）
     */
    @GetMapping("/tree")
    public Result<?> getTree() {
        List<Map<String, Object>> oaDeptTree = oaApiClient.getOaDeptTree();
        if (oaDeptTree != null && !oaDeptTree.isEmpty()) {
            return Result.success(oaDeptTree);
        }
        // OA获取失败时，使用本地数据
        return Result.success(deptService.getDeptTree());
    }

    /**
     * 获取部门列表（从OA系统同步）
     */
    @GetMapping("/list")
    public Result<?> getList() {
        List<Map<String, Object>> oaDeptTree = oaApiClient.getOaDeptTree();
        if (oaDeptTree != null && !oaDeptTree.isEmpty()) {
            // 将树结构扁平化为列表
            List<Map<String, Object>> flatList = new java.util.ArrayList<>();
            flattenDeptTree(oaDeptTree, flatList);
            return Result.success(flatList);
        }
        return Result.success(deptService.list());
    }
    
    /**
     * 递归扁平化部门树
     */
    @SuppressWarnings("unchecked")
    private void flattenDeptTree(List<Map<String, Object>> tree, List<Map<String, Object>> result) {
        for (Map<String, Object> node : tree) {
            result.add(node);
            Object children = node.get("children");
            if (children instanceof List) {
                flattenDeptTree((List<Map<String, Object>>) children, result);
            }
        }
    }

    @GetMapping("/{id}")
    public Result<SysDept> getById(@PathVariable Long id) {
        return Result.success(deptService.getById(id));
    }

    /**
     * 创建部门 - 数据同步自OA，HR系统不允许直接创建
     */
    @PostMapping
    public Result<?> create(@RequestBody SysDept dept) {
        return Result.error("部门数据同步自OA系统，请在OA系统中管理部门");
    }

    /**
     * 更新部门 - 数据同步自OA，HR系统不允许直接修改
     */
    @PutMapping
    public Result<?> update(@RequestBody SysDept dept) {
        return Result.error("部门数据同步自OA系统，请在OA系统中管理部门");
    }

    /**
     * 删除部门 - 数据同步自OA，HR系统不允许直接删除
     */
    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        return Result.error("部门数据同步自OA系统，请在OA系统中管理部门");
    }
}
