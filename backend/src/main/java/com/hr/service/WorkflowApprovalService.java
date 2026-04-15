package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.entity.*;
import com.hr.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class WorkflowApprovalService {

    @Autowired
    private SysWorkflowDefMapper defMapper;
    
    @Autowired
    private SysWorkflowNodeMapper nodeMapper;
    
    @Autowired
    private SysWorkflowInstanceMapper instanceMapper;
    
    @Autowired
    private SysWorkflowRecordMapper recordMapper;
    
    @Autowired
    private HrWorkflowTodoMapper todoMapper;
    
    @Autowired
    private SysUserMapper userMapper;

    /**
     * 启动流程
     */
    @Transactional
    public SysWorkflowInstance startWorkflow(Long workflowDefId, String title, Long applicantId, 
                                              Long businessId, String businessType, String formData) {
        // 获取流程定义
        SysWorkflowDef def = defMapper.selectById(workflowDefId);
        if (def == null || def.getStatus() != 1) {
            throw new RuntimeException("流程定义不存在或已禁用");
        }
        
        // 获取流程节点
        List<SysWorkflowNode> nodes = nodeMapper.selectList(new LambdaQueryWrapper<SysWorkflowNode>()
                .eq(SysWorkflowNode::getWorkflowId, workflowDefId)
                .orderByAsc(SysWorkflowNode::getSortOrder));
        
        if (nodes.isEmpty()) {
            throw new RuntimeException("流程未配置审批节点");
        }
        
        // 创建流程实例
        SysWorkflowInstance instance = new SysWorkflowInstance();
        instance.setWorkflowDefId(workflowDefId);
        instance.setTitle(title);
        instance.setApplicantId(applicantId);
        instance.setBusinessId(businessId);
        instance.setBusinessType(businessType);
        instance.setFormData(formData);
        instance.setStatus("pending");
        instance.setCurrentNodeId(nodes.get(0).getId());
        instanceMapper.insert(instance);
        
        // 创建提交记录
        SysUser applicant = userMapper.selectById(applicantId);
        SysWorkflowRecord submitRecord = new SysWorkflowRecord();
        submitRecord.setInstanceId(instance.getId());
        submitRecord.setNodeId(null);
        submitRecord.setNodeName("提交申请");
        submitRecord.setApproverId(applicantId);
        submitRecord.setApproverName(applicant != null ? applicant.getRealName() : "");
        submitRecord.setAction("submit");
        submitRecord.setComment("提交申请");
        recordMapper.insert(submitRecord);
        
        // 创建第一个节点的待办
        createTodoForNode(instance.getId(), nodes.get(0));
        
        return instance;
    }

    /**
     * 根据流程编码启动流程
     */
    @Transactional
    public SysWorkflowInstance startWorkflowByCode(String workflowCode, String title, Long applicantId,
                                                    Long businessId, String businessType, String formData) {
        SysWorkflowDef def = defMapper.selectOne(new LambdaQueryWrapper<SysWorkflowDef>()
                .eq(SysWorkflowDef::getWorkflowCode, workflowCode)
                .eq(SysWorkflowDef::getStatus, 1));
        if (def == null) {
            throw new RuntimeException("流程编码不存在或已禁用: " + workflowCode);
        }
        return startWorkflow(def.getId(), title, applicantId, businessId, businessType, formData);
    }

    /**
     * 根据流程类型启动流程
     */
    @Transactional
    public SysWorkflowInstance startWorkflowByType(String workflowType, String title, Long applicantId,
                                                    Long businessId, String businessType, String formData) {
        SysWorkflowDef def = defMapper.selectOne(new LambdaQueryWrapper<SysWorkflowDef>()
                .eq(SysWorkflowDef::getWorkflowType, workflowType)
                .eq(SysWorkflowDef::getStatus, 1)
                .last("LIMIT 1"));
        if (def == null) {
            throw new RuntimeException("未找到类型为 " + workflowType + " 的启用流程");
        }
        return startWorkflow(def.getId(), title, applicantId, businessId, businessType, formData);
    }

    /**
     * 审批通过
     */
    @Transactional
    public void approve(Long instanceId, Long approverId, String comment) {
        SysWorkflowInstance instance = instanceMapper.selectById(instanceId);
        if (instance == null || !"pending".equals(instance.getStatus())) {
            throw new RuntimeException("流程实例不存在或状态异常");
        }
        
        // 获取当前节点
        SysWorkflowNode currentNode = nodeMapper.selectById(instance.getCurrentNodeId());
        SysUser approver = userMapper.selectById(approverId);
        
        // 创建审批记录
        SysWorkflowRecord record = new SysWorkflowRecord();
        record.setInstanceId(instanceId);
        record.setNodeId(currentNode.getId());
        record.setNodeName(currentNode.getNodeName());
        record.setApproverId(approverId);
        record.setApproverName(approver != null ? approver.getRealName() : "");
        record.setAction("approve");
        record.setComment(comment);
        recordMapper.insert(record);
        
        // 更新待办状态
        updateTodoStatus(instanceId, currentNode.getId(), approverId);
        
        // 获取下一个节点
        List<SysWorkflowNode> nodes = nodeMapper.selectList(new LambdaQueryWrapper<SysWorkflowNode>()
                .eq(SysWorkflowNode::getWorkflowId, instance.getWorkflowDefId())
                .gt(SysWorkflowNode::getSortOrder, currentNode.getSortOrder())
                .orderByAsc(SysWorkflowNode::getSortOrder));
        
        if (nodes.isEmpty()) {
            // 没有下一个节点，流程结束
            instance.setStatus("approved");
            instance.setCurrentNodeId(null);
        } else {
            // 进入下一个节点
            SysWorkflowNode nextNode = nodes.get(0);
            instance.setCurrentNodeId(nextNode.getId());
            createTodoForNode(instanceId, nextNode);
        }
        instanceMapper.updateById(instance);
    }

    /**
     * 审批拒绝
     */
    @Transactional
    public void reject(Long instanceId, Long approverId, String comment) {
        SysWorkflowInstance instance = instanceMapper.selectById(instanceId);
        if (instance == null || !"pending".equals(instance.getStatus())) {
            throw new RuntimeException("流程实例不存在或状态异常");
        }
        
        SysWorkflowNode currentNode = nodeMapper.selectById(instance.getCurrentNodeId());
        SysUser approver = userMapper.selectById(approverId);
        
        // 创建审批记录
        SysWorkflowRecord record = new SysWorkflowRecord();
        record.setInstanceId(instanceId);
        record.setNodeId(currentNode.getId());
        record.setNodeName(currentNode.getNodeName());
        record.setApproverId(approverId);
        record.setApproverName(approver != null ? approver.getRealName() : "");
        record.setAction("reject");
        record.setComment(comment);
        recordMapper.insert(record);
        
        // 更新待办状态
        updateTodoStatus(instanceId, currentNode.getId(), approverId);
        
        // 更新流程状态为拒绝
        instance.setStatus("rejected");
        instanceMapper.updateById(instance);
    }

    /**
     * 退回到上一节点
     */
    @Transactional
    public void returnToPrev(Long instanceId, Long approverId, String comment) {
        SysWorkflowInstance instance = instanceMapper.selectById(instanceId);
        if (instance == null || !"pending".equals(instance.getStatus())) {
            throw new RuntimeException("流程实例不存在或状态异常");
        }
        
        SysWorkflowNode currentNode = nodeMapper.selectById(instance.getCurrentNodeId());
        SysUser approver = userMapper.selectById(approverId);
        
        // 创建审批记录
        SysWorkflowRecord record = new SysWorkflowRecord();
        record.setInstanceId(instanceId);
        record.setNodeId(currentNode.getId());
        record.setNodeName(currentNode.getNodeName());
        record.setApproverId(approverId);
        record.setApproverName(approver != null ? approver.getRealName() : "");
        record.setAction("return");
        record.setComment(comment);
        recordMapper.insert(record);
        
        // 更新待办状态
        updateTodoStatus(instanceId, currentNode.getId(), approverId);
        
        // 获取上一个节点
        List<SysWorkflowNode> nodes = nodeMapper.selectList(new LambdaQueryWrapper<SysWorkflowNode>()
                .eq(SysWorkflowNode::getWorkflowId, instance.getWorkflowDefId())
                .lt(SysWorkflowNode::getSortOrder, currentNode.getSortOrder())
                .orderByDesc(SysWorkflowNode::getSortOrder));
        
        if (nodes.isEmpty()) {
            // 没有上一节点，退回给申请人
            instance.setStatus("returned");
            instance.setCurrentNodeId(null);
        } else {
            // 退回到上一节点
            SysWorkflowNode prevNode = nodes.get(0);
            instance.setCurrentNodeId(prevNode.getId());
            createTodoForNode(instanceId, prevNode);
        }
        instanceMapper.updateById(instance);
    }

    /**
     * 转办
     */
    @Transactional
    public void transfer(Long instanceId, Long fromUserId, Long toUserId, String comment) {
        SysWorkflowInstance instance = instanceMapper.selectById(instanceId);
        if (instance == null || !"pending".equals(instance.getStatus())) {
            throw new RuntimeException("流程实例不存在或状态异常");
        }
        
        SysWorkflowNode currentNode = nodeMapper.selectById(instance.getCurrentNodeId());
        SysUser fromUser = userMapper.selectById(fromUserId);
        SysUser toUser = userMapper.selectById(toUserId);
        
        // 创建转办记录
        SysWorkflowRecord record = new SysWorkflowRecord();
        record.setInstanceId(instanceId);
        record.setNodeId(currentNode.getId());
        record.setNodeName(currentNode.getNodeName());
        record.setApproverId(fromUserId);
        record.setApproverName(fromUser != null ? fromUser.getRealName() : "");
        record.setAction("transfer");
        record.setComment("转办给 " + (toUser != null ? toUser.getRealName() : "") + ": " + comment);
        recordMapper.insert(record);
        
        // 更新原待办状态
        updateTodoStatus(instanceId, currentNode.getId(), fromUserId);
        
        // 创建新的待办给转办人
        HrWorkflowTodo todo = new HrWorkflowTodo();
        todo.setInstanceId(instanceId);
        todo.setNodeId(currentNode.getId());
        todo.setUserId(toUserId);
        todo.setStatus("pending");
        todoMapper.insert(todo);
    }

    /**
     * 撤回申请
     */
    @Transactional
    public void withdraw(Long instanceId, Long applicantId) {
        SysWorkflowInstance instance = instanceMapper.selectById(instanceId);
        if (instance == null) {
            throw new RuntimeException("流程实例不存在");
        }
        if (!instance.getApplicantId().equals(applicantId)) {
            throw new RuntimeException("只有申请人可以撤回");
        }
        if (!"pending".equals(instance.getStatus())) {
            throw new RuntimeException("只能撤回待审批的流程");
        }
        
        SysUser applicant = userMapper.selectById(applicantId);
        
        // 创建撤回记录
        SysWorkflowRecord record = new SysWorkflowRecord();
        record.setInstanceId(instanceId);
        record.setApproverId(applicantId);
        record.setApproverName(applicant != null ? applicant.getRealName() : "");
        record.setAction("withdraw");
        record.setComment("申请人撤回");
        recordMapper.insert(record);
        
        // 删除所有待办
        todoMapper.delete(new LambdaQueryWrapper<HrWorkflowTodo>()
                .eq(HrWorkflowTodo::getInstanceId, instanceId)
                .eq(HrWorkflowTodo::getStatus, "pending"));
        
        // 更新流程状态
        instance.setStatus("withdrawn");
        instanceMapper.updateById(instance);
    }

    /**
     * 为节点创建待办
     */
    private void createTodoForNode(Long instanceId, SysWorkflowNode node) {
        List<Long> approverIds = getApproverIds(node, instanceId);
        for (Long userId : approverIds) {
            HrWorkflowTodo todo = new HrWorkflowTodo();
            todo.setInstanceId(instanceId);
            todo.setNodeId(node.getId());
            todo.setUserId(userId);
            todo.setStatus("pending");
            todoMapper.insert(todo);
        }
    }

    /**
     * 获取节点审批人ID列表
     */
    private List<Long> getApproverIds(SysWorkflowNode node, Long instanceId) {
        String approverType = node.getApproverType();
        String approverIds = node.getApproverIds();
        
        if ("user".equals(approverType) && approverIds != null && !approverIds.isEmpty()) {
            return Arrays.stream(approverIds.split(","))
                    .map(Long::parseLong)
                    .collect(Collectors.toList());
        } else if ("role".equals(approverType) && approverIds != null && !approverIds.isEmpty()) {
            // 按角色获取用户
            Long roleId = Long.parseLong(approverIds.split(",")[0]);
            List<SysUser> users = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getRoleId, roleId)
                    .eq(SysUser::getStatus, 1));
            return users.stream().map(SysUser::getId).collect(Collectors.toList());
        } else if ("dept_leader".equals(approverType)) {
            // 获取申请人部门负责人
            SysWorkflowInstance instance = instanceMapper.selectById(instanceId);
            SysUser applicant = userMapper.selectById(instance.getApplicantId());
            if (applicant != null && applicant.getDeptId() != null) {
                // 假设部门负责人是该部门下角色为管理员的用户
                List<SysUser> leaders = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getDeptId, applicant.getDeptId())
                        .eq(SysUser::getStatus, 1)
                        .last("LIMIT 1"));
                return leaders.stream().map(SysUser::getId).collect(Collectors.toList());
            }
        } else if ("direct_leader".equals(approverType)) {
            // 直属领导逻辑，暂时返回部门负责人
            SysWorkflowInstance instance = instanceMapper.selectById(instanceId);
            SysUser applicant = userMapper.selectById(instance.getApplicantId());
            if (applicant != null && applicant.getDeptId() != null) {
                List<SysUser> leaders = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getDeptId, applicant.getDeptId())
                        .eq(SysUser::getStatus, 1)
                        .last("LIMIT 1"));
                return leaders.stream().map(SysUser::getId).collect(Collectors.toList());
            }
        }
        
        // 默认返回空列表
        return Arrays.asList();
    }

    /**
     * 更新待办状态
     */
    private void updateTodoStatus(Long instanceId, Long nodeId, Long userId) {
        HrWorkflowTodo todo = todoMapper.selectOne(new LambdaQueryWrapper<HrWorkflowTodo>()
                .eq(HrWorkflowTodo::getInstanceId, instanceId)
                .eq(HrWorkflowTodo::getNodeId, nodeId)
                .eq(HrWorkflowTodo::getUserId, userId)
                .eq(HrWorkflowTodo::getStatus, "pending"));
        if (todo != null) {
            todo.setStatus("done");
            todo.setHandleTime(LocalDateTime.now());
            todoMapper.updateById(todo);
        }
    }

    /**
     * 获取我的待办列表
     */
    public Page<HrWorkflowTodo> getMyTodo(Page<HrWorkflowTodo> page, Long userId, String workflowType) {
        return todoMapper.selectTodoPage(page, userId, workflowType);
    }

    /**
     * 获取我的已办列表
     */
    public Page<HrWorkflowTodo> getMyDone(Page<HrWorkflowTodo> page, Long userId, String workflowType) {
        return todoMapper.selectDonePage(page, userId, workflowType);
    }

    /**
     * 获取我的申请列表
     */
    public Page<SysWorkflowInstance> getMyApplications(Page<SysWorkflowInstance> page, Long applicantId, String workflowType, String status) {
        return instanceMapper.selectPageWithDetails(page, workflowType, status, null);
    }

    /**
     * 获取待办数量
     */
    public int getTodoCount(Long userId) {
        return todoMapper.countPending(userId);
    }

    /**
     * 获取流程实例详情
     */
    public SysWorkflowInstance getInstanceDetail(Long instanceId) {
        return instanceMapper.selectById(instanceId);
    }

    /**
     * 获取审批记录
     */
    public List<SysWorkflowRecord> getApprovalRecords(Long instanceId) {
        return recordMapper.selectList(new LambdaQueryWrapper<SysWorkflowRecord>()
                .eq(SysWorkflowRecord::getInstanceId, instanceId)
                .orderByAsc(SysWorkflowRecord::getCreateTime));
    }
}
