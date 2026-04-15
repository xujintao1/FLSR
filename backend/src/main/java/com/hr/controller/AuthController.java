package com.hr.controller;

import com.hr.common.Result;
import com.hr.entity.SysMenu;
import com.hr.entity.SysUser;
import com.hr.security.JwtUtils;
import com.hr.service.PermissionService;
import com.hr.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private UserService userService;

    @Autowired
    private PermissionService permissionService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> loginRequest) {
        try {
            String username = loginRequest.get("username");
            String password = loginRequest.get("password");
            
            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            
            String token = jwtUtils.generateToken(username);
            SysUser user = userService.getByUsername(username);
            user.setPassword(null);
            
            // 获取用户权限列表
            Set<String> permissions = permissionService.getUserPermissions(username);
            
            Map<String, Object> data = new HashMap<>();
            data.put("token", token);
            data.put("user", user);
            data.put("permissions", permissions);
            
            return Result.success("登录成功", data);
        } catch (DisabledException e) {
            return Result.error("账号已被禁用，请联系管理员");
        } catch (Exception e) {
            return Result.error("用户名或密码错误");
        }
    }

    @GetMapping("/info")
    public Result<Map<String, Object>> getUserInfo() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        SysUser user = userService.getByUsername(auth.getName());
        user.setPassword(null);
        
        Set<String> permissions = permissionService.getUserPermissions(auth.getName());
        
        Map<String, Object> data = new HashMap<>();
        data.put("user", user);
        data.put("permissions", permissions);
        
        return Result.success(data);
    }
    
    /**
     * 获取当前登录用户信息
     */
    @GetMapping("/current")
    public Result<SysUser> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || "anonymousUser".equals(auth.getName())) {
            return Result.error(401, "未登录");
        }
        SysUser user = userService.getByUsername(auth.getName());
        if (user == null) {
            return Result.error(401, "用户不存在");
        }
        user.setPassword(null);
        return Result.success(user);
    }

    @GetMapping("/menus")
    public Result<List<SysMenu>> getMenus() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || "anonymousUser".equals(auth.getName())) {
            return Result.error(401, "未登录");
        }
        SysUser user = userService.getByUsername(auth.getName());
        if (user == null) {
            return Result.error(401, "用户不存在");
        }
        List<SysMenu> menus = permissionService.getUserMenuTree(user.getRoleId());
        return Result.success(menus);
    }

    @GetMapping("/permissions")
    public Result<Set<String>> getPermissions() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Set<String> permissions = permissionService.getUserPermissions(auth.getName());
        return Result.success(permissions);
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.success("退出成功", null);
    }

    /**
     * 初始化admin密码接口（仅用于初始化，生产环境请删除）
     */
    @GetMapping("/init-password")
    public Result<String> initPassword() {
        String rawPassword = "admin123";
        String encodedPassword = passwordEncoder.encode(rawPassword);
        
        // 更新admin密码
        SysUser admin = userService.getByUsername("admin");
        if (admin != null) {
            admin.setPassword(encodedPassword);
            userService.updateById(admin);
            return Result.success("admin密码已重置为: admin123", encodedPassword);
        }
        return Result.error("admin用户不存在");
    }
}
