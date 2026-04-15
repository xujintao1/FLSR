package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.hr.entity.HrOaConfig;
import com.hr.mapper.HrOaConfigMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * OA系统API客户端
 */
@Slf4j
@Service
public class OaApiClient {

    private final RestTemplate restTemplate;

    @Value("${oa.api.base-url:https://oa.ahzhongheng.com/api}")
    private String defaultOaApiUrl;
    
    @Autowired
    private HrOaConfigMapper oaConfigMapper;

    public OaApiClient() {
        this.restTemplate = new RestTemplate();
    }
    
    /**
     * 从数据库获取OA API URL
     */
    private String getOaApiUrl() {
        try {
            List<HrOaConfig> configs = oaConfigMapper.selectList(
                new QueryWrapper<HrOaConfig>().eq("status", 1)
            );
            if (!configs.isEmpty() && configs.get(0).getApiUrl() != null) {
                return configs.get(0).getApiUrl();
            }
        } catch (Exception e) {
            log.warn("获取OA配置失败，使用默认URL: {}", e.getMessage());
        }
        return defaultOaApiUrl;
    }

    /**
     * 向OA系统发起流程
     */
    public Map<String, Object> startProcess(
            Long hrInstanceId,
            String workflowType,
            String title,
            String employeeNo,
            String employeeName,
            String departmentName,
            Map<String, Object> formData,
            String callbackUrl) {

        String oaApiUrl = getOaApiUrl();
        log.info("调用OA API: {}", oaApiUrl);
        String url = oaApiUrl + "/open-api/process/start";

        Map<String, Object> request = new HashMap<>();
        request.put("externalInstanceId", hrInstanceId);
        request.put("workflowType", workflowType);
        request.put("title", title);
        request.put("employeeNo", employeeNo);
        request.put("employeeName", employeeName);
        request.put("departmentName", departmentName);
        request.put("formData", formData);
        request.put("callbackUrl", callbackUrl);
        request.put("sourceSystem", "FILE_SHARE");

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer code = (Integer) response.getBody().get("code");
                if (code != null && code == 200) {
                    log.info("OA流程创建成功: externalInstanceId={}", hrInstanceId);
                    return (Map<String, Object>) response.getBody().get("data");
                }
            }
            log.error("OA流程创建失败: {}", response.getBody());
            return null;
        } catch (Exception e) {
            log.error("调用OA系统API失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 查询流程状态
     */
    public Map<String, Object> getProcessStatus(Long hrInstanceId) {
        String url = getOaApiUrl() + "/open-api/process/status/" + hrInstanceId;

        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer code = (Integer) response.getBody().get("code");
                if (code != null && code == 200) {
                    return (Map<String, Object>) response.getBody().get("data");
                }
            }
            return null;
        } catch (Exception e) {
            log.error("查询OA流程状态失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 查询员工待审批任务
     */
    public List<Map<String, Object>> getPendingTasks(String employeeNo) {
        String url = getOaApiUrl() + "/open-api/process/pending/" + employeeNo;

        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer code = (Integer) response.getBody().get("code");
                if (code != null && code == 200) {
                    return (List<Map<String, Object>>) response.getBody().get("data");
                }
            }
            return null;
        } catch (Exception e) {
            log.error("查询OA待审批任务失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 健康检查
     */
    public boolean healthCheck() {
        String url = getOaApiUrl() + "/open-api/health";
        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.error("OA系统健康检查失败: {}", e.getMessage());
            return false;
        }
    }
    
    /**
     * 预览OA审批流程
     */
    public Map<String, Object> previewApprovalFlow(String processKey) {
        String url = getOaApiUrl() + "/open-api/process/preview/" + processKey;
        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer code = (Integer) response.getBody().get("code");
                if (code != null && code == 200) {
                    return (Map<String, Object>) response.getBody().get("data");
                }
            }
            return null;
        } catch (Exception e) {
            log.error("预览OA审批流程失败: {}", e.getMessage());
            return null;
        }
    }
    
    /**
     * 获取OA可用流程定义列表
     */
    public List<Map<String, Object>> getProcessDefinitions() {
        String url = getOaApiUrl() + "/open-api/process/definitions";
        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer code = (Integer) response.getBody().get("code");
                if (code != null && code == 200) {
                    return (List<Map<String, Object>>) response.getBody().get("data");
                }
            }
            return Collections.emptyList();
        } catch (Exception e) {
            log.error("获取OA流程定义失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * 获取OA流程的实际审批进度
     * 返回流程的所有任务节点及其审批状态
     * @param instanceId OA流程实例ID（UUID）或候选人ID
     * @param isExternal 是否为外部ID（候选人ID）
     */
    public Map<String, Object> getApprovalProgress(String instanceId, boolean isExternal) {
        String url = getOaApiUrl() + "/open-api/process/progress/" + instanceId + "?sourceSystem=FILE_SHARE";
        if (isExternal) {
            url += "&external=true";
        }
        try {
            log.info("获取OA审批进度: url={}", url);
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            log.info("OA审批进度响应: status={}, body={}", response.getStatusCode(), response.getBody());
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer code = (Integer) response.getBody().get("code");
                log.info("OA响应code={}", code);
                if (code != null && code == 200) {
                    return (Map<String, Object>) response.getBody().get("data");
                }
            }
            return null;
        } catch (Exception e) {
            log.error("获取OA审批进度失败: {}", e.getMessage());
            return null;
        }
    }
    
    /**
     * 获取OA流程的实际审批进度（默认通过OA实例ID查询）
     */
    public Map<String, Object> getApprovalProgress(String instanceId) {
        return getApprovalProgress(instanceId, false);
    }
    
    /**
     * 根据表单数据匹配审批流程
     */
    public Map<String, Object> matchApprovalFlow(String processKey, Map<String, Object> formData) {
        String url = getOaApiUrl() + "/open-api/process/match/" + processKey;
        log.info("[matchApprovalFlow] 调用OA匹配API: url={}, processKey={}", url, processKey);
        log.info("[matchApprovalFlow] formData中的staffType={}", formData.get("staffType"));
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(formData, headers);
            
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);
            log.info("[matchApprovalFlow] OA响应: status={}, body={}", response.getStatusCode(), response.getBody());
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer code = (Integer) response.getBody().get("code");
                if (code != null && code == 200) {
                    return (Map<String, Object>) response.getBody().get("data");
                }
            }
            return null;
        } catch (Exception e) {
            log.error("匹配OA审批流程失败: {}", e.getMessage());
            return null;
        }
    }
    
    /**
     * 获取OA部门树
     */
    public List<Map<String, Object>> getOaDeptTree() {
        String url = getOaApiUrl() + "/open-api/depts/tree";
        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer code = (Integer) response.getBody().get("code");
                if (code != null && code == 200) {
                    return (List<Map<String, Object>>) response.getBody().get("data");
                }
            }
            return Collections.emptyList();
        } catch (Exception e) {
            log.error("获取OA部门树失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * 获取OA所有用户
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getOaUsers() {
        String url = getOaApiUrl() + "/open-api/users/all";
        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer code = (Integer) response.getBody().get("code");
                if (code != null && code == 200) {
                    Object data = response.getBody().get("data");
                    List<Map<String, Object>> users = null;
                    // PageResult格式：data.records
                    if (data instanceof Map) {
                        Map<String, Object> pageResult = (Map<String, Object>) data;
                        if (pageResult.containsKey("records")) {
                            users = (List<Map<String, Object>>) pageResult.get("records");
                        }
                    }
                    // 直接返回List格式
                    if (users == null && data instanceof List) {
                        users = (List<Map<String, Object>>) data;
                    }
                    // 打印调试信息，查找 id=297 的用户
                    if (users != null && !users.isEmpty()) {
                        for (Map<String, Object> u : users) {
                            Object uid = u.get("id");
                            if (uid != null && "297".equals(uid.toString())) {
                                log.info("[OA用户] id=297: username={}, realName={}", u.get("username"), u.get("realName"));
                            }
                        }
                    }
                    return users != null ? users : Collections.emptyList();
                }
            }
            return Collections.emptyList();
        } catch (Exception e) {
            log.error("获取OA用户列表失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * 通过用户名查找 OA 用户 ID
     */
    public Long getOaUserIdByUsername(String username) {
        try {
            List<Map<String, Object>> users = getOaUsers();
            for (Map<String, Object> user : users) {
                if (username.equals(user.get("username"))) {
                    Object id = user.get("id");
                    if (id != null) {
                        return Long.valueOf(id.toString());
                    }
                }
            }
        } catch (Exception e) {
            log.error("查找OA用户ID失败: username={}, {}", username, e.getMessage());
        }
        return null;
    }

    /**
     * 通过用户名查找 OA 用户的部门ID
     */
    public Long getOaDeptIdByUsername(String username) {
        try {
            // 优先通过 by-username 接口获取
            Map<String, Object> userInfo = getOaUserByUsername(username);
            if (userInfo != null) {
                Object deptId = userInfo.get("departmentId");
                if (deptId == null) deptId = userInfo.get("deptId");
                if (deptId != null) {
                    log.info("[OA] 用户 {} 的OA部门ID: {}", username, deptId);
                    return Long.valueOf(deptId.toString());
                }
            }
            // 降级：遍历用户列表
            List<Map<String, Object>> users = getOaUsers();
            for (Map<String, Object> user : users) {
                if (username.equals(user.get("username"))) {
                    Object deptId = user.get("departmentId");
                    if (deptId == null) deptId = user.get("deptId");
                    if (deptId != null) {
                        log.info("[OA] 用户 {} 的OA部门ID(from list): {}", username, deptId);
                        return Long.valueOf(deptId.toString());
                    }
                }
            }
        } catch (Exception e) {
            log.error("查找OA用户部门ID失败: username={}, {}", username, e.getMessage());
        }
        return null;
    }

    /**
     * 获取OA指定部门下的用户
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getOaUsersByDept(Long deptId) {
        String url = getOaApiUrl() + "/open-api/users/by-dept/" + deptId;
        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer code = (Integer) response.getBody().get("code");
                if (code != null && code == 200) {
                    Object data = response.getBody().get("data");
                    if (data instanceof List) {
                        return (List<Map<String, Object>>) data;
                    }
                }
            }
            return Collections.emptyList();
        } catch (Exception e) {
            log.error("获取OA部门用户失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * 创建外部待办（推送到OA系统）
     */
    @SuppressWarnings("unchecked")
    public int createExternalTodo(String sourceId, String title, String content, String url, List<Map<String, Object>> users) {
        String apiUrl = getOaApiUrl() + "/open-api/todo/create";
        
        Map<String, Object> request = new HashMap<>();
        request.put("sourceSystem", "FILE_SHARE");
        request.put("sourceId", sourceId);
        request.put("title", title);
        request.put("content", content);
        request.put("url", url);
        request.put("users", users);
        
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);
            
            ResponseEntity<Map> response = restTemplate.postForEntity(apiUrl, entity, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer code = (Integer) response.getBody().get("code");
                if (code != null && code == 200) {
                    Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
                    if (data != null && data.get("created") != null) {
                        return ((Number) data.get("created")).intValue();
                    }
                }
            }
            return 0;
        } catch (Exception e) {
            log.error("创建外部待办失败: {}", e.getMessage());
            return 0;
        }
    }
    
    /**
     * 完成外部待办
     */
    public void completeExternalTodo(String sourceId, Long userId) {
        String apiUrl = getOaApiUrl() + "/open-api/todo/complete";
        
        Map<String, Object> request = new HashMap<>();
        request.put("sourceSystem", "FILE_SHARE");
        request.put("sourceId", sourceId);
        if (userId != null) {
            request.put("userId", userId);
        }
        
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);
            
            restTemplate.postForEntity(apiUrl, entity, Map.class);
        } catch (Exception e) {
            log.error("完成外部待办失败: {}", e.getMessage());
        }
    }
    
    /**
     * 获取用户待办列表（从 OA 系统获取 HR 相关的待办）
     * @param oaUserId OA 系统的用户ID
     * @param sourceSystem 来源系统，如 HR
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getTodoList(Long oaUserId, String sourceSystem) {
        // 调用 OA 的外部待办接口
        String apiUrl = getOaApiUrl() + "/open-api/todo/list/" + oaUserId;
        try {
            StringBuilder urlBuilder = new StringBuilder(apiUrl);
            urlBuilder.append("?status=0"); // 只获取未完成的待办
            if (sourceSystem != null && !sourceSystem.isEmpty()) {
                urlBuilder.append("&sourceSystem=").append(sourceSystem);
            }
            ResponseEntity<Map> response = restTemplate.getForEntity(urlBuilder.toString(), Map.class);
            Map<String, Object> body = response.getBody();
            if (body != null && body.get("data") != null) {
                return (List<Map<String, Object>>) body.get("data");
            }
        } catch (Exception e) {
            log.error("获取OA外部待办列表失败: {}", e.getMessage());
        }
        return Collections.emptyList();
    }
    
    /**
     * 根据用户名获取 OA 用户信息
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getOaUserByUsername(String username) {
        String apiUrl = getOaApiUrl() + "/open-api/users/by-username/" + username;
        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(apiUrl, Map.class);
            Map<String, Object> body = response.getBody();
            if (body != null && body.get("data") != null) {
                return (Map<String, Object>) body.get("data");
            }
        } catch (Exception e) {
            log.error("获取OA用户信息失败: {}", e.getMessage());
        }
        return null;
    }
    
    /**
     * 获取用户待办列表（默认获取 HR 系统的待办）
     */
    public List<Map<String, Object>> getTodoList(Long oaUserId) {
        return getTodoList(oaUserId, "HR");
    }
    
    /**
     * 获取指定流程的所有实例及表单数据
     * @param processKey 流程标识
     * @param status 状态筛选（可选）：0-进行中, 1-已完成
     * @return 流程实例列表，包含表单数据
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getProcessInstances(String processKey, Integer status) {
        StringBuilder urlBuilder = new StringBuilder(getOaApiUrl())
            .append("/open-api/process/instances/")
            .append(processKey);
        if (status != null) {
            urlBuilder.append("?status=").append(status);
        }
        
        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(urlBuilder.toString(), Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer code = (Integer) response.getBody().get("code");
                if (code != null && code == 200) {
                    Object data = response.getBody().get("data");
                    if (data instanceof List) {
                        return (List<Map<String, Object>>) data;
                    }
                }
            }
            return java.util.Collections.emptyList();
        } catch (Exception e) {
            log.error("获取OA流程实例列表失败: processKey={}, error={}", processKey, e.getMessage());
            return java.util.Collections.emptyList();
        }
    }
    
    /**
     * 批量发起OA流程（问卷模式）
     * @param processKey 流程标识
     * @param targetUsers 目标用户列表 [{id, name/realName}, ...]
     * @param formData 可选的表单数据
     * @return 创建的流程实例数量
     */
    @SuppressWarnings("unchecked")
    public int batchStartProcess(String processKey, List<Map<String, Object>> targetUsers, Map<String, Object> formData) {
        String url = getOaApiUrl() + "/open-api/process/batchStart";
        
        Map<String, Object> request = new HashMap<>();
        request.put("processKey", processKey);
        request.put("targetUsers", targetUsers);
        if (formData != null) {
            request.put("formData", formData);
        }
        
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);
            
            log.info("批量发起OA流程: processKey={}, targetUsers={}", processKey, targetUsers.size());
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer code = (Integer) response.getBody().get("code");
                if (code != null && code == 200) {
                    Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
                    if (data != null && data.get("count") != null) {
                        int count = ((Number) data.get("count")).intValue();
                        log.info("批量发起OA流程成功: 创建{}个待办", count);
                        return count;
                    }
                }
            }
            log.error("批量发起OA流程失败: {}", response.getBody());
            return 0;
        } catch (Exception e) {
            log.error("批量发起OA流程异常: {}", e.getMessage());
            return 0;
        }
    }
    
    /**
     * 获取流程定义的表单字段结构
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getProcessFormDefinition(String processKey) {
        String url = getOaApiUrl() + "/open-api/process/form-definition/" + processKey;
        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Integer code = (Integer) response.getBody().get("code");
                if (code != null && code == 200) {
                    return (Map<String, Object>) response.getBody().get("data");
                }
            }
            return null;
        } catch (Exception e) {
            log.error("获取OA流程表单定义失败: processKey={}, error={}", processKey, e.getMessage());
            return null;
        }
    }
}
