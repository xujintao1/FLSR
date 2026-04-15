package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.*;
import com.hr.mapper.*;
import com.hr.entity.SysWorkflowFormField;
import com.hr.mapper.SysWorkflowFormFieldMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class WorkflowService extends ServiceImpl<SysWorkflowDefMapper, SysWorkflowDef> {

    @Autowired
    private SysWorkflowNodeMapper nodeMapper;

    @Autowired
    private SysWorkflowInstanceMapper instanceMapper;

    @Autowired
    private SysWorkflowRecordMapper recordMapper;

    @Autowired
    private SysWorkflowFormFieldMapper formFieldMapper;

    /**
     * 获取流程定义列表（带节点）
     */
    public List<SysWorkflowDef> listWithNodes() {
        List<SysWorkflowDef> list = this.list(new LambdaQueryWrapper<SysWorkflowDef>()
                .orderByDesc(SysWorkflowDef::getCreateTime));
        for (SysWorkflowDef def : list) {
            def.setNodes(getNodesByWorkflowId(def.getId()));
        }
        return list;
    }

    /**
     * 获取流程定义详情（带节点）
     */
    public SysWorkflowDef getByIdWithNodes(Long id) {
        SysWorkflowDef def = this.getById(id);
        if (def != null) {
            def.setNodes(getNodesByWorkflowId(id));
        }
        return def;
    }

    /**
     * 根据流程类型获取流程定义
     */
    public SysWorkflowDef getByType(String workflowType) {
        SysWorkflowDef def = this.getOne(new LambdaQueryWrapper<SysWorkflowDef>()
                .eq(SysWorkflowDef::getWorkflowType, workflowType)
                .eq(SysWorkflowDef::getStatus, 1)
                .last("LIMIT 1"));
        if (def != null) {
            def.setNodes(getNodesByWorkflowId(def.getId()));
        }
        return def;
    }

    /**
     * 获取流程节点列表
     */
    public List<SysWorkflowNode> getNodesByWorkflowId(Long workflowId) {
        return nodeMapper.selectList(new LambdaQueryWrapper<SysWorkflowNode>()
                .eq(SysWorkflowNode::getWorkflowId, workflowId)
                .orderByAsc(SysWorkflowNode::getSortOrder));
    }

    /**
     * 生成唯一流程编码
     */
    private String generateWorkflowCode(String workflowType) {
        String prefix = "WF";
        if (workflowType != null) {
            switch (workflowType) {
                case "entry": prefix = "ENTRY"; break;
                case "regular": prefix = "REG"; break;
                case "leave": prefix = "LEAVE"; break;
                case "leave_request": prefix = "LR"; break;
                case "transfer": prefix = "TRANS"; break;
                default: prefix = "WF";
            }
        }
        String uuid = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return prefix + "_" + uuid;
    }

    /**
     * 保存流程定义（含节点）
     */
    @Transactional
    public void saveWorkflow(SysWorkflowDef def) {
        if (def.getId() == null) {
            // 自动生成流程编码
            if (def.getWorkflowCode() == null || def.getWorkflowCode().isEmpty()) {
                def.setWorkflowCode(generateWorkflowCode(def.getWorkflowType()));
            }
            this.save(def);
        } else {
            this.updateById(def);
            // 删除旧节点
            nodeMapper.delete(new LambdaQueryWrapper<SysWorkflowNode>()
                    .eq(SysWorkflowNode::getWorkflowId, def.getId()));
        }
        // 保存新节点
        if (def.getNodes() != null) {
            int order = 1;
            for (SysWorkflowNode node : def.getNodes()) {
                node.setId(null);
                node.setWorkflowId(def.getId());
                node.setSortOrder(order++);
                nodeMapper.insert(node);
            }
        }
    }

    /**
     * 删除流程定义（含节点）
     */
    @Transactional
    public void deleteWorkflow(Long id) {
        this.removeById(id);
        nodeMapper.delete(new LambdaQueryWrapper<SysWorkflowNode>()
                .eq(SysWorkflowNode::getWorkflowId, id));
    }

    /**
     * 保存单个节点
     */
    public void saveNode(SysWorkflowNode node) {
        if (node.getId() == null) {
            nodeMapper.insert(node);
        } else {
            nodeMapper.updateById(node);
        }
    }

    /**
     * 删除节点
     */
    public void deleteNode(Long id) {
        nodeMapper.deleteById(id);
    }

    /**
     * 分页查询审批历史
     */
    public Page<SysWorkflowInstance> pageInstances(Page<SysWorkflowInstance> page, 
                                                    String workflowType, 
                                                    String status, 
                                                    String keyword) {
        return instanceMapper.selectPageWithDetails(page, workflowType, status, keyword);
    }

    /**
     * 获取流程实例详情
     */
    public SysWorkflowInstance getInstanceById(Long id) {
        return instanceMapper.selectById(id);
    }

    /**
     * 获取流程实例的审批记录
     */
    public List<SysWorkflowRecord> getRecordsByInstanceId(Long instanceId) {
        return recordMapper.selectList(new LambdaQueryWrapper<SysWorkflowRecord>()
                .eq(SysWorkflowRecord::getInstanceId, instanceId)
                .orderByAsc(SysWorkflowRecord::getCreateTime));
    }

    /**
     * 根据业务类型统计审批数据
     */
    public List<SysWorkflowInstance> getInstancesByWorkflowType(String workflowType) {
        return instanceMapper.selectList(new LambdaQueryWrapper<SysWorkflowInstance>()
                .inSql(SysWorkflowInstance::getWorkflowDefId, 
                       "SELECT id FROM hr_workflow_def WHERE workflow_type = '" + workflowType + "'")
                .orderByDesc(SysWorkflowInstance::getCreateTime));
    }

    /**
     * 获取流程表单字段列表
     */
    public List<SysWorkflowFormField> getFormFieldsByWorkflowId(Long workflowId) {
        return formFieldMapper.selectList(new LambdaQueryWrapper<SysWorkflowFormField>()
                .eq(SysWorkflowFormField::getWorkflowId, workflowId)
                .orderByAsc(SysWorkflowFormField::getSortOrder));
    }

    /**
     * 保存流程表单字段
     */
    @Transactional
    public void saveFormFields(Long workflowId, List<SysWorkflowFormField> fields) {
        // 删除旧字段
        formFieldMapper.delete(new LambdaQueryWrapper<SysWorkflowFormField>()
                .eq(SysWorkflowFormField::getWorkflowId, workflowId));
        // 保存新字段
        if (fields != null) {
            int order = 1;
            for (SysWorkflowFormField field : fields) {
                field.setId(null);
                field.setWorkflowId(workflowId);
                field.setSortOrder(order++);
                formFieldMapper.insert(field);
            }
        }
    }

    /**
     * 保存单个表单字段
     */
    public void saveFormField(SysWorkflowFormField field) {
        if (field.getId() == null) {
            formFieldMapper.insert(field);
        } else {
            formFieldMapper.updateById(field);
        }
    }

    /**
     * 删除表单字段
     */
    public void deleteFormField(Long id) {
        formFieldMapper.deleteById(id);
    }

    /**
     * 保存流程节点列表
     */
    @Transactional
    public void saveNodes(Long workflowId, List<SysWorkflowNode> nodes) {
        // 删除旧节点
        nodeMapper.delete(new LambdaQueryWrapper<SysWorkflowNode>()
                .eq(SysWorkflowNode::getWorkflowId, workflowId));
        // 保存新节点
        if (nodes != null) {
            int order = 1;
            for (SysWorkflowNode node : nodes) {
                node.setId(null);
                node.setWorkflowId(workflowId);
                node.setSortOrder(order++);
                nodeMapper.insert(node);
            }
        }
    }
}
