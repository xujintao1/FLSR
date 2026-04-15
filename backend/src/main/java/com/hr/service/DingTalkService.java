package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hr.entity.*;
import com.hr.mapper.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 钉钉宜搭审批流对接服务
 */
@Service
public class DingTalkService {

    private static final Logger log = LoggerFactory.getLogger(DingTalkService.class);

    @Autowired
    private HrOaConfigMapper configMapper;
    
    @Autowired
    private HrDingtalkWorkflowMappingMapper mappingMapper;
    
    @Autowired
    private HrDingtalkInstanceMapper instanceMapper;
    
    @Autowired
    private HrDingtalkApprovalRecordMapper approvalRecordMapper;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    // AccessToken缓存
    private final Map<String, TokenInfo> tokenCache = new ConcurrentHashMap<>();

    private static class TokenInfo {
        String accessToken;
        LocalDateTime expireTime;
    }

    /**
     * 获取钉钉配置
     */
    public HrOaConfig getDingTalkConfig() {
        return configMapper.selectOne(new LambdaQueryWrapper<HrOaConfig>()
                .eq(HrOaConfig::getOaCode, "DINGTALK")
                .eq(HrOaConfig::getStatus, 1));
    }

    /**
     * 获取AccessToken
     */
    public String getAccessToken() {
        HrOaConfig config = getDingTalkConfig();
        if (config == null) {
            throw new RuntimeException("未配置钉钉OA");
        }

        // 检查缓存
        TokenInfo cached = tokenCache.get("DINGTALK");
        if (cached != null && cached.expireTime.isAfter(LocalDateTime.now())) {
            return cached.accessToken;
        }

        // 获取新Token
        String url = "https://oapi.dingtalk.com/gettoken?appkey=" + config.getApiKey() 
                   + "&appsecret=" + config.getApiSecret();
        try {
            String response = restTemplate.getForObject(url, String.class);
            JsonNode json = objectMapper.readTree(response);
            
            if (json.has("access_token")) {
                String token = json.get("access_token").asText();
                int expiresIn = json.has("expires_in") ? json.get("expires_in").asInt() : 7200;
                
                TokenInfo info = new TokenInfo();
                info.accessToken = token;
                info.expireTime = LocalDateTime.now().plusSeconds(expiresIn - 300); // 提前5分钟过期
                tokenCache.put("DINGTALK", info);
                
                return token;
            } else {
                throw new RuntimeException("获取AccessToken失败: " + response);
            }
        } catch (Exception e) {
            log.error("获取钉钉AccessToken失败", e);
            throw new RuntimeException("获取钉钉AccessToken失败: " + e.getMessage());
        }
    }

    /**
     * 获取宜搭审批流程模板列表
     */
    public List<Map<String, Object>> getYidaProcessTemplates(String appType) {
        try {
            String accessToken = getAccessToken();
            HrOaConfig config = getDingTalkConfig();
            
            // 宜搭获取表单列表接口
            String url = "https://api.dingtalk.com/v1.0/yida/forms/formInfos/" + appType;
            
            HttpHeaders headers = new HttpHeaders();
            headers.set("x-acs-dingtalk-access-token", accessToken);
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<String> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            
            JsonNode json = objectMapper.readTree(response.getBody());
            List<Map<String, Object>> result = new ArrayList<>();
            
            if (json.has("result") && json.get("result").isArray()) {
                for (JsonNode form : json.get("result")) {
                    Map<String, Object> item = new HashMap<>();
                    item.put("formUuid", form.has("formUuid") ? form.get("formUuid").asText() : "");
                    item.put("formName", form.has("title") ? form.get("title").asText() : "");
                    item.put("formType", form.has("formType") ? form.get("formType").asText() : "");
                    result.add(item);
                }
            }
            return result;
        } catch (Exception e) {
            log.error("获取宜搭表单列表失败", e);
            throw new RuntimeException("获取宜搭表单列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取宜搭流程实例的审批流程节点
     */
    public Map<String, Object> getYidaProcessFlow(String processInstanceId) {
        try {
            String accessToken = getAccessToken();
            
            // 获取流程实例详情
            String url = "https://api.dingtalk.com/v1.0/yida/processes/instances/" + processInstanceId;
            
            HttpHeaders headers = new HttpHeaders();
            headers.set("x-acs-dingtalk-access-token", accessToken);
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<String> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            
            JsonNode json = objectMapper.readTree(response.getBody());
            Map<String, Object> result = new HashMap<>();
            
            if (json.has("result")) {
                JsonNode instance = json.get("result");
                result.put("processInstanceId", processInstanceId);
                result.put("title", instance.has("title") ? instance.get("title").asText() : "");
                result.put("status", instance.has("status") ? instance.get("status").asText() : "");
                result.put("createTime", instance.has("createTime") ? instance.get("createTime").asText() : "");
                result.put("finishTime", instance.has("finishTime") ? instance.get("finishTime").asText() : "");
                
                // 获取审批任务列表（审批节点）
                if (instance.has("actionExecutorInfos")) {
                    List<Map<String, Object>> nodes = new ArrayList<>();
                    for (JsonNode task : instance.get("actionExecutorInfos")) {
                        Map<String, Object> node = new HashMap<>();
                        node.put("taskId", task.has("taskId") ? task.get("taskId").asText() : "");
                        node.put("activityName", task.has("activityName") ? task.get("activityName").asText() : "");
                        node.put("executorName", task.has("executorName") ? task.get("executorName").asText() : "");
                        node.put("executorUserId", task.has("executorUserId") ? task.get("executorUserId").asText() : "");
                        node.put("status", task.has("status") ? task.get("status").asText() : "");
                        node.put("finishTime", task.has("finishTime") ? task.get("finishTime").asText() : "");
                        node.put("remark", task.has("remark") ? task.get("remark").asText() : "");
                        nodes.add(node);
                    }
                    result.put("approvalNodes", nodes);
                }
            }
            return result;
        } catch (Exception e) {
            log.error("获取宜搭流程实例详情失败", e);
            throw new RuntimeException("获取宜搭流程实例详情失败: " + e.getMessage());
        }
    }

    /**
     * 获取钉钉审批流程定义（流程模板的审批节点配置）
     */
    public Map<String, Object> getProcessScheme(String processCode) {
        try {
            String accessToken = getAccessToken();
            
            String url = "https://oapi.dingtalk.com/topapi/process/get?access_token=" + accessToken;
            
            Map<String, String> body = new HashMap<>();
            body.put("process_code", processCode);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<Map<String, String>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
            
            JsonNode json = objectMapper.readTree(response.getBody());
            Map<String, Object> result = new HashMap<>();
            
            if (json.has("result")) {
                JsonNode scheme = json.get("result");
                result.put("processCode", processCode);
                result.put("name", scheme.has("name") ? scheme.get("name").asText() : "");
                result.put("description", scheme.has("description") ? scheme.get("description").asText() : "");
                
                // 解析审批节点
                if (scheme.has("scheme_content")) {
                    String schemeContent = scheme.get("scheme_content").asText();
                    JsonNode schemeJson = objectMapper.readTree(schemeContent);
                    
                    if (schemeJson.has("schemeContent") && schemeJson.get("schemeContent").has("activityList")) {
                        List<Map<String, Object>> activities = new ArrayList<>();
                        for (JsonNode activity : schemeJson.get("schemeContent").get("activityList")) {
                            Map<String, Object> act = new HashMap<>();
                            act.put("activityId", activity.has("activityId") ? activity.get("activityId").asText() : "");
                            act.put("activityName", activity.has("activityName") ? activity.get("activityName").asText() : "");
                            act.put("activityType", activity.has("activityType") ? activity.get("activityType").asText() : "");
                            activities.add(act);
                        }
                        result.put("activityList", activities);
                    }
                }
            }
            return result;
        } catch (Exception e) {
            log.error("获取钉钉审批流程定义失败", e);
            throw new RuntimeException("获取钉钉审批流程定义失败: " + e.getMessage());
        }
    }

    /**
     * 获取钉钉审批实例详情（包含审批流程）
     */
    public Map<String, Object> getProcessInstance(String processInstanceId) {
        try {
            String accessToken = getAccessToken();
            
            String url = "https://oapi.dingtalk.com/topapi/processinstance/get?access_token=" + accessToken;
            
            Map<String, String> body = new HashMap<>();
            body.put("process_instance_id", processInstanceId);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<Map<String, String>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
            
            JsonNode json = objectMapper.readTree(response.getBody());
            Map<String, Object> result = new HashMap<>();
            
            if (json.has("process_instance")) {
                JsonNode instance = json.get("process_instance");
                result.put("processInstanceId", processInstanceId);
                result.put("title", instance.has("title") ? instance.get("title").asText() : "");
                result.put("status", instance.has("status") ? instance.get("status").asText() : "");
                result.put("result", instance.has("result") ? instance.get("result").asText() : "");
                result.put("createTime", instance.has("create_time") ? instance.get("create_time").asText() : "");
                result.put("finishTime", instance.has("finish_time") ? instance.get("finish_time").asText() : "");
                result.put("originatorUserId", instance.has("originator_userid") ? instance.get("originator_userid").asText() : "");
                result.put("originatorName", instance.has("originator_dept_name") ? instance.get("originator_dept_name").asText() : "");
                
                // 获取操作记录（审批流程）
                if (instance.has("operation_records")) {
                    List<Map<String, Object>> records = new ArrayList<>();
                    for (JsonNode record : instance.get("operation_records")) {
                        Map<String, Object> rec = new HashMap<>();
                        rec.put("userId", record.has("userid") ? record.get("userid").asText() : "");
                        rec.put("date", record.has("date") ? record.get("date").asText() : "");
                        rec.put("operationType", record.has("operation_type") ? record.get("operation_type").asText() : "");
                        rec.put("operationResult", record.has("operation_result") ? record.get("operation_result").asText() : "");
                        rec.put("remark", record.has("remark") ? record.get("remark").asText() : "");
                        records.add(rec);
                    }
                    result.put("operationRecords", records);
                }
                
                // 获取任务列表
                if (instance.has("tasks")) {
                    List<Map<String, Object>> tasks = new ArrayList<>();
                    for (JsonNode task : instance.get("tasks")) {
                        Map<String, Object> t = new HashMap<>();
                        t.put("taskId", task.has("taskid") ? task.get("taskid").asText() : "");
                        t.put("userId", task.has("userid") ? task.get("userid").asText() : "");
                        t.put("taskStatus", task.has("task_status") ? task.get("task_status").asText() : "");
                        t.put("taskResult", task.has("task_result") ? task.get("task_result").asText() : "");
                        t.put("createTime", task.has("create_time") ? task.get("create_time").asText() : "");
                        t.put("finishTime", task.has("finish_time") ? task.get("finish_time").asText() : "");
                        t.put("activityId", task.has("activity_id") ? task.get("activity_id").asText() : "");
                        tasks.add(t);
                    }
                    result.put("tasks", tasks);
                }
            }
            return result;
        } catch (Exception e) {
            log.error("获取钉钉审批实例详情失败", e);
            throw new RuntimeException("获取钉钉审批实例详情失败: " + e.getMessage());
        }
    }

    /**
     * 根据业务类型和条件获取匹配的审批流程映射
     */
    public HrDingtalkWorkflowMapping getMatchingMapping(String businessType, Map<String, Object> businessData) {
        List<HrDingtalkWorkflowMapping> mappings = mappingMapper.selectList(
                new LambdaQueryWrapper<HrDingtalkWorkflowMapping>()
                        .eq(HrDingtalkWorkflowMapping::getBusinessType, businessType)
                        .eq(HrDingtalkWorkflowMapping::getStatus, 1)
                        .orderByDesc(HrDingtalkWorkflowMapping::getPriority));
        
        for (HrDingtalkWorkflowMapping mapping : mappings) {
            if (matchConditions(mapping.getConditionRules(), businessData)) {
                return mapping;
            }
        }
        return null;
    }
    
    /**
     * 条件匹配逻辑
     */
    private boolean matchConditions(String conditionRules, Map<String, Object> businessData) {
        if (conditionRules == null || conditionRules.isEmpty() || "[]".equals(conditionRules)) {
            return true; // 无条件，默认匹配
        }
        try {
            List<Map<String, String>> rules = objectMapper.readValue(conditionRules, 
                    new TypeReference<List<Map<String, String>>>() {});
            for (Map<String, String> rule : rules) {
                String field = rule.get("field");
                String operator = rule.get("operator");
                String value = rule.get("value");
                Object actualValue = businessData.get(field);
                
                if (!matchRule(operator, String.valueOf(actualValue), value)) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            log.error("解析条件规则失败", e);
            return false;
        }
    }
    
    private boolean matchRule(String operator, String actual, String expected) {
        if (actual == null) return false;
        switch (operator) {
            case "eq": return actual.equals(expected);
            case "ne": return !actual.equals(expected);
            case "contains": return actual.contains(expected);
            case "in": return Arrays.asList(expected.split(",")).contains(actual);
            default: return false;
        }
    }
    
    /**
     * 获取审批流程的节点信息（用于前端显示）
     */
    public Map<String, Object> getWorkflowNodesPreview(String businessType, Map<String, Object> businessData) {
        HrDingtalkWorkflowMapping mapping = getMatchingMapping(businessType, businessData);
        Map<String, Object> result = new HashMap<>();
        
        if (mapping == null) {
            result.put("matched", false);
            result.put("message", "未找到匹配的审批流程配置");
            return result;
        }
        
        result.put("matched", true);
        result.put("mappingId", mapping.getId());
        result.put("mappingName", mapping.getMappingName());
        result.put("processCode", mapping.getDingtalkProcessCode());
        
        // 尝试获取钉钉流程定义的节点
        try {
            Map<String, Object> scheme = getProcessScheme(mapping.getDingtalkProcessCode());
            result.put("processScheme", scheme);
        } catch (Exception e) {
            log.warn("获取钉钉流程定义失败: {}", e.getMessage());
            result.put("processScheme", null);
        }
        
        return result;
    }
    
    /**
     * 发起钉钉审批流程
     */
    @Transactional
    public HrDingtalkInstance startApprovalProcess(String businessType, Long businessId, 
            String applicantUserId, String applicantName, String title, Map<String, Object> formData) {
        
        // 1. 获取匹配的审批流程
        HrDingtalkWorkflowMapping mapping = getMatchingMapping(businessType, formData);
        if (mapping == null) {
            throw new RuntimeException("未找到匹配的审批流程配置");
        }
        
        // 2. 创建本地实例记录
        HrDingtalkInstance instance = new HrDingtalkInstance();
        instance.setBusinessType(businessType);
        instance.setBusinessId(businessId);
        instance.setDingtalkProcessCode(mapping.getDingtalkProcessCode());
        instance.setApplicantUserId(applicantUserId);
        instance.setApplicantName(applicantName);
        instance.setTitle(title);
        instance.setStatus("pending");
        instance.setSyncStatus("pending");
        
        try {
            instance.setFormData(objectMapper.writeValueAsString(formData));
        } catch (Exception e) {
            log.error("序列化表单数据失败", e);
        }
        
        instanceMapper.insert(instance);
        
        // 3. 构建钉钉表单数据
        List<Map<String, Object>> formComponentValues = buildFormComponentValues(mapping.getFieldMapping(), formData);
        
        // 4. 调用钉钉API发起审批
        try {
            String processInstanceId = createDingtalkProcessInstance(
                    mapping.getDingtalkProcessCode(), applicantUserId, formComponentValues);
            
            instance.setDingtalkProcessInstanceId(processInstanceId);
            instance.setStatus("running");
            instance.setSyncStatus("synced");
            instance.setSyncMessage("发起成功");
        } catch (Exception e) {
            log.error("发起钉钉审批失败", e);
            instance.setSyncStatus("failed");
            instance.setSyncMessage("发起失败: " + e.getMessage());
        }
        
        instanceMapper.updateById(instance);
        return instance;
    }
    
    /**
     * 构建钉钉表单组件值
     */
    private List<Map<String, Object>> buildFormComponentValues(String fieldMappingJson, Map<String, Object> formData) {
        List<Map<String, Object>> components = new ArrayList<>();
        
        if (fieldMappingJson == null || fieldMappingJson.isEmpty()) {
            return components;
        }
        
        try {
            Map<String, String> fieldMapping = objectMapper.readValue(fieldMappingJson, 
                    new TypeReference<Map<String, String>>() {});
            
            for (Map.Entry<String, String> entry : fieldMapping.entrySet()) {
                String localField = entry.getKey();
                String dingtalkComponent = entry.getValue();
                Object value = formData.get(localField);
                
                if (value != null) {
                    Map<String, Object> component = new HashMap<>();
                    component.put("name", dingtalkComponent);
                    component.put("value", String.valueOf(value));
                    components.add(component);
                }
            }
        } catch (Exception e) {
            log.error("解析字段映射失败", e);
        }
        
        return components;
    }
    
    /**
     * 调用钉钉API创建审批实例
     */
    private String createDingtalkProcessInstance(String processCode, String originatorUserId, 
            List<Map<String, Object>> formComponentValues) {
        String accessToken = getAccessToken();
        HrOaConfig config = getDingTalkConfig();
        
        String url = "https://oapi.dingtalk.com/topapi/processinstance/create?access_token=" + accessToken;
        
        Map<String, Object> body = new HashMap<>();
        body.put("process_code", processCode);
        body.put("originator_user_id", originatorUserId);
        body.put("dept_id", -1); // 默认部门，实际使用时应传入正确的钉钉部门ID
        body.put("form_component_values", formComponentValues);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        
        try {
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
            
            JsonNode json = objectMapper.readTree(response.getBody());
            if (json.has("errcode") && json.get("errcode").asInt() == 0) {
                return json.get("process_instance_id").asText();
            } else {
                String errMsg = json.has("errmsg") ? json.get("errmsg").asText() : "未知错误";
                throw new RuntimeException(errMsg);
            }
        } catch (Exception e) {
            log.error("调用钉钉创建审批实例API失败", e);
            throw new RuntimeException("调用钉钉API失败: " + e.getMessage());
        }
    }
    
    /**
     * 处理钉钉审批回调
     */
    @Transactional
    public void handleApprovalCallback(Map<String, Object> callbackData) {
        String eventType = (String) callbackData.get("EventType");
        String processInstanceId = (String) callbackData.get("processInstanceId");
        
        if (processInstanceId == null) {
            log.warn("回调数据缺少processInstanceId");
            return;
        }
        
        HrDingtalkInstance instance = instanceMapper.selectOne(
                new LambdaQueryWrapper<HrDingtalkInstance>()
                        .eq(HrDingtalkInstance::getDingtalkProcessInstanceId, processInstanceId));
        
        if (instance == null) {
            log.warn("未找到对应的本地审批实例: {}", processInstanceId);
            return;
        }
        
        try {
            instance.setCallbackData(objectMapper.writeValueAsString(callbackData));
        } catch (Exception e) {
            log.error("序列化回调数据失败", e);
        }
        
        // 根据事件类型更新状态
        if ("bpms_instance_change".equals(eventType)) {
            String type = (String) callbackData.get("type");
            String result = (String) callbackData.get("result");
            
            if ("finish".equals(type)) {
                instance.setStatus("agree".equals(result) ? "approved" : "rejected");
                instance.setResult(result);
                instance.setFinishTime(LocalDateTime.now());
            }
        } else if ("bpms_task_change".equals(eventType)) {
            // 任务状态变更，记录审批记录
            HrDingtalkApprovalRecord record = new HrDingtalkApprovalRecord();
            record.setInstanceId(instance.getId());
            record.setDingtalkTaskId((String) callbackData.get("taskId"));
            record.setActivityId((String) callbackData.get("activityId"));
            record.setApproverUserId((String) callbackData.get("staffId"));
            record.setTaskResult((String) callbackData.get("result"));
            record.setRemark((String) callbackData.get("remark"));
            record.setOperateTime(LocalDateTime.now());
            
            approvalRecordMapper.insert(record);
        }
        
        instance.setSyncStatus("synced");
        instanceMapper.updateById(instance);
    }
    
    /**
     * 同步钉钉审批状态到本地
     */
    public void syncApprovalStatus(Long instanceId) {
        HrDingtalkInstance instance = instanceMapper.selectById(instanceId);
        if (instance == null || instance.getDingtalkProcessInstanceId() == null) {
            return;
        }
        
        try {
            Map<String, Object> processData = getProcessInstance(instance.getDingtalkProcessInstanceId());
            
            String status = (String) processData.get("status");
            String result = (String) processData.get("result");
            
            if ("COMPLETED".equals(status)) {
                instance.setStatus("agree".equals(result) ? "approved" : "rejected");
                instance.setResult(result);
                instance.setFinishTime(LocalDateTime.now());
            } else if ("RUNNING".equals(status)) {
                instance.setStatus("running");
            } else if ("TERMINATED".equals(status) || "CANCELED".equals(status)) {
                instance.setStatus("canceled");
            }
            
            // 同步审批记录
            syncApprovalRecords(instance.getId(), processData);
            
            instance.setSyncStatus("synced");
            instanceMapper.updateById(instance);
        } catch (Exception e) {
            log.error("同步钉钉审批状态失败", e);
            instance.setSyncStatus("failed");
            instance.setSyncMessage(e.getMessage());
            instanceMapper.updateById(instance);
        }
    }
    
    /**
     * 同步审批记录
     */
    @SuppressWarnings("unchecked")
    private void syncApprovalRecords(Long instanceId, Map<String, Object> processData) {
        List<Map<String, Object>> tasks = (List<Map<String, Object>>) processData.get("tasks");
        if (tasks == null) return;
        
        for (Map<String, Object> task : tasks) {
            String taskId = (String) task.get("taskId");
            
            // 检查是否已存在
            Long count = approvalRecordMapper.selectCount(
                    new LambdaQueryWrapper<HrDingtalkApprovalRecord>()
                            .eq(HrDingtalkApprovalRecord::getInstanceId, instanceId)
                            .eq(HrDingtalkApprovalRecord::getDingtalkTaskId, taskId));
            
            if (count == 0) {
                HrDingtalkApprovalRecord record = new HrDingtalkApprovalRecord();
                record.setInstanceId(instanceId);
                record.setDingtalkTaskId(taskId);
                record.setActivityId((String) task.get("activityId"));
                record.setApproverUserId((String) task.get("userId"));
                record.setTaskStatus((String) task.get("taskStatus"));
                record.setTaskResult((String) task.get("taskResult"));
                approvalRecordMapper.insert(record);
            }
        }
    }
    
    /**
     * 获取本地审批实例详情（包含审批记录）
     */
    public Map<String, Object> getInstanceDetail(Long instanceId) {
        HrDingtalkInstance instance = instanceMapper.selectById(instanceId);
        if (instance == null) {
            return null;
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("instance", instance);
        
        List<HrDingtalkApprovalRecord> records = approvalRecordMapper.selectList(
                new LambdaQueryWrapper<HrDingtalkApprovalRecord>()
                        .eq(HrDingtalkApprovalRecord::getInstanceId, instanceId)
                        .orderByAsc(HrDingtalkApprovalRecord::getCreateTime));
        result.put("approvalRecords", records);
        
        return result;
    }
    
    /**
     * 根据业务ID获取审批实例
     */
    public HrDingtalkInstance getInstanceByBusiness(String businessType, Long businessId) {
        return instanceMapper.selectOne(
                new LambdaQueryWrapper<HrDingtalkInstance>()
                        .eq(HrDingtalkInstance::getBusinessType, businessType)
                        .eq(HrDingtalkInstance::getBusinessId, businessId)
                        .orderByDesc(HrDingtalkInstance::getCreateTime)
                        .last("LIMIT 1"));
    }
    
    /**
     * 获取流程映射配置列表
     */
    public List<HrDingtalkWorkflowMapping> listMappings(String businessType) {
        LambdaQueryWrapper<HrDingtalkWorkflowMapping> wrapper = new LambdaQueryWrapper<>();
        if (businessType != null && !businessType.isEmpty()) {
            wrapper.eq(HrDingtalkWorkflowMapping::getBusinessType, businessType);
        }
        wrapper.orderByDesc(HrDingtalkWorkflowMapping::getPriority);
        return mappingMapper.selectList(wrapper);
    }
    
    /**
     * 保存流程映射配置
     */
    public void saveMapping(HrDingtalkWorkflowMapping mapping) {
        if (mapping.getId() == null) {
            mappingMapper.insert(mapping);
        } else {
            mappingMapper.updateById(mapping);
        }
    }
    
    /**
     * 删除流程映射配置
     */
    public void deleteMapping(Long id) {
        mappingMapper.deleteById(id);
    }
    
    /**
     * 搜索钉钉用户
     */
    public List<Map<String, Object>> searchUsers(String keyword) {
        try {
            // 检查是否配置了钉钉
            HrOaConfig config = getDingTalkConfig();
            if (config == null) {
                log.warn("未配置钉钉OA，无法搜索用户");
                return new ArrayList<>();
            }
            
            String accessToken = getAccessToken();
            
            // 使用钉钉通讯录搜索接口
            String url = "https://oapi.dingtalk.com/topapi/user/search?access_token=" + accessToken;
            
            Map<String, Object> body = new HashMap<>();
            body.put("query", keyword);
            body.put("offset", 0);
            body.put("size", 20);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
            
            JsonNode json = objectMapper.readTree(response.getBody());
            List<Map<String, Object>> result = new ArrayList<>();
            
            if (json.has("result") && json.get("result").has("list")) {
                for (JsonNode user : json.get("result").get("list")) {
                    Map<String, Object> u = new HashMap<>();
                    u.put("userId", user.has("userid") ? user.get("userid").asText() : "");
                    u.put("name", user.has("name") ? user.get("name").asText() : "");
                    u.put("avatar", user.has("avatar") ? user.get("avatar").asText() : "");
                    u.put("deptIdList", user.has("dept_id_list") ? user.get("dept_id_list") : null);
                    result.add(u);
                }
            }
            return result;
        } catch (Exception e) {
            log.error("搜索钉钉用户失败", e);
            throw new RuntimeException("搜索钉钉用户失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取用户待审批列表
     */
    public List<Map<String, Object>> getPendingTasks(String userId) {
        try {
            String accessToken = getAccessToken();
            
            String url = "https://oapi.dingtalk.com/topapi/process/workrecord/task/query?access_token=" + accessToken;
            
            Map<String, Object> body = new HashMap<>();
            body.put("userid", userId);
            body.put("status", 0); // 0待处理
            body.put("count", 50);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
            
            JsonNode json = objectMapper.readTree(response.getBody());
            List<Map<String, Object>> result = new ArrayList<>();
            
            if (json.has("result") && json.get("result").has("list")) {
                for (JsonNode task : json.get("result").get("list")) {
                    Map<String, Object> t = new HashMap<>();
                    t.put("taskId", task.has("task_id") ? task.get("task_id").asText() : "");
                    t.put("processInstanceId", task.has("process_instance_id") ? task.get("process_instance_id").asText() : "");
                    t.put("title", task.has("title") ? task.get("title").asText() : "");
                    t.put("createTime", task.has("create_time") ? task.get("create_time").asText() : "");
                    result.add(t);
                }
            }
            return result;
        } catch (Exception e) {
            log.error("获取钉钉待审批任务失败", e);
            throw new RuntimeException("获取钉钉待审批任务失败: " + e.getMessage());
        }
    }
}
