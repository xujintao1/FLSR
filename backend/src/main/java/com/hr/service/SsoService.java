package com.hr.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hr.entity.SysUser;
import com.hr.security.JwtUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * SSO单点登录服务
 * 与OA系统认证中心对接
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SsoService {
    
    private final ObjectMapper objectMapper;
    private final UserService userService;
    private final PermissionService permissionService;
    private final JwtUtils jwtUtils;
    private final OaApiClient oaApiClient;
    
    @Value("${oa.api.base-url:https://oa.ahzhongheng.com/api}")
    private String oaApiBaseUrl;
    
    /**
     * 通过OA系统进行SSO登录
     * 如果OA不可用，降级使用本地认证
     */
    public Map<String, Object> ssoLogin(String username, String password) {
        // 先尝试本地认证（降级方案）
        SysUser localUser = userService.getByUsername(username);
        if (localUser != null) {
            // 验证本地密码
            if (userService.checkPassword(username, password)) {
                // 检查用户是否被禁用
                if (localUser.getStatus() != null && localUser.getStatus() == 0) {
                    log.info("用户已被禁用，拒绝登录: {}", username);
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", false);
                    result.put("message", "账号已被禁用，请联系管理员");
                    return result;
                }
                
                log.info("使用本地认证登录: {}", username);
                
                // ★ 同步 oa_user_id、oa_dept_id 和 avatar（如果尚未同步）
                boolean needUpdate = false;
                Map<String, Object> oaUserInfo = oaApiClient.getOaUserByUsername(username);
                if (oaUserInfo != null) {
                    if (localUser.getOaUserId() == null) {
                        Object oaUserId = oaUserInfo.get("id");
                        if (oaUserId != null) {
                            log.info("[本地登录] 同步 oa_user_id: username={}, oaUserId={}", username, oaUserId);
                            localUser.setOaUserId(((Number) oaUserId).longValue());
                            needUpdate = true;
                        }
                    }
                    if (localUser.getOaDeptId() == null) {
                        Object deptId = oaUserInfo.get("departmentId");
                        if (deptId == null) deptId = oaUserInfo.get("deptId");
                        if (deptId != null) {
                            log.info("[本地登录] 同步 oa_dept_id: username={}, oaDeptId={}", username, deptId);
                            localUser.setOaDeptId(((Number) deptId).longValue());
                            needUpdate = true;
                        }
                    }
                    // 同步头像
                    Object avatar = oaUserInfo.get("avatar");
                    if (avatar != null && !avatar.toString().isEmpty()) {
                        String avatarStr = avatar.toString();
                        if (!avatarStr.equals(localUser.getAvatar())) {
                            log.info("[本地登录] 同步 avatar: username={}", username);
                            localUser.setAvatar(avatarStr);
                            needUpdate = true;
                        }
                    }
                }
                if (needUpdate) {
                    userService.updateById(localUser);
                }
                
                Set<String> permissions = permissionService.getUserPermissions(username);
                
                Map<String, Object> result = new HashMap<>();
                result.put("success", true);
                result.put("token", jwtUtils.generateToken(username));
                result.put("username", username);
                result.put("realName", localUser.getRealName());
                result.put("userId", localUser.getId());
                result.put("roleId", localUser.getRoleId());
                result.put("permissions", permissions);
                result.put("avatar", localUser.getAvatar());
                result.put("deptId", localUser.getDeptId());
                result.put("deptName", resolveUserDeptName(localUser));
                return result;
            }
        }
        
        // 尝试OA SSO登录
        try {
            RestTemplate restTemplate = new RestTemplate();
            
            String url = oaApiBaseUrl + "/open-api/sso/login";
            log.info("尝试OA SSO登录: {}", url);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            
            MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
            params.add("username", username);
            params.add("password", password);
            
            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(params, headers);
            
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
            JsonNode root = objectMapper.readTree(response.getBody());
            
            if (root.has("code") && root.get("code").asInt() == 200) {
                JsonNode data = root.get("data");
                String oaUsername = data.get("username").asText();
                String oaToken = data.get("token").asText();
                // OA 系统可能返回 userId 或 id
                Long oaUserId = null;
                if (data.has("userId")) {
                    oaUserId = data.get("userId").asLong();
                } else if (data.has("id")) {
                    oaUserId = data.get("id").asLong();
                }
                log.info("[SSO] 登录成功，用户: {}, OA用户ID: {}", oaUsername, oaUserId);
                
                // 检查用户是否在本地用户表中
                SysUser sysUser = userService.getByUsername(oaUsername);
                if (sysUser == null) {
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", false);
                    result.put("message", "无权限访问系统，请联系管理员添加用户权限");
                    return result;
                }
                
                // 同步 OA 用户 ID、OA 部门 ID 和头像
                boolean needUpdate = false;
                if (oaUserId != null && (sysUser.getOaUserId() == null || !sysUser.getOaUserId().equals(oaUserId))) {
                    sysUser.setOaUserId(oaUserId);
                    needUpdate = true;
                }
                Long oaDeptId = oaApiClient.getOaDeptIdByUsername(oaUsername);
                if (oaDeptId != null && (sysUser.getOaDeptId() == null || !sysUser.getOaDeptId().equals(oaDeptId))) {
                    log.info("[SSO] 同步 oa_dept_id: username={}, oaDeptId={}", oaUsername, oaDeptId);
                    sysUser.setOaDeptId(oaDeptId);
                    needUpdate = true;
                }
                // 同步头像
                if (data.has("avatar") && !data.get("avatar").isNull()) {
                    String oaAvatar = data.get("avatar").asText();
                    if (!oaAvatar.isEmpty() && !oaAvatar.equals(sysUser.getAvatar())) {
                        log.info("[SSO] 同步 avatar: username={}", oaUsername);
                        sysUser.setAvatar(oaAvatar);
                        needUpdate = true;
                    }
                }
                if (needUpdate) {
                    userService.updateById(sysUser);
                }
                
                // 检查用户状态是否启用
                if (sysUser.getStatus() != null && sysUser.getStatus() != 1) {
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", false);
                    result.put("message", "用户已被禁用，请联系管理员");
                    return result;
                }
                
                // 获取用户权限
                Set<String> permissions = permissionService.getUserPermissions(oaUsername);
                
                // 生成HR系统自己的JWT Token（OA token无法被HR的JWT过滤器验证）
                String hrToken = jwtUtils.generateToken(oaUsername);
                
                Map<String, Object> result = new HashMap<>();
                result.put("success", true);
                result.put("token", hrToken);
                result.put("username", oaUsername);
                result.put("realName", data.has("realName") ? data.get("realName").asText() : sysUser.getRealName());
                result.put("userId", sysUser.getId());
                result.put("roleId", sysUser.getRoleId());
                result.put("permissions", permissions);
                // 头像：优先OA返回，其次本地用户表
                String avatar = data.has("avatar") ? data.get("avatar").asText() : sysUser.getAvatar();
                result.put("avatar", avatar);
                result.put("deptId", sysUser.getDeptId());
                result.put("deptName", resolveUserDeptName(sysUser));
                return result;
            } else {
                Map<String, Object> result = new HashMap<>();
                result.put("success", false);
                result.put("message", root.has("message") ? root.get("message").asText() : "登录失败");
                return result;
            }
        } catch (Exception e) {
            log.error("SSO登录失败", e);
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "SSO服务不可用: " + e.getMessage());
            return result;
        }
    }
    
    /**
     * 验证Token有效性
     */
    public Map<String, Object> validateToken(String token) {
        try {
            RestTemplate restTemplate = new RestTemplate();
            
            String url = oaApiBaseUrl + "/open-api/sso/validate";
            log.info("[SSO] 验证Token，调用URL: {}", url);
            log.info("[SSO] Token前20字符: {}", token.substring(0, Math.min(20, token.length())));
            
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + token);
            
            HttpEntity<Void> request = new HttpEntity<>(headers);
            
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, request, String.class);
            log.info("[SSO] OA响应: {}", response.getBody());
            JsonNode root = objectMapper.readTree(response.getBody());
            
            if (root.has("code") && root.get("code").asInt() == 200) {
                JsonNode data = root.get("data");
                Map<String, Object> result = new HashMap<>();
                result.put("valid", data.has("valid") && data.get("valid").asBoolean());
                if (result.get("valid").equals(true)) {
                    // OA 系统可能返回 userId 或 id
                    Long userId = null;
                    if (data.has("userId")) {
                        userId = data.get("userId").asLong();
                    } else if (data.has("id")) {
                        userId = data.get("id").asLong();
                    }
                    result.put("userId", userId);
                    result.put("username", data.get("username").asText());
                    result.put("realName", data.has("realName") ? data.get("realName").asText() : "");
                    result.put("avatar", data.has("avatar") && !data.get("avatar").isNull() ? data.get("avatar").asText() : null);
                    log.info("[SSO] Token验证成功，用户: {}, OA用户ID: {}", result.get("username"), userId);
                }
                log.info("[SSO] 验证结果: valid={}", result.get("valid"));
                return result;
            } else {
                log.warn("[SSO] OA返回非200: code={}", root.has("code") ? root.get("code").asInt() : "null");
                Map<String, Object> result = new HashMap<>();
                result.put("valid", false);
                return result;
            }
        } catch (Exception e) {
            log.error("[SSO] Token验证异常: {}", e.getMessage(), e);
            Map<String, Object> result = new HashMap<>();
            result.put("valid", false);
            result.put("error", e.getMessage());
            return result;
        }
    }
    
    /**
     * 自动SSO登录（通过OA的Token验证）
     */
    public Map<String, Object> autoLogin(String oaToken) {
        try {
            // 1. 验证OA Token
            Map<String, Object> validateResult = validateToken(oaToken);
            if (!(Boolean) validateResult.getOrDefault("valid", false)) {
                Map<String, Object> result = new HashMap<>();
                result.put("success", false);
                result.put("message", "OA登录已过期，请重新登录");
                return result;
            }
            
            String username = (String) validateResult.get("username");
            Object userIdObj = validateResult.get("userId");
            Long oaUserId = userIdObj != null ? ((Number) userIdObj).longValue() : null;
            log.info("[SSO autoLogin] 用户: {}, OA返回userId: {}", username, oaUserId);
            
            // 2. 检查用户是否在本地用户表中
            SysUser sysUser = userService.getByUsername(username);
            if (sysUser == null) {
                Map<String, Object> result = new HashMap<>();
                result.put("success", false);
                result.put("message", "无权限访问系统，请联系管理员添加用户权限");
                return result;
            }
            
            // 如果 validateToken 没有返回 userId，主动从 OA 用户列表查找
            if (oaUserId == null) {
                oaUserId = oaApiClient.getOaUserIdByUsername(username);
                log.info("[SSO autoLogin] 从OA用户列表查找: username={}, oaUserId={}", username, oaUserId);
            }
            
            // 同步 OA 用户 ID、OA 部门 ID 和头像
            boolean needUpdate = false;
            if (oaUserId != null && (sysUser.getOaUserId() == null || !sysUser.getOaUserId().equals(oaUserId))) {
                log.info("[SSO autoLogin] 更新oaUserId: {} -> {}", sysUser.getOaUserId(), oaUserId);
                sysUser.setOaUserId(oaUserId);
                needUpdate = true;
            }
            Long oaDeptId = oaApiClient.getOaDeptIdByUsername(username);
            if (oaDeptId != null && (sysUser.getOaDeptId() == null || !sysUser.getOaDeptId().equals(oaDeptId))) {
                log.info("[SSO autoLogin] 更新oaDeptId: {} -> {}", sysUser.getOaDeptId(), oaDeptId);
                sysUser.setOaDeptId(oaDeptId);
                needUpdate = true;
            }
            // 同步头像
            Object avatarObj = validateResult.get("avatar");
            if (avatarObj != null) {
                String oaAvatar = avatarObj.toString();
                if (!oaAvatar.isEmpty() && !oaAvatar.equals(sysUser.getAvatar())) {
                    log.info("[SSO autoLogin] 同步 avatar: username={}", username);
                    sysUser.setAvatar(oaAvatar);
                    needUpdate = true;
                }
            }
            if (needUpdate) {
                userService.updateById(sysUser);
            }
            
            // 3. 检查用户状态
            if (sysUser.getStatus() != null && sysUser.getStatus() != 1) {
                Map<String, Object> result = new HashMap<>();
                result.put("success", false);
                result.put("message", "用户已被禁用，请联系管理员");
                return result;
            }
            
            // 获取用户权限
            Set<String> permissions = permissionService.getUserPermissions(username);
            
            // 4. 生成HR系统自己的JWT Token（不能直接使用OA的Token，因为HR的JWT过滤器无法验证）
            String hrToken = jwtUtils.generateToken(username);
            
            // 5. 返回成功结果
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("token", hrToken);
            result.put("username", username);
            result.put("realName", validateResult.getOrDefault("realName", sysUser.getRealName()));
            result.put("avatar", validateResult.get("avatar"));  // 同步OA头像
            result.put("userId", sysUser.getId());
            result.put("roleId", sysUser.getRoleId());
            result.put("permissions", permissions);
            result.put("deptId", sysUser.getDeptId());
            result.put("deptName", resolveUserDeptName(sysUser));
            return result;
        } catch (Exception e) {
            log.error("自动SSO登录失败", e);
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "自动登录失败: " + e.getMessage());
            return result;
        }
    }
    
    /**
     * 解析用户部门名称：优先通过OA部门树查找，降级用本地deptName
     */
    @SuppressWarnings("unchecked")
    private String resolveUserDeptName(SysUser user) {
        Long oaDeptId = user.getOaDeptId();
        if (oaDeptId != null) {
            try {
                List<Map<String, Object>> deptTree = oaApiClient.getOaDeptTree();
                String found = findDeptNameInTree(deptTree, oaDeptId);
                if (found != null && !found.isEmpty()) return found;
            } catch (Exception e) {
                log.warn("[resolveUserDeptName] OA dept tree failed: {}", e.getMessage());
            }
        }
        return user.getDeptName();
    }

    @SuppressWarnings("unchecked")
    private String findDeptNameInTree(List<Map<String, Object>> nodes, Long targetId) {
        if (nodes == null) return null;
        for (Map<String, Object> node : nodes) {
            Object idObj = node.get("id");
            Long nodeId = idObj != null ? ((Number) idObj).longValue() : null;
            if (targetId.equals(nodeId)) {
                Object name = node.get("name");
                if (name == null) name = node.get("deptName");
                return name != null ? name.toString() : null;
            }
            Object children = node.get("children");
            if (children instanceof List) {
                String found = findDeptNameInTree((List<Map<String, Object>>) children, targetId);
                if (found != null) return found;
            }
        }
        return null;
    }

    /**
     * SSO退出登录
     */
    public void ssoLogout(String token) {
        try {
            RestTemplate restTemplate = new RestTemplate();
            
            String url = oaApiBaseUrl + "/open-api/sso/logout";
            
            HttpHeaders headers = new HttpHeaders();
            if (token != null) {
                headers.set("Authorization", "Bearer " + token);
            }
            
            HttpEntity<Void> request = new HttpEntity<>(headers);
            restTemplate.postForEntity(url, request, String.class);
        } catch (Exception e) {
            log.warn("SSO退出登录失败", e);
        }
    }
}
