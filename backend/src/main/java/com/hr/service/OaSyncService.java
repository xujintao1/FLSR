package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.*;
import com.hr.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class OaSyncService extends ServiceImpl<HrOaSyncMapper, HrOaSync> {

    @Autowired
    private HrOaConfigMapper configMapper;
    
    @Autowired
    private HrOaSyncMapper syncMapper;
    
    @Autowired
    private HrOaApprovalRecordMapper approvalRecordMapper;
    
    @Autowired
    private SysWorkflowInstanceMapper instanceMapper;
    
    @Autowired
    private SysWorkflowRecordMapper workflowRecordMapper;
    
    @Autowired
    private HrOaWorkflowMappingMapper workflowMappingMapper;
    
    @Autowired
    private OaApiClient oaApiClient;

    /**
     * 获取OA配置列表
     */
    public List<HrOaConfig> listConfigs() {
        return configMapper.selectList(new LambdaQueryWrapper<HrOaConfig>()
                .orderByDesc(HrOaConfig::getCreateTime));
    }

    /**
     * 获取启用的OA配置
     */
    public List<HrOaConfig> listEnabledConfigs() {
        return configMapper.selectList(new LambdaQueryWrapper<HrOaConfig>()
                .eq(HrOaConfig::getStatus, 1));
    }

    /**
     * 保存OA配置
     */
    public void saveConfig(HrOaConfig config) {
        if (config.getId() == null) {
            configMapper.insert(config);
        } else {
            configMapper.updateById(config);
        }
    }

    /**
     * 删除OA配置
     */
    public void deleteConfig(Long id) {
        configMapper.deleteById(id);
    }

    /**
     * 创建OA同步记录（当本地流程启动时调用）
     */
    @Transactional
    public HrOaSync createSyncRecord(Long instanceId, String oaCode) {
        HrOaSync sync = new HrOaSync();
        sync.setInstanceId(instanceId);
        sync.setOaCode(oaCode);
        sync.setSyncStatus("pending");
        syncMapper.insert(sync);
        return sync;
    }

    /**
     * 更新OA同步状态（OA系统回调时调用）
     */
    @Transactional
    public void updateSyncStatus(String oaInstanceId, String oaStatus, String message) {
        HrOaSync sync = syncMapper.selectOne(new LambdaQueryWrapper<HrOaSync>()
                .eq(HrOaSync::getOaInstanceId, oaInstanceId));
        if (sync != null) {
            sync.setOaStatus(oaStatus);
            sync.setSyncStatus("synced");
            sync.setLastSyncTime(LocalDateTime.now());
            sync.setSyncMessage(message);
            syncMapper.updateById(sync);
            
            // 同步更新本地流程实例状态
            if ("approved".equals(oaStatus) || "rejected".equals(oaStatus) || "withdrawn".equals(oaStatus) || "revoked".equals(oaStatus) || "returned".equals(oaStatus)) {
                SysWorkflowInstance instance = instanceMapper.selectById(sync.getInstanceId());
                if (instance != null) {
                    // 如果OA返回revoked，本地统一映射为withdrawn
                    String localStatus = "revoked".equals(oaStatus) ? "withdrawn" : oaStatus;
                    instance.setStatus(localStatus);
                    instanceMapper.updateById(instance);
                }
            }
        }
    }

    /**
     * 接收OA审批记录（OA系统推送审批明细时调用）
     */
    @Transactional
    public void receiveApprovalRecord(HrOaApprovalRecord record) {
        approvalRecordMapper.insert(record);
        
        // 同时写入本地审批记录表，保持数据一致
        SysWorkflowRecord localRecord = new SysWorkflowRecord();
        localRecord.setInstanceId(record.getInstanceId());
        localRecord.setNodeName(record.getOaNodeName() + "(OA)");
        localRecord.setApproverName(record.getApproverName());
        localRecord.setAction(record.getAction());
        localRecord.setComment(record.getComment());
        workflowRecordMapper.insert(localRecord);
    }

    /**
     * 分页查询同步记录
     */
    public Page<HrOaSync> pageSyncRecords(Page<HrOaSync> page, String oaCode, String syncStatus, String keyword) {
        return syncMapper.selectPageWithDetails(page, oaCode, syncStatus, keyword);
    }

    /**
     * 获取流程实例的OA同步状态
     */
    public HrOaSync getSyncByInstanceId(Long instanceId) {
        return syncMapper.selectOne(new LambdaQueryWrapper<HrOaSync>()
                .eq(HrOaSync::getInstanceId, instanceId)
                .orderByDesc(HrOaSync::getCreateTime)
                .last("LIMIT 1"));
    }

    /**
     * 获取OA审批记录
     */
    public List<HrOaApprovalRecord> getOaApprovalRecords(Long instanceId) {
        return approvalRecordMapper.selectList(new LambdaQueryWrapper<HrOaApprovalRecord>()
                .eq(HrOaApprovalRecord::getInstanceId, instanceId)
                .orderByAsc(HrOaApprovalRecord::getApproveTime));
    }

    /**
     * 获取流程实例的完整审批进度（合并本地和OA审批记录）
     */
    public Map<String, Object> getApprovalProgress(Long instanceId) {
        Map<String, Object> result = new HashMap<>();
        
        // 获取本地审批记录
        List<SysWorkflowRecord> localRecords = workflowRecordMapper.selectList(
                new LambdaQueryWrapper<SysWorkflowRecord>()
                        .eq(SysWorkflowRecord::getInstanceId, instanceId)
                        .orderByAsc(SysWorkflowRecord::getCreateTime));
        result.put("localRecords", localRecords);
        
        // 获取OA审批记录
        List<HrOaApprovalRecord> oaRecords = getOaApprovalRecords(instanceId);
        result.put("oaRecords", oaRecords);
        
        // 获取同步状态
        HrOaSync sync = getSyncByInstanceId(instanceId);
        result.put("syncInfo", sync);
        
        // 获取流程实例信息
        SysWorkflowInstance instance = instanceMapper.selectById(instanceId);
        result.put("instance", instance);
        
        return result;
    }

    /**
     * 手动同步到OA（重试机制）
     */
    @Transactional
    public void retrySyncToOa(Long syncId) {
        HrOaSync sync = syncMapper.selectById(syncId);
        if (sync != null) {
            sync.setSyncStatus("pending");
            sync.setSyncMessage("手动重试同步");
            syncMapper.updateById(sync);
            // 这里可以调用实际的OA接口进行同步
            // 实际实现时需要根据OA系统的API来调用
        }
    }

    /**
     * 提供给OA系统查询的接口 - 根据员工工号查询待审批流程
     */
    public List<Map<String, Object>> queryPendingByEmployee(String employeeNo) {
        // 根据员工工号查询该员工相关的待审批流程
        // 返回流程基本信息供OA系统展示
        return instanceMapper.selectPendingByEmployeeNo(employeeNo);
    }

    // ==================== OA系统集成方法 ====================

    /**
     * 向OA系统同步流程
     * 在人力系统流程提交后调用此方法
     *
     * @param instanceId 人力系统流程实例ID
     */
    @Transactional
    public void syncProcessToOa(Long instanceId) {
        // 获取完整的流程实例信息（包含关联数据）
        SysWorkflowInstance instance = instanceMapper.selectInstanceWithDetails(instanceId);
        if (instance == null) {
            log.error("流程实例不存在: {}", instanceId);
            return;
        }

        // 检查是否已同步
        HrOaSync existingSync = getSyncByInstanceId(instanceId);
        if (existingSync != null && "synced".equals(existingSync.getSyncStatus())) {
            log.info("流程已同步到OA: instanceId={}", instanceId);
            return;
        }

        // 查询流程映射配置
        HrOaWorkflowMapping mapping = workflowMappingMapper.selectByHrWorkflowType(instance.getWorkflowType());
        if (mapping == null) {
            log.warn("未找到流程映射配置: hrWorkflowType={}", instance.getWorkflowType());
            // 记录同步失败
            HrOaSync sync = existingSync != null ? existingSync : new HrOaSync();
            sync.setInstanceId(instanceId);
            sync.setOaCode("OA");
            sync.setSyncStatus("failed");
            sync.setLastSyncTime(LocalDateTime.now());
            sync.setSyncMessage("未配置OA流程映射: " + instance.getWorkflowType());
            if (existingSync != null) {
                syncMapper.updateById(sync);
            } else {
                syncMapper.insert(sync);
            }
            return;
        }

        // 构建表单数据
        Map<String, Object> formData = new HashMap<>();
        if (instance.getFormData() != null) {
            try {
                formData = new ObjectMapper().readValue(instance.getFormData(), Map.class);
            } catch (Exception e) {
                log.error("解析表单数据失败: {}", e.getMessage());
            }
        }

        // 应用字段映射
        Map<String, Object> mappedFormData = applyFieldMapping(formData, mapping.getFieldMapping());

        // 获取回调地址配置
        String callbackUrl = getCallbackUrl();

        // 使用映射的OA流程标识调用OA系统API
        Map<String, Object> response = oaApiClient.startProcess(
                instanceId,
                mapping.getOaProcessKey(),  // 使用映射的OA流程标识
                instance.getTitle(),
                instance.getApplicantNo(),
                instance.getApplicantName(),
                instance.getDeptName(),
                mappedFormData,
                callbackUrl
        );

        if (response != null) {
            // 创建或更新同步记录
            HrOaSync sync = existingSync != null ? existingSync : new HrOaSync();
            sync.setInstanceId(instanceId);
            sync.setOaCode("OA");
            sync.setOaInstanceId((String) response.get("oaProcessInstanceId"));
            sync.setOaFlowCode((String) response.get("oaProcessCode"));
            sync.setOaStatus((String) response.get("status"));
            sync.setSyncStatus("synced");
            sync.setLastSyncTime(LocalDateTime.now());
            sync.setSyncMessage("同步成功");

            if (existingSync != null) {
                syncMapper.updateById(sync);
            } else {
                syncMapper.insert(sync);
            }

            log.info("流程同步到OA成功: instanceId={}, oaInstanceId={}",
                    instanceId, response.get("oaProcessInstanceId"));
        } else {
            // 记录同步失败
            HrOaSync sync = existingSync != null ? existingSync : new HrOaSync();
            sync.setInstanceId(instanceId);
            sync.setOaCode("OA");
            sync.setSyncStatus("failed");
            sync.setLastSyncTime(LocalDateTime.now());
            sync.setSyncMessage("调用OA系统API失败");

            if (existingSync != null) {
                syncMapper.updateById(sync);
            } else {
                syncMapper.insert(sync);
            }
        }
    }

    /**
     * 从OA系统获取流程最新状态
     */
    public void refreshOaStatus(Long instanceId) {
        Map<String, Object> status = oaApiClient.getProcessStatus(instanceId);
        if (status != null) {
            updateSyncStatus(
                    (String) status.get("oaProcessInstanceId"),
                    (String) status.get("status"),
                    "状态刷新: " + status.get("statusName")
            );
        }
    }

    /**
     * 获取员工在OA系统的待审批任务
     */
    public List<Map<String, Object>> getOaPendingTasks(String employeeNo) {
        return oaApiClient.getPendingTasks(employeeNo);
    }

    /**
     * 获取回调地址
     */
    private String getCallbackUrl() {
        // 从配置中获取，或使用默认值
        List<HrOaConfig> configs = listEnabledConfigs();
        if (!configs.isEmpty() && configs.get(0).getCallbackUrl() != null) {
            return configs.get(0).getCallbackUrl();
        }
        // 默认回调地址
        return "http://hr-backend:7502/api/oa/callback/status";
    }

    /**
     * 应用字段映射，将人力系统字段名转换为OA系统字段名
     * @param sourceData 源数据（人力系统字段）
     * @param fieldMappingJson 字段映射JSON（格式：{"hrField":"oaField"}）
     * @return 映射后的数据（OA系统字段）
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> applyFieldMapping(Map<String, Object> sourceData, String fieldMappingJson) {
        if (sourceData == null || sourceData.isEmpty()) {
            return new HashMap<>();
        }
        
        if (fieldMappingJson == null || fieldMappingJson.isEmpty()) {
            // 没有映射配置，返回原数据
            return new HashMap<>(sourceData);
        }
        
        Map<String, Object> result = new HashMap<>();
        try {
            // 解析字段映射配置
            Map<String, String> fieldMapping = new ObjectMapper().readValue(fieldMappingJson, Map.class);
            
            // 遍历源数据，应用映射
            for (Map.Entry<String, Object> entry : sourceData.entrySet()) {
                String hrField = entry.getKey();
                Object value = entry.getValue();
                
                // 如果有映射配置，使用OA字段名；否则保留原字段名
                String oaField = fieldMapping.getOrDefault(hrField, hrField);
                result.put(oaField, value);
            }
            
            log.debug("字段映射完成: {} -> {}", sourceData.keySet(), result.keySet());
        } catch (Exception e) {
            log.error("解析字段映射配置失败: {}", e.getMessage());
            // 解析失败，返回原数据
            return new HashMap<>(sourceData);
        }
        
        return result;
    }

    // ==================== 流程映射配置管理 ====================

    /**
     * 获取所有流程映射配置
     */
    public List<HrOaWorkflowMapping> listWorkflowMappings() {
        return workflowMappingMapper.selectList(
                new LambdaQueryWrapper<HrOaWorkflowMapping>()
                        .orderByAsc(HrOaWorkflowMapping::getHrWorkflowType));
    }

    /**
     * 根据人力流程类型获取映射配置
     */
    public HrOaWorkflowMapping getWorkflowMapping(String hrWorkflowType) {
        return workflowMappingMapper.selectByHrWorkflowType(hrWorkflowType);
    }

    /**
     * 保存或更新流程映射配置
     */
    @Transactional
    public void saveWorkflowMapping(HrOaWorkflowMapping mapping) {
        if (mapping.getId() != null) {
            workflowMappingMapper.updateById(mapping);
        } else {
            workflowMappingMapper.insert(mapping);
        }
    }

    /**
     * 删除流程映射配置
     */
    @Transactional
    public void deleteWorkflowMapping(Long id) {
        workflowMappingMapper.deleteById(id);
    }
}
