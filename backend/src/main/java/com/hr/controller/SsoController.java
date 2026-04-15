package com.hr.controller;

import com.hr.common.Result;
import com.hr.service.SsoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * SSO单点登录控制器
 * 对接OA系统实现统一身份认证
 */
@RestController
@RequestMapping("/api/sso")
@RequiredArgsConstructor
public class SsoController {
    
    private final SsoService ssoService;
    
    /**
     * SSO登录（通过OA系统认证）
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> loginRequest) {
        String username = loginRequest.get("username");
        String password = loginRequest.get("password");
        
        Map<String, Object> result = ssoService.ssoLogin(username, password);
        if ((Boolean) result.get("success")) {
            return Result.success("登录成功", result);
        } else {
            return Result.error((String) result.get("message"));
        }
    }
    
    /**
     * 验证Token
     */
    @GetMapping("/validate")
    public Result<Map<String, Object>> validate(@RequestHeader("Authorization") String authorization) {
        String token = authorization;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            token = authorization.substring(7);
        }
        Map<String, Object> result = ssoService.validateToken(token);
        return Result.success(result);
    }
    
    /**
     * 退出登录
     */
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        String token = null;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            token = authorization.substring(7);
        }
        ssoService.ssoLogout(token);
        return Result.success("退出成功", null);
    }
    
    /**
     * 获取当前用户信息
     */
    @GetMapping("/user-info")
    public Result<Map<String, Object>> getUserInfo(@RequestHeader("Authorization") String authorization) {
        String token = authorization;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            token = authorization.substring(7);
        }
        Map<String, Object> result = ssoService.validateToken(token);
        if ((Boolean) result.getOrDefault("valid", false)) {
            return Result.success(result);
        } else {
            return Result.error("未登录或Token已过期");
        }
    }
    
    /**
     * 获取OA用户信息（代理OA的validate接口，解决跨域问题）
     */
    @GetMapping("/oa-user-info")
    public Result<Map<String, Object>> getOaUserInfo(
            @CookieValue(name = "sso_token", required = false) String cookieToken,
            @RequestParam(name = "token", required = false) String paramToken) {
        String token = paramToken != null ? paramToken : cookieToken;
        if (token == null || token.isEmpty()) {
            return Result.error("未检测到OA登录状态");
        }
        Map<String, Object> result = ssoService.validateToken(token);
        if ((Boolean) result.getOrDefault("valid", false)) {
            return Result.success(result);
        } else {
            return Result.error("OA登录已过期");
        }
    }
    
    /**
     * 自动SSO登录（通过OA系统Token）
     */
    @PostMapping("/auto-login")
    public Result<Map<String, Object>> autoLogin(
            @CookieValue(name = "sso_token", required = false) String cookieToken,
            @RequestBody(required = false) Map<String, String> body) {
        // 优先使用请求体中的token，其次使用cookie
        String token = null;
        if (body != null && body.containsKey("token")) {
            token = body.get("token");
        }
        if (token == null || token.isEmpty()) {
            token = cookieToken;
        }
        
        if (token == null || token.isEmpty()) {
            return Result.error("未检测到OA登录状态");
        }
        
        Map<String, Object> result = ssoService.autoLogin(token);
        if ((Boolean) result.get("success")) {
            return Result.success("自动登录成功", result);
        } else {
            return Result.error((String) result.get("message"));
        }
    }
}
