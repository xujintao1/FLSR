package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.SysUser;
import com.hr.service.OaApiClient;
import com.hr.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/system/user")
public class UserController {

    @Autowired
    private UserService userService;
    
    @Autowired
    private OaApiClient oaApiClient;
    
    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * 分页获取用户列表（从OA系统同步）
     */
    @GetMapping("/page")
    public Result<?> getPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Long deptId) {
        List<Map<String, Object>> oaUsers;
        
        // 根据部门筛选
        if (deptId != null) {
            oaUsers = oaApiClient.getOaUsersByDept(deptId);
        } else {
            oaUsers = oaApiClient.getOaUsers();
        }
        
        // 按用户名筛选
        if (username != null && !username.isEmpty()) {
            String keyword = username.toLowerCase();
            oaUsers = oaUsers.stream()
                .filter(u -> {
                    String uname = (String) u.get("username");
                    String realName = (String) u.get("realName");
                    return (uname != null && uname.toLowerCase().contains(keyword)) ||
                           (realName != null && realName.toLowerCase().contains(keyword));
                })
                .collect(java.util.stream.Collectors.toList());
        }
        
        // 获取本地用户状态映射
        List<SysUser> localUsers = userService.list();
        Map<String, Integer> localStatusMap = new HashMap<>();
        for (SysUser u : localUsers) {
            if (u.getUsername() != null) {
                localStatusMap.put(u.getUsername(), u.getStatus());
            }
        }
        
        // 合并本地status到OA数据（本地有记录则用本地status，否则默认1=启用）
        for (Map<String, Object> oaUser : oaUsers) {
            String uname = (String) oaUser.get("username");
            if (uname != null && localStatusMap.containsKey(uname)) {
                oaUser.put("status", localStatusMap.get(uname));
            } else {
                oaUser.put("status", 1);
            }
        }
        
        // 手动分页
        int total = oaUsers.size();
        int start = (current - 1) * size;
        int end = Math.min(start + size, total);
        List<Map<String, Object>> pageData = start < total ? oaUsers.subList(start, end) : new ArrayList<>();
        
        Map<String, Object> result = new HashMap<>();
        result.put("records", pageData);
        result.put("total", total);
        result.put("current", current);
        result.put("size", size);
        
        return Result.success(result);
    }

    /**
     * 获取所有用户列表（从OA系统同步）
     */
    @GetMapping("/list")
    public Result<?> list() {
        List<Map<String, Object>> oaUsers = oaApiClient.getOaUsers();
        return Result.success(oaUsers);
    }

    @GetMapping("/{id}")
    public Result<SysUser> getById(@PathVariable Long id) {
        return Result.success(userService.getById(id));
    }

    /**
     * 创建用户 - 数据同步自OA，HR系统不允许直接创建
     */
    @PostMapping
    public Result<?> create(@RequestBody SysUser user) {
        return Result.error("用户数据同步自OA系统，请在OA系统中管理用户");
    }
    
    /**
     * 批量创建用户 - 数据同步自OA，HR系统不允许直接创建
     */
    @PostMapping("/batch")
    public Result<?> batchCreate(@RequestBody List<SysUser> users) {
        return Result.error("用户数据同步自OA系统，请在OA系统中管理用户");
    }

    /**
     * 更新用户 - 数据同步自OA，HR系统不允许直接修改
     */
    @PutMapping
    public Result<?> update(@RequestBody SysUser user) {
        return Result.error("用户数据同步自OA系统，请在OA系统中管理用户");
    }
    
    /**
     * 更新用户状态（启用/禁用）
     * status: 1=启用, 0=禁用
     */
    @PutMapping("/status")
    public Result<?> updateStatus(@RequestBody Map<String, Object> params) {
        String username = (String) params.get("username");
        Integer status = params.get("status") != null ? Integer.valueOf(params.get("status").toString()) : null;
        String realName = (String) params.get("realName");
        String deptName = (String) params.get("deptName");
        
        if (username == null || username.isEmpty()) {
            return Result.error("用户名不能为空");
        }
        if (status == null || (status != 0 && status != 1)) {
            return Result.error("状态值无效，只能为0(禁用)或1(启用)");
        }
        
        SysUser localUser = userService.getByUsername(username);
        
        if (localUser == null) {
            // 本地不存在，创建用户记录
            localUser = new SysUser();
            localUser.setUsername(username);
            localUser.setRealName(realName);
            localUser.setDeptName(deptName);
            localUser.setPassword(passwordEncoder.encode("123456"));
            localUser.setStatus(status);
            localUser.setRoleId(DEFAULT_ROLE_ID);
            userService.save(localUser);
        } else {
            localUser.setStatus(status);
            userService.updateById(localUser);
        }
        
        log.info("[用户状态] 用户 {} 状态更新为: {}", username, status == 1 ? "启用" : "禁用");
        return Result.success(status == 1 ? "用户已启用" : "用户已禁用");
    }

    /**
     * 删除用户 - 数据同步自OA，HR系统不允许直接删除
     */
    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        return Result.error("用户数据同步自OA系统，请在OA系统中管理用户");
    }
    
    // 默认角色ID：行政专员
    private static final Long DEFAULT_ROLE_ID = 3L;
    
    /**
     * 获取所有用户的角色映射 {username: roleId}
     * 如果用户没有分配角色，默认返回行政专员角色
     */
    @GetMapping("/roles")
    public Result<?> getUserRoles() {
        // 获取所有OA用户
        List<Map<String, Object>> oaUsers = oaApiClient.getOaUsers();
        Map<String, Long> roleMap = new HashMap<>();
        
        // 获取本地用户角色映射
        List<SysUser> localUsers = userService.list();
        Map<String, Long> localRoleMap = new HashMap<>();
        for (SysUser user : localUsers) {
            if (user.getUsername() != null) {
                localRoleMap.put(user.getUsername(), user.getRoleId());
            }
        }
        
        // 为所有OA用户分配角色（本地有则用本地的，没有则用默认）
        for (Map<String, Object> oaUser : oaUsers) {
            String username = (String) oaUser.get("username");
            if (username != null) {
                Long roleId = localRoleMap.getOrDefault(username, DEFAULT_ROLE_ID);
                roleMap.put(username, roleId != null ? roleId : DEFAULT_ROLE_ID);
            }
        }
        
        return Result.success(roleMap);
    }
    
    /**
     * 为OA用户分配HR系统角色
     */
    @PostMapping("/assign-role")
    public Result<?> assignRole(@RequestBody Map<String, Object> params) {
        String username = (String) params.get("username");
        // 如果没有指定角色，默认使用行政专员角色
        Long roleId = params.get("roleId") != null ? Long.valueOf(params.get("roleId").toString()) : DEFAULT_ROLE_ID;
        String realName = (String) params.get("realName");
        String deptName = (String) params.get("deptName");
        
        if (username == null || username.isEmpty()) {
            return Result.error("用户名不能为空");
        }
        
        // 查找本地用户
        SysUser localUser = userService.getByUsername(username);
        
        if (localUser == null) {
            // 本地不存在，创建用户记录
            localUser = new SysUser();
            localUser.setUsername(username);
            localUser.setRealName(realName);
            localUser.setDeptName(deptName);
            localUser.setPassword(passwordEncoder.encode("123456"));
            localUser.setStatus(1);
            localUser.setRoleId(roleId);
            userService.save(localUser);
        } else {
            // 更新角色
            localUser.setRoleId(roleId);
            if (realName != null) localUser.setRealName(realName);
            if (deptName != null) localUser.setDeptName(deptName);
            userService.updateById(localUser);
        }
        
        return Result.success("角色分配成功");
    }
    
    /**
     * 获取OA部门树
     */
    @GetMapping("/oa/depts/tree")
    public Result<?> getOaDeptTree() {
        List<Map<String, Object>> deptTree = oaApiClient.getOaDeptTree();
        return Result.success(deptTree);
    }
    
    /**
     * 获取OA用户列表（授权时使用 OA 用户 ID）
     */
    @GetMapping("/oa/users")
    public Result<?> getOaUsers() {
        List<Map<String, Object>> users = oaApiClient.getOaUsers();
        return Result.success(users);
    }
    
    /**
     * 获取OA部门下的用户
     */
    @GetMapping("/oa/depts/{deptId}/users")
    public Result<?> getOaUsersByDept(@PathVariable Long deptId) {
        List<Map<String, Object>> users = oaApiClient.getOaUsersByDept(deptId);
        return Result.success(users);
    }
    
    /**
     * 预览OA用户同步（查看有哪些用户需要同步）
     */
    @GetMapping("/oa/preview")
    public Result<?> previewOaUsers() {
        List<Map<String, Object>> oaUsers = oaApiClient.getOaUsers();
        
        List<Map<String, Object>> toSync = new ArrayList<>();
        List<Map<String, Object>> existing = new ArrayList<>();
        
        for (Map<String, Object> oaUser : oaUsers) {
            String username = (String) oaUser.get("username");
            SysUser localUser = userService.getByUsername(username);
            
            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("username", username);
            userInfo.put("realName", oaUser.get("realName"));
            userInfo.put("deptName", oaUser.get("deptName"));
            userInfo.put("phone", oaUser.get("phone"));
            userInfo.put("email", oaUser.get("email"));
            
            if (localUser == null) {
                userInfo.put("status", "待同步");
                toSync.add(userInfo);
            } else {
                userInfo.put("status", "已存在");
                userInfo.put("localId", localUser.getId());
                existing.add(userInfo);
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("toSync", toSync);
        result.put("existing", existing);
        result.put("toSyncCount", toSync.size());
        result.put("existingCount", existing.size());
        
        return Result.success(result);
    }
    
    /**
     * 从OA同步用户（只新增不存在的用户）
     */
    @PostMapping("/oa/sync")
    public Result<?> syncFromOa() {
        List<Map<String, Object>> oaUsers = oaApiClient.getOaUsers();
        log.info("[用户同步] OA返回用户数量: {}", oaUsers.size());
        
        int syncCount = 0;
        int skipCount = 0;
        int updateIdCount = 0;
        List<String> syncedUsers = new ArrayList<>();
        
        for (Map<String, Object> oaUser : oaUsers) {
            String username = (String) oaUser.get("username");
            Object oaIdObj = oaUser.get("id");
            SysUser localUser = userService.getByUsername(username);
            
            if (localUser == null) {
                // 创建新用户
                SysUser newUser = new SysUser();
                newUser.setUsername(username);
                newUser.setRealName((String) oaUser.get("realName"));
                newUser.setPhone((String) oaUser.get("phone"));
                newUser.setEmail((String) oaUser.get("email"));
                newUser.setPassword(passwordEncoder.encode("123456")); // 默认密码
                newUser.setStatus(1);
                newUser.setRoleId(2L); // 默认普通用户角色
                // 保存 OA 用户 ID
                if (oaIdObj != null) {
                    newUser.setOaUserId(Long.valueOf(oaIdObj.toString()));
                }
                
                userService.save(newUser);
                syncCount++;
                syncedUsers.add(username);
                log.info("[用户同步] 新增用户: {} (OA ID: {})", username, oaIdObj);
            } else {
                // 更新已存在用户的 OA 用户 ID（无论是否为空都更新）
                if (oaIdObj != null) {
                    Long newOaId = Long.valueOf(oaIdObj.toString());
                    if (!newOaId.equals(localUser.getOaUserId())) {
                        log.info("[用户同步] 更新用户OA ID: {} 原: {} -> 新: {}", username, localUser.getOaUserId(), newOaId);
                        localUser.setOaUserId(newOaId);
                        userService.updateById(localUser);
                        updateIdCount++;
                    }
                }
                skipCount++;
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        String message = "同步完成，新增" + syncCount + "个用户，跳过" + skipCount + "个已存在用户";
        result.put("syncCount", syncCount);
        result.put("skipCount", skipCount);
        result.put("syncedUsers", syncedUsers);
        result.put("message", message);
        
        return Result.success(message, result);
    }
}
