<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <!-- 流程配置 Tab -->
        <el-tab-pane label="流程配置" name="config">
          <div class="table-toolbar">
            <el-button type="primary" @click="handleAddWorkflow">
              <el-icon><Plus /></el-icon> 新增流程
            </el-button>
          </div>

          <el-table :data="workflowList" v-loading="loading" stripe>
            <el-table-column prop="workflowName" label="流程名称" width="180" />
            <el-table-column prop="workflowCode" label="流程编码" width="160" />
            <el-table-column prop="workflowType" label="流程类型" width="120">
              <template #default="{ row }">
                <el-tag>{{ workflowTypeMap[row.workflowType] || row.workflowType }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
            <el-table-column label="节点数" width="80" align="center">
              <template #default="{ row }">
                <el-tag type="info">{{ row.nodes?.length || 0 }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="80">
              <template #default="{ row }">
                <el-switch v-model="row.status" :active-value="1" :inactive-value="0" 
                           @change="handleStatusChange(row)" />
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="创建时间" width="180" />
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" text @click="handleDesign(row)">设计</el-button>
                <el-button type="success" text @click="handleConfigNodes(row)">配置节点</el-button>
                <el-button type="danger" text @click="handleDeleteWorkflow(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 审批历史 Tab -->
        <el-tab-pane label="审批历史" name="history">
          <div class="table-toolbar">
            <el-select v-model="historyQuery.workflowType" placeholder="流程类型" clearable style="width: 150px; margin-right: 10px;">
              <el-option v-for="(label, value) in workflowTypeMap" :key="value" :label="label" :value="value" />
            </el-select>
            <el-select v-model="historyQuery.status" placeholder="审批状态" clearable style="width: 120px; margin-right: 10px;">
              <el-option label="待审批" value="pending" />
              <el-option label="已通过" value="approved" />
              <el-option label="已拒绝" value="rejected" />
            </el-select>
            <el-input v-model="historyQuery.keyword" placeholder="搜索标题/申请人" clearable style="width: 200px; margin-right: 10px;" />
            <el-button type="primary" @click="loadHistory">
              <el-icon><Search /></el-icon> 搜索
            </el-button>
          </div>

          <el-table :data="historyList" v-loading="historyLoading" stripe>
            <el-table-column prop="title" label="流程标题" min-width="200" show-overflow-tooltip />
            <el-table-column prop="workflowName" label="流程类型" width="150" />
            <el-table-column prop="applicantName" label="申请人" width="100" />
            <el-table-column prop="currentNodeName" label="当前节点" width="120" />
            <el-table-column prop="status" label="本地状态" width="100">
              <template #default="{ row }">
                <el-tag :type="statusTagType[row.status]">{{ statusMap[row.status] }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="申请时间" width="180" />
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" text @click="handleViewProgress(row)">审批进度</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-container">
            <el-pagination v-model:current-page="historyQuery.current" v-model:page-size="historyQuery.size"
              :total="historyTotal" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next, jumper"
              @size-change="loadHistory" @current-change="loadHistory" />
          </div>
        </el-tab-pane>

        <!-- OA对接配置 Tab -->
        <el-tab-pane label="OA对接" name="oa">
          <!-- 钉钉审批流查询 -->
          <div class="dingtalk-section">
            <div class="section-header">
              <h4><el-icon><Connection /></el-icon> 钉钉宜搭审批流</h4>
              <el-button type="primary" size="small" @click="testDingTalkConnection" :loading="dingTalkTesting">
                测试连接
              </el-button>
            </div>
            <div class="dingtalk-query">
              <el-input v-model="dingTalkQuery.processInstanceId" placeholder="输入钉钉审批实例ID" 
                        style="width: 300px; margin-right: 10px;" clearable>
                <template #prepend>实例ID</template>
              </el-input>
              <el-button type="primary" @click="queryDingTalkProcess" :loading="dingTalkLoading">
                <el-icon><Search /></el-icon> 查询审批流
              </el-button>
            </div>
            
            <!-- 钉钉审批流展示 -->
            <div v-if="dingTalkProcess" class="dingtalk-flow">
              <el-descriptions :column="3" border>
                <el-descriptions-item label="流程标题" :span="2">{{ dingTalkProcess.title }}</el-descriptions-item>
                <el-descriptions-item label="状态">
                  <el-tag :type="getDingTalkStatusType(dingTalkProcess.status)">{{ getDingTalkStatusText(dingTalkProcess.status) }}</el-tag>
                </el-descriptions-item>
                <el-descriptions-item label="发起时间">{{ dingTalkProcess.createTime }}</el-descriptions-item>
                <el-descriptions-item label="完成时间">{{ dingTalkProcess.finishTime || '-' }}</el-descriptions-item>
                <el-descriptions-item label="审批结果">
                  <el-tag v-if="dingTalkProcess.result" :type="dingTalkProcess.result === 'agree' ? 'success' : 'danger'">
                    {{ dingTalkProcess.result === 'agree' ? '同意' : '拒绝' }}
                  </el-tag>
                  <span v-else>-</span>
                </el-descriptions-item>
              </el-descriptions>
              
              <h5 style="margin: 15px 0 10px;">审批流程节点</h5>
              <el-timeline>
                <el-timeline-item v-for="(task, idx) in dingTalkProcess.tasks || dingTalkProcess.operationRecords" :key="idx"
                  :type="getTaskTimelineType(task)" :timestamp="task.finishTime || task.date || task.createTime" placement="top">
                  <el-card shadow="never" class="task-card">
                    <div class="task-header">
                      <span class="task-name">{{ task.activityName || '审批节点' }}</span>
                      <el-tag size="small" :type="getTaskStatusType(task)">{{ getTaskStatusText(task) }}</el-tag>
                    </div>
                    <div class="task-info">
                      <span v-if="task.userId">审批人ID: {{ task.userId }}</span>
                      <span v-if="task.remark" class="task-remark">意见: {{ task.remark }}</span>
                    </div>
                  </el-card>
                </el-timeline-item>
              </el-timeline>
            </div>
          </div>

          <el-divider />

          <div class="table-toolbar">
            <el-button type="primary" @click="handleAddOaConfig">
              <el-icon><Plus /></el-icon> 新增OA配置
            </el-button>
            <el-button type="success" @click="loadOaConfigs">
              <el-icon><Refresh /></el-icon> 刷新
            </el-button>
          </div>

          <el-table :data="oaConfigList" v-loading="oaLoading" stripe>
            <el-table-column prop="oaName" label="OA系统名称" width="150" />
            <el-table-column prop="oaCode" label="OA编码" width="120" />
            <el-table-column prop="apiUrl" label="API地址" min-width="200" show-overflow-tooltip />
            <el-table-column prop="callbackUrl" label="回调地址" min-width="200" show-overflow-tooltip />
            <el-table-column prop="status" label="状态" width="80">
              <template #default="{ row }">
                <el-switch v-model="row.status" :active-value="1" :inactive-value="0" 
                           @change="handleOaStatusChange(row)" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" text @click="handleEditOaConfig(row)">编辑</el-button>
                <el-button type="danger" text @click="handleDeleteOaConfig(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <!-- 流程映射配置 -->
          <div class="section-title">
            <h4><el-icon><Link /></el-icon> 流程映射配置</h4>
            <span class="section-desc">配置人力系统流程与OA系统流程标识的对应关系</span>
          </div>
          <div class="table-toolbar">
            <el-button type="primary" @click="handleAddMapping">
              <el-icon><Plus /></el-icon> 新增映射
            </el-button>
            <el-button type="success" @click="loadMappings">
              <el-icon><Refresh /></el-icon> 刷新
            </el-button>
          </div>

          <el-table :data="mappingList" v-loading="mappingLoading" stripe>
            <el-table-column prop="hrWorkflowType" label="人力流程类型" width="120">
              <template #default="{ row }">
                <el-tag>{{ row.hrWorkflowType }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="hrWorkflowName" label="人力流程名称" width="120" />
            <el-table-column prop="oaProcessKey" label="OA流程标识" width="150">
              <template #default="{ row }">
                <el-tag type="warning">{{ row.oaProcessKey }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="oaProcessName" label="OA流程名称" width="120" />
            <el-table-column prop="fieldMapping" label="字段映射" min-width="200">
              <template #default="{ row }">
                <el-tooltip v-if="row.fieldMapping" :content="row.fieldMapping" placement="top">
                  <el-tag type="info" size="small">{{ getFieldMappingCount(row.fieldMapping) }}个字段映射</el-tag>
                </el-tooltip>
                <span v-else class="text-gray">未配置</span>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="80">
              <template #default="{ row }">
                <el-switch v-model="row.status" :active-value="1" :inactive-value="0" 
                           @change="handleMappingStatusChange(row)" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" text @click="handleEditMapping(row)">编辑</el-button>
                <el-button type="danger" text @click="handleDeleteMapping(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-divider />

          <!-- OA同步记录 -->
          <div class="section-title">
            <h4>同步记录</h4>
          </div>
          <div class="table-toolbar">
            <el-select v-model="syncQuery.oaCode" placeholder="OA系统" clearable style="width: 150px; margin-right: 10px;">
              <el-option v-for="c in oaConfigList" :key="c.oaCode" :label="c.oaName" :value="c.oaCode" />
            </el-select>
            <el-select v-model="syncQuery.syncStatus" placeholder="同步状态" clearable style="width: 120px; margin-right: 10px;">
              <el-option label="待同步" value="pending" />
              <el-option label="已同步" value="synced" />
              <el-option label="同步失败" value="failed" />
            </el-select>
            <el-button type="primary" @click="loadSyncRecords">
              <el-icon><Search /></el-icon> 搜索
            </el-button>
          </div>

          <el-table :data="syncRecordList" v-loading="syncLoading" stripe>
            <el-table-column prop="title" label="流程标题" min-width="180" show-overflow-tooltip />
            <el-table-column prop="workflowName" label="流程类型" width="120" />
            <el-table-column prop="applicantName" label="申请人" width="100" />
            <el-table-column prop="oaCode" label="OA系统" width="100" />
            <el-table-column prop="syncStatus" label="同步状态" width="100">
              <template #default="{ row }">
                <el-tag :type="syncStatusTagType[row.syncStatus]">{{ syncStatusMap[row.syncStatus] }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="oaStatus" label="OA审批状态" width="110">
              <template #default="{ row }">
                <el-tag v-if="row.oaStatus" :type="statusTagType[row.oaStatus]">{{ statusMap[row.oaStatus] || row.oaStatus }}</el-tag>
                <span v-else class="text-gray">-</span>
              </template>
            </el-table-column>
            <el-table-column prop="lastSyncTime" label="最后同步" width="170" />
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" text @click="handleViewProgress({ id: row.instanceId })">查看进度</el-button>
                <el-button v-if="row.syncStatus === 'failed'" type="warning" text @click="handleRetrySync(row)">重试</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- 流程编辑弹窗 -->
    <el-dialog v-model="workflowDialogVisible" :title="workflowDialogTitle" width="600px" destroy-on-close>
      <el-form ref="workflowFormRef" :model="workflowForm" :rules="workflowRules" label-width="100px">
        <el-form-item label="流程名称" prop="workflowName">
          <el-input v-model="workflowForm.workflowName" placeholder="请输入流程名称" />
        </el-form-item>
        <el-form-item label="流程编码" prop="workflowCode">
          <el-input v-model="workflowForm.workflowCode" placeholder="请输入流程编码，如 ENTRY_APPROVAL" />
        </el-form-item>
        <el-form-item label="流程类型" prop="workflowType">
          <el-select v-model="workflowForm.workflowType" placeholder="请选择流程类型" style="width: 100%;">
            <el-option v-for="(label, value) in workflowTypeMap" :key="value" :label="label" :value="value" />
          </el-select>
        </el-form-item>
        <el-form-item label="业务类型" prop="businessType">
          <el-select v-model="workflowForm.businessType" placeholder="请选择业务类型" style="width: 100%;">
            <el-option label="候选人" value="candidate" />
            <el-option label="员工" value="employee" />
            <el-option label="请假" value="leave" />
          </el-select>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="workflowForm.description" type="textarea" :rows="3" placeholder="请输入流程描述" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="workflowForm.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="workflowDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmitWorkflow">确定</el-button>
      </template>
    </el-dialog>

    <!-- 节点配置弹窗 -->
    <el-dialog v-model="nodeDialogVisible" :title="'配置审批节点 - ' + currentWorkflow?.workflowName" 
               width="900px" destroy-on-close>
      <div class="node-config-header">
        <el-alert title="拖拽节点可调整审批顺序，审批将按照节点顺序依次进行" type="info" :closable="false" />
        <el-button type="primary" size="small" @click="handleAddNode" style="margin-top: 10px;">
          <el-icon><Plus /></el-icon> 添加节点
        </el-button>
      </div>

      <el-table :data="nodeList" v-loading="nodeLoading" stripe row-key="id">
        <el-table-column type="index" label="顺序" width="60" align="center" />
        <el-table-column prop="nodeName" label="节点名称" width="150">
          <template #default="{ row }">
            <el-input v-if="row.editing" v-model="row.nodeName" size="small" />
            <span v-else>{{ row.nodeName }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="nodeType" label="节点类型" width="120">
          <template #default="{ row }">
            <el-select v-if="row.editing" v-model="row.nodeType" size="small">
              <el-option label="审批" value="approve" />
              <el-option label="通知" value="notify" />
            </el-select>
            <el-tag v-else :type="row.nodeType === 'approve' ? 'primary' : 'info'">
              {{ row.nodeType === 'approve' ? '审批' : '通知' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="approverType" label="审批人类型" width="130">
          <template #default="{ row }">
            <el-select v-if="row.editing" v-model="row.approverType" size="small" @change="() => handleApproverTypeChange(row)">
              <el-option label="指定用户" value="user" />
              <el-option label="指定角色" value="role" />
              <el-option label="部门负责人" value="dept" />
              <el-option label="直属领导" value="leader" />
            </el-select>
            <span v-else>{{ approverTypeMap[row.approverType] }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="approverNames" label="审批人" min-width="180">
          <template #default="{ row }">
            <template v-if="row.editing">
              <el-select v-if="row.approverType === 'user'" v-model="row.approverIdList" multiple 
                         placeholder="选择用户" size="small" style="width: 100%;" @change="(val) => handleApproverChange(row, val)">
                <el-option v-for="u in userList" :key="u.id" :label="u.realName" :value="u.id" />
              </el-select>
              <el-select v-else-if="row.approverType === 'role'" v-model="row.approverIdList" multiple 
                         placeholder="选择角色" size="small" style="width: 100%;" @change="(val) => handleApproverChange(row, val)">
                <el-option v-for="r in roleList" :key="r.id" :label="r.roleName" :value="r.id" />
              </el-select>
              <span v-else class="text-gray">{{ row.approverType === 'dept' ? '自动获取部门负责人' : '自动获取直属领导' }}</span>
            </template>
            <span v-else>{{ row.approverNames || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="isRequired" label="必须审批" width="90" align="center">
          <template #default="{ row }">
            <el-switch v-model="row.isRequired" :active-value="1" :inactive-value="0" :disabled="!row.editing" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row, $index }">
            <template v-if="row.editing">
              <el-button type="success" text @click="handleSaveNode(row)">保存</el-button>
              <el-button type="info" text @click="handleCancelEdit(row, $index)">取消</el-button>
            </template>
            <template v-else>
              <el-button type="primary" text @click="handleEditNode(row)">编辑</el-button>
              <el-button type="danger" text @click="handleDeleteNode(row, $index)">删除</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>

      <template #footer>
        <el-button @click="nodeDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- OA配置编辑弹窗 -->
    <el-dialog v-model="oaConfigDialogVisible" :title="oaConfigDialogTitle" width="600px" destroy-on-close>
      <el-form ref="oaConfigFormRef" :model="oaConfigForm" :rules="oaConfigRules" label-width="100px">
        <el-form-item label="OA名称" prop="oaName">
          <el-input v-model="oaConfigForm.oaName" placeholder="如：钉钉、企业微信、泛微OA" />
        </el-form-item>
        <el-form-item label="OA编码" prop="oaCode">
          <el-input v-model="oaConfigForm.oaCode" placeholder="唯一标识，如：DINGTALK" :disabled="!!oaConfigForm.id" />
        </el-form-item>
        <el-form-item label="API地址" prop="apiUrl">
          <el-input v-model="oaConfigForm.apiUrl" placeholder="OA系统的API接口地址" />
        </el-form-item>
        <el-form-item label="API密钥">
          <el-input v-model="oaConfigForm.apiKey" placeholder="API Key（可选）" />
        </el-form-item>
        <el-form-item label="API密钥">
          <el-input v-model="oaConfigForm.apiSecret" type="password" placeholder="API Secret（可选）" show-password />
        </el-form-item>
        <el-form-item label="回调地址">
          <el-input v-model="oaConfigForm.callbackUrl" placeholder="OA审批完成后的回调地址" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="oaConfigForm.remark" type="textarea" :rows="2" placeholder="备注说明" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="oaConfigForm.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="oaConfigDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmitOaConfig">确定</el-button>
      </template>
    </el-dialog>

    <!-- 流程映射编辑弹窗 -->
    <el-dialog v-model="mappingDialogVisible" :title="mappingDialogTitle" width="750px" destroy-on-close>
      <el-form ref="mappingFormRef" :model="mappingForm" :rules="mappingRules" label-width="120px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="人力流程类型" prop="hrWorkflowType">
              <el-select v-model="mappingForm.hrWorkflowType" placeholder="选择流程类型" style="width: 100%;" 
                         :disabled="!!mappingForm.id" @change="handleWorkflowTypeChange">
                <el-option v-for="(label, value) in workflowTypeMap" :key="value" :label="label" :value="value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="人力流程名称" prop="hrWorkflowName">
              <el-input v-model="mappingForm.hrWorkflowName" placeholder="如：入职审批" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="OA流程标识" prop="oaProcessKey">
              <el-input v-model="mappingForm.oaProcessKey" placeholder="OA系统中的流程标识">
                <template #prepend>
                  <el-tooltip content="请在OA系统中查询流程标识" placement="top">
                    <el-icon><InfoFilled /></el-icon>
                  </el-tooltip>
                </template>
              </el-input>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="OA流程名称">
              <el-input v-model="mappingForm.oaProcessName" placeholder="OA系统中的流程名称" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="状态">
          <el-switch v-model="mappingForm.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="mappingForm.remark" type="textarea" :rows="2" placeholder="备注说明" />
        </el-form-item>
        
        <el-divider content-position="left">
          <el-icon><Link /></el-icon> 字段映射配置
        </el-divider>
        
        <el-alert type="info" :closable="false" style="margin-bottom: 15px;">
          <template #title>配置人力系统表单字段与OA系统表单字段的对应关系，左侧为人力系统字段名，右侧为OA系统字段名</template>
        </el-alert>
        
        <div class="field-mapping-container">
          <div class="field-mapping-header">
            <span>人力系统字段</span>
            <span></span>
            <span>OA系统字段</span>
            <span>操作</span>
          </div>
          <div v-for="(item, index) in fieldMappingList" :key="index" class="field-mapping-row">
            <el-input v-model="item.hrField" placeholder="人力字段名" size="small" />
            <el-icon class="mapping-arrow"><Right /></el-icon>
            <el-input v-model="item.oaField" placeholder="OA字段名" size="small" />
            <el-button type="danger" text size="small" @click="removeFieldMapping(index)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
          <el-button type="primary" text @click="addFieldMapping" style="margin-top: 10px;">
            <el-icon><Plus /></el-icon> 添加字段映射
          </el-button>
        </div>
        
        <el-divider content-position="left">JSON预览</el-divider>
        <el-input v-model="fieldMappingJson" type="textarea" :rows="3" readonly 
                  placeholder="字段映射JSON将在此显示" />
      </el-form>
      <template #footer>
        <el-button @click="mappingDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmitMapping">保存</el-button>
      </template>
    </el-dialog>

    <!-- 审批进度弹窗（实时展示本地+OA审批状态） -->
    <el-dialog v-model="progressDialogVisible" title="审批进度" width="900px" destroy-on-close>
      <div class="progress-container" v-loading="progressLoading">
        <!-- 基本信息 -->
        <el-descriptions :column="3" border class="progress-info">
          <el-descriptions-item label="流程标题" :span="3">{{ progressData.instance?.title }}</el-descriptions-item>
          <el-descriptions-item label="流程类型">{{ progressData.instance?.workflowName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="申请人">{{ progressData.instance?.applicantName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="申请时间">{{ progressData.instance?.createTime }}</el-descriptions-item>
        </el-descriptions>

        <!-- 状态概览 -->
        <div class="status-overview">
          <div class="status-card local">
            <div class="status-label">本地审批状态</div>
            <el-tag :type="statusTagType[progressData.instance?.status]" size="large">
              {{ statusMap[progressData.instance?.status] || '-' }}
            </el-tag>
          </div>
          <div class="status-arrow">
            <el-icon><Right /></el-icon>
            <span>同步</span>
            <el-icon><Right /></el-icon>
          </div>
          <div class="status-card oa">
            <div class="status-label">OA审批状态</div>
            <el-tag v-if="progressData.syncInfo?.oaStatus" :type="statusTagType[progressData.syncInfo?.oaStatus]" size="large">
              {{ statusMap[progressData.syncInfo?.oaStatus] || progressData.syncInfo?.oaStatus }}
            </el-tag>
            <el-tag v-else type="info" size="large">{{ progressData.syncInfo ? '待OA审批' : '未同步OA' }}</el-tag>
          </div>
        </div>

        <!-- 同步状态 -->
        <div class="sync-status" v-if="progressData.syncInfo">
          <el-alert :type="progressData.syncInfo.syncStatus === 'synced' ? 'success' : progressData.syncInfo.syncStatus === 'failed' ? 'error' : 'warning'" :closable="false">
            <template #title>
              <span>OA同步状态：{{ syncStatusMap[progressData.syncInfo.syncStatus] }}</span>
              <span v-if="progressData.syncInfo.lastSyncTime" class="sync-time">（最后同步：{{ progressData.syncInfo.lastSyncTime }}）</span>
            </template>
            <span v-if="progressData.syncInfo.syncMessage">{{ progressData.syncInfo.syncMessage }}</span>
          </el-alert>
        </div>

        <!-- 审批流程图 -->
        <div class="approval-flow">
          <h4>审批流程</h4>
          <div class="flow-steps">
            <el-steps :active="currentApprovalStep" finish-status="success" align-center>
              <el-step title="提交申请" :description="progressData.instance?.createTime" />
              <el-step v-for="(record, index) in mergedApprovalRecords" :key="index"
                :title="record.nodeName || record.oaNodeName || '审批'"
                :description="record.approverName"
                :status="getStepStatus(record)" />
              <el-step title="完成" :status="progressData.instance?.status === 'approved' ? 'success' : progressData.instance?.status === 'rejected' ? 'error' : 'wait'" />
            </el-steps>
          </div>
        </div>

        <!-- 详细审批记录 -->
        <div class="approval-records">
          <el-tabs v-model="recordTab">
            <el-tab-pane label="本地审批记录" name="local">
              <el-timeline v-if="progressData.localRecords?.length > 0">
                <el-timeline-item v-for="record in progressData.localRecords" :key="record.id"
                  :type="getTimelineType(record.action)" :timestamp="record.createTime" placement="top">
                  <el-card shadow="never" class="record-card">
                    <div class="record-header">
                      <span class="approver">{{ record.approverName }}</span>
                      <el-tag :type="getActionTagType(record.action)" size="small">{{ actionMap[record.action] || record.action }}</el-tag>
                    </div>
                    <div class="record-node" v-if="record.nodeName">节点：{{ record.nodeName }}</div>
                    <div class="record-comment" v-if="record.comment">意见：{{ record.comment }}</div>
                  </el-card>
                </el-timeline-item>
              </el-timeline>
              <el-empty v-else description="暂无本地审批记录" />
            </el-tab-pane>
            <el-tab-pane label="OA审批记录" name="oa">
              <el-timeline v-if="progressData.oaRecords?.length > 0">
                <el-timeline-item v-for="record in progressData.oaRecords" :key="record.id"
                  :type="getTimelineType(record.action)" :timestamp="record.approveTime" placement="top">
                  <el-card shadow="never" class="record-card">
                    <div class="record-header">
                      <span class="approver">{{ record.approverName }}</span>
                      <el-tag type="info" size="small">OA</el-tag>
                      <el-tag :type="getActionTagType(record.action)" size="small">{{ actionMap[record.action] || record.action }}</el-tag>
                    </div>
                    <div class="record-node" v-if="record.oaNodeName">OA节点：{{ record.oaNodeName }}</div>
                    <div class="record-dept" v-if="record.approverDept">部门：{{ record.approverDept }}</div>
                    <div class="record-comment" v-if="record.comment">意见：{{ record.comment }}</div>
                  </el-card>
                </el-timeline-item>
              </el-timeline>
              <el-empty v-else description="暂无OA审批记录" />
            </el-tab-pane>
          </el-tabs>
        </div>
      </div>

      <template #footer>
        <el-button @click="handleRefreshProgress" :loading="progressLoading">
          <el-icon><Refresh /></el-icon> 刷新进度
        </el-button>
        <el-button @click="progressDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Refresh, Right, Connection, Link, Delete, InfoFilled } from '@element-plus/icons-vue'
import request from '@/utils/request'

const router = useRouter()

const activeTab = ref('config')
const loading = ref(false)
const workflowList = ref([])

const workflowTypeMap = {
  entry: '入职审批',
  regular: '转正审批',
  leave: '离职审批',
  leave_request: '请假审批',
  transfer: '调岗审批'
}

const statusMap = {
  pending: '待审批',
  approved: '已通过',
  rejected: '已拒绝',
  returned: '已退回',
  withdrawn: '已撤回'
}

const statusTagType = {
  pending: 'warning',
  approved: 'success',
  rejected: 'danger',
  returned: 'info',
  withdrawn: 'info'
}

const syncStatusMap = {
  pending: '待同步',
  synced: '已同步',
  failed: '同步失败'
}

const syncStatusTagType = {
  pending: 'warning',
  synced: 'success',
  failed: 'danger'
}

const actionMap = {
  submit: '提交',
  approve: '通过',
  reject: '拒绝',
  return: '退回',
  transfer: '转办',
  withdraw: '撤回'
}

const approverTypeMap = {
  user: '指定用户',
  role: '指定角色',
  dept: '部门负责人',
  leader: '直属领导'
}

// 流程编辑相关
const workflowDialogVisible = ref(false)
const workflowDialogTitle = ref('')
const workflowFormRef = ref()
const workflowForm = reactive({
  id: null,
  workflowName: '',
  workflowCode: '',
  workflowType: '',
  businessType: '',
  description: '',
  status: 1
})
const workflowRules = {
  workflowName: [{ required: true, message: '请输入流程名称', trigger: 'blur' }],
  workflowCode: [{ required: true, message: '请输入流程编码', trigger: 'blur' }],
  workflowType: [{ required: true, message: '请选择流程类型', trigger: 'change' }]
}

// 节点配置相关
const nodeDialogVisible = ref(false)
const nodeLoading = ref(false)
const currentWorkflow = ref(null)
const nodeList = ref([])
const userList = ref([])
const roleList = ref([])

// 审批历史相关
const historyLoading = ref(false)
const historyList = ref([])
const historyTotal = ref(0)
const historyQuery = reactive({
  current: 1,
  size: 10,
  workflowType: '',
  status: '',
  keyword: ''
})

// OA配置相关
const oaLoading = ref(false)
const oaConfigList = ref([])
const oaConfigDialogVisible = ref(false)
const oaConfigDialogTitle = ref('')
const oaConfigFormRef = ref()
const oaConfigForm = reactive({
  id: null,
  oaName: '',
  oaCode: '',
  apiUrl: '',
  apiKey: '',
  apiSecret: '',
  callbackUrl: '',
  remark: '',
  status: 1
})
const oaConfigRules = {
  oaName: [{ required: true, message: '请输入OA名称', trigger: 'blur' }],
  oaCode: [{ required: true, message: '请输入OA编码', trigger: 'blur' }]
}

// 同步记录相关
const syncLoading = ref(false)
const syncRecordList = ref([])
const syncQuery = reactive({
  current: 1,
  size: 10,
  oaCode: '',
  syncStatus: ''
})

// 流程映射相关
const mappingLoading = ref(false)
const mappingList = ref([])
const mappingDialogVisible = ref(false)
const mappingDialogTitle = ref('')
const mappingFormRef = ref()
const mappingForm = reactive({
  id: null,
  hrWorkflowType: '',
  hrWorkflowName: '',
  oaProcessKey: '',
  oaProcessName: '',
  fieldMapping: '',
  status: 1,
  remark: ''
})
const mappingRules = {
  hrWorkflowType: [{ required: true, message: '请选择流程类型', trigger: 'change' }],
  hrWorkflowName: [{ required: true, message: '请输入流程名称', trigger: 'blur' }],
  oaProcessKey: [{ required: true, message: '请输入OA流程标识', trigger: 'blur' }]
}
const fieldMappingList = ref([])

// 字段映射JSON（计算属性）
const fieldMappingJson = computed(() => {
  if (fieldMappingList.value.length === 0) return ''
  const mapping = {}
  fieldMappingList.value.forEach(item => {
    if (item.hrField && item.oaField) {
      mapping[item.hrField] = item.oaField
    }
  })
  return JSON.stringify(mapping, null, 2)
})

// 审批进度相关
const progressDialogVisible = ref(false)
const progressLoading = ref(false)
const progressData = reactive({
  instance: null,
  localRecords: [],
  oaRecords: [],
  syncInfo: null
})
const recordTab = ref('local')
const currentInstanceId = ref(null)

// 钉钉宜搭相关
const dingTalkTesting = ref(false)
const dingTalkLoading = ref(false)
const dingTalkQuery = reactive({
  processInstanceId: ''
})
const dingTalkProcess = ref(null)

// 合并的审批记录（用于流程图展示）
const mergedApprovalRecords = computed(() => {
  const records = []
  if (progressData.localRecords) {
    records.push(...progressData.localRecords.filter(r => r.action !== 'submit'))
  }
  return records
})

// 当前审批步骤
const currentApprovalStep = computed(() => {
  if (!progressData.instance) return 0
  if (progressData.instance.status === 'approved' || progressData.instance.status === 'rejected') {
    return mergedApprovalRecords.value.length + 2
  }
  return mergedApprovalRecords.value.filter(r => r.action === 'approve').length + 1
})

// 加载流程列表
const loadWorkflows = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/workflow/list')
    workflowList.value = res.data || []
  } finally {
    loading.value = false
  }
}

// 加载审批历史
const loadHistory = async () => {
  historyLoading.value = true
  try {
    const res = await request.get('/system/workflow/history/page', { params: historyQuery })
    historyList.value = res.data?.records || []
    historyTotal.value = res.data?.total || 0
  } finally {
    historyLoading.value = false
  }
}

// 加载用户和角色列表
const loadUsersAndRoles = async () => {
  try {
    const [userRes, roleRes] = await Promise.all([
      request.get('/system/user/list'),
      request.get('/system/role/list')
    ])
    userList.value = userRes.data || []
    roleList.value = roleRes.data || []
  } catch (e) {
    console.error('加载用户和角色失败', e)
  }
}

const handleTabChange = (tab) => {
  if (tab === 'history') {
    loadHistory()
  } else if (tab === 'oa') {
    loadOaConfigs()
    loadMappings()
    loadSyncRecords()
  }
}

// 加载OA配置列表
const loadOaConfigs = async () => {
  oaLoading.value = true
  try {
    const res = await request.get('/oa/config/list')
    oaConfigList.value = res.data || []
  } finally {
    oaLoading.value = false
  }
}

// 加载同步记录
const loadSyncRecords = async () => {
  syncLoading.value = true
  try {
    const res = await request.get('/oa/sync/page', { params: syncQuery })
    syncRecordList.value = res.data?.records || []
  } finally {
    syncLoading.value = false
  }
}

// 新增OA配置
const handleAddOaConfig = () => {
  oaConfigDialogTitle.value = '新增OA配置'
  Object.assign(oaConfigForm, {
    id: null,
    oaName: '',
    oaCode: '',
    apiUrl: '',
    apiKey: '',
    apiSecret: '',
    callbackUrl: '',
    remark: '',
    status: 1
  })
  oaConfigDialogVisible.value = true
}

// 编辑OA配置
const handleEditOaConfig = (row) => {
  oaConfigDialogTitle.value = '编辑OA配置'
  Object.assign(oaConfigForm, row)
  oaConfigDialogVisible.value = true
}

// 提交OA配置
const handleSubmitOaConfig = async () => {
  const valid = await oaConfigFormRef.value.validate().catch(() => false)
  if (!valid) return
  
  await request.post('/oa/config', oaConfigForm)
  ElMessage.success('保存成功')
  oaConfigDialogVisible.value = false
  loadOaConfigs()
}

// 删除OA配置
const handleDeleteOaConfig = (row) => {
  ElMessageBox.confirm('确定要删除该OA配置吗？', '提示', { type: 'warning' }).then(async () => {
    await request.delete(`/oa/config/${row.id}`)
    ElMessage.success('删除成功')
    loadOaConfigs()
  })
}

// OA状态变更
const handleOaStatusChange = async (row) => {
  try {
    await request.post('/oa/config', { id: row.id, status: row.status })
    ElMessage.success('状态更新成功')
  } catch (e) {
    row.status = row.status === 1 ? 0 : 1
  }
}

// ==================== 流程映射相关方法 ====================

// 加载流程映射列表
const loadMappings = async () => {
  mappingLoading.value = true
  try {
    const res = await request.get('/oa/mapping/list')
    mappingList.value = res.data || []
  } finally {
    mappingLoading.value = false
  }
}

// 获取字段映射数量
const getFieldMappingCount = (json) => {
  try {
    const obj = JSON.parse(json)
    return Object.keys(obj).length
  } catch {
    return 0
  }
}

// 新增映射
const handleAddMapping = () => {
  mappingDialogTitle.value = '新增流程映射'
  Object.assign(mappingForm, {
    id: null,
    hrWorkflowType: '',
    hrWorkflowName: '',
    oaProcessKey: '',
    oaProcessName: '',
    fieldMapping: '',
    status: 1,
    remark: ''
  })
  fieldMappingList.value = []
  mappingDialogVisible.value = true
}

// 编辑映射
const handleEditMapping = (row) => {
  mappingDialogTitle.value = '编辑流程映射'
  Object.assign(mappingForm, row)
  // 解析字段映射JSON
  fieldMappingList.value = []
  if (row.fieldMapping) {
    try {
      const mapping = JSON.parse(row.fieldMapping)
      Object.entries(mapping).forEach(([hrField, oaField]) => {
        fieldMappingList.value.push({ hrField, oaField })
      })
    } catch (e) {
      console.error('解析字段映射失败', e)
    }
  }
  mappingDialogVisible.value = true
}

// 流程类型变更
const handleWorkflowTypeChange = (val) => {
  mappingForm.hrWorkflowName = workflowTypeMap[val] || ''
}

// 添加字段映射行
const addFieldMapping = () => {
  fieldMappingList.value.push({ hrField: '', oaField: '' })
}

// 删除字段映射行
const removeFieldMapping = (index) => {
  fieldMappingList.value.splice(index, 1)
}

// 提交映射配置
const handleSubmitMapping = async () => {
  const valid = await mappingFormRef.value.validate().catch(() => false)
  if (!valid) return
  
  // 构建字段映射JSON
  const mapping = {}
  fieldMappingList.value.forEach(item => {
    if (item.hrField && item.oaField) {
      mapping[item.hrField] = item.oaField
    }
  })
  mappingForm.fieldMapping = Object.keys(mapping).length > 0 ? JSON.stringify(mapping) : ''
  
  await request.post('/oa/mapping', mappingForm)
  ElMessage.success('保存成功')
  mappingDialogVisible.value = false
  loadMappings()
}

// 删除映射
const handleDeleteMapping = (row) => {
  ElMessageBox.confirm('确定要删除该流程映射配置吗？', '提示', { type: 'warning' }).then(async () => {
    await request.delete(`/oa/mapping/${row.id}`)
    ElMessage.success('删除成功')
    loadMappings()
  })
}

// 映射状态变更
const handleMappingStatusChange = async (row) => {
  try {
    await request.post('/oa/mapping', { id: row.id, status: row.status })
    ElMessage.success('状态更新成功')
  } catch (e) {
    row.status = row.status === 1 ? 0 : 1
  }
}

// 重试同步
const handleRetrySync = async (row) => {
  await request.post(`/oa/sync/retry/${row.id}`)
  ElMessage.success('已发起重试')
  loadSyncRecords()
}

// 查看审批进度
const handleViewProgress = async (row) => {
  currentInstanceId.value = row.id
  progressDialogVisible.value = true
  await loadProgressData()
}

// 加载审批进度数据
const loadProgressData = async () => {
  if (!currentInstanceId.value) return
  progressLoading.value = true
  try {
    const res = await request.get(`/oa/progress/${currentInstanceId.value}`)
    Object.assign(progressData, res.data || {})
  } finally {
    progressLoading.value = false
  }
}

// 刷新进度
const handleRefreshProgress = () => {
  loadProgressData()
}

// 获取步骤状态
const getStepStatus = (record) => {
  if (record.action === 'approve') return 'success'
  if (record.action === 'reject') return 'error'
  return 'process'
}

// 获取时间线类型
const getTimelineType = (action) => {
  if (action === 'approve') return 'success'
  if (action === 'reject') return 'danger'
  if (action === 'submit') return 'primary'
  return 'warning'
}

// 获取动作标签类型
const getActionTagType = (action) => {
  if (action === 'approve') return 'success'
  if (action === 'reject') return 'danger'
  if (action === 'submit') return 'primary'
  return 'warning'
}

// 新增流程 - 跳转到设计页面
const handleAddWorkflow = () => {
  router.push('/system/workflow/design')
}

// 设计流程 - 跳转到设计页面编辑
const handleDesign = (row) => {
  router.push(`/system/workflow/design?id=${row.id}`)
}

// 编辑流程（弹窗方式，保留备用）
const handleEditWorkflow = (row) => {
  workflowDialogTitle.value = '编辑流程'
  Object.assign(workflowForm, row)
  workflowDialogVisible.value = true
}

// 提交流程
const handleSubmitWorkflow = async () => {
  const valid = await workflowFormRef.value.validate().catch(() => false)
  if (!valid) return
  
  if (workflowForm.id) {
    await request.put('/system/workflow', workflowForm)
  } else {
    await request.post('/system/workflow', workflowForm)
  }
  ElMessage.success('操作成功')
  workflowDialogVisible.value = false
  loadWorkflows()
}

// 删除流程
const handleDeleteWorkflow = (row) => {
  ElMessageBox.confirm('删除流程将同时删除其所有节点配置，确定要删除吗？', '提示', { type: 'warning' }).then(async () => {
    await request.delete(`/system/workflow/${row.id}`)
    ElMessage.success('删除成功')
    loadWorkflows()
  })
}

// 状态变更
const handleStatusChange = async (row) => {
  try {
    await request.put('/system/workflow', { id: row.id, status: row.status })
    ElMessage.success('状态更新成功')
  } catch (e) {
    row.status = row.status === 1 ? 0 : 1
  }
}

// 配置节点
const handleConfigNodes = async (row) => {
  currentWorkflow.value = row
  nodeLoading.value = true
  nodeDialogVisible.value = true
  
  await loadUsersAndRoles()
  
  try {
    const res = await request.get(`/system/workflow/${row.id}/nodes`)
    nodeList.value = (res.data || []).map(n => ({
      ...n,
      editing: false,
      approverIdList: n.approverIds ? n.approverIds.split(',').map(id => parseInt(id)) : []
    }))
  } finally {
    nodeLoading.value = false
  }
}

// 添加节点
const handleAddNode = () => {
  nodeList.value.push({
    id: null,
    workflowId: currentWorkflow.value.id,
    nodeName: '',
    nodeType: 'approve',
    approverType: 'user',
    approverIds: '',
    approverNames: '',
    approverIdList: [],
    isRequired: 1,
    status: 1,
    editing: true
  })
}

// 编辑节点
const handleEditNode = (row) => {
  row._backup = { ...row }
  row.editing = true
}

// 取消编辑
const handleCancelEdit = (row, index) => {
  if (row.id) {
    Object.assign(row, row._backup)
    row.editing = false
  } else {
    nodeList.value.splice(index, 1)
  }
}

// 审批人类型变更
const handleApproverTypeChange = (row) => {
  row.approverIdList = []
  row.approverIds = ''
  row.approverNames = ''
}

// 审批人选择变更
const handleApproverChange = (row, val) => {
  row.approverIds = val.join(',')
  if (row.approverType === 'user') {
    row.approverNames = val.map(id => userList.value.find(u => u.id === id)?.realName).filter(Boolean).join(',')
  } else if (row.approverType === 'role') {
    row.approverNames = val.map(id => roleList.value.find(r => r.id === id)?.roleName).filter(Boolean).join(',')
  }
}

// 保存节点
const handleSaveNode = async (row) => {
  if (!row.nodeName) {
    ElMessage.warning('请输入节点名称')
    return
  }
  
  const data = {
    id: row.id,
    workflowId: row.workflowId,
    nodeName: row.nodeName,
    nodeType: row.nodeType,
    approverType: row.approverType,
    approverIds: row.approverIds,
    approverNames: row.approverNames,
    isRequired: row.isRequired,
    status: row.status,
    sortOrder: nodeList.value.indexOf(row) + 1
  }
  
  await request.post('/system/workflow/node', data)
  ElMessage.success('保存成功')
  
  // 重新加载节点列表
  const res = await request.get(`/system/workflow/${currentWorkflow.value.id}/nodes`)
  nodeList.value = (res.data || []).map(n => ({
    ...n,
    editing: false,
    approverIdList: n.approverIds ? n.approverIds.split(',').map(id => parseInt(id)) : []
  }))
}

// 删除节点
const handleDeleteNode = (row, index) => {
  if (row.id) {
    ElMessageBox.confirm('确定要删除该节点吗？', '提示', { type: 'warning' }).then(async () => {
      await request.delete(`/system/workflow/node/${row.id}`)
      ElMessage.success('删除成功')
      nodeList.value.splice(index, 1)
    })
  } else {
    nodeList.value.splice(index, 1)
  }
}

// 测试钉钉连接
const testDingTalkConnection = async () => {
  dingTalkTesting.value = true
  try {
    const res = await request.get('/dingtalk/test')
    if (res.code === 200) {
      ElMessage.success(res.data || '钉钉连接成功')
    } else {
      ElMessage.error(res.msg || '连接失败')
    }
  } catch (e) {
    ElMessage.error('连接失败: ' + (e.message || '未知错误'))
  } finally {
    dingTalkTesting.value = false
  }
}

// 查询钉钉审批流
const queryDingTalkProcess = async () => {
  if (!dingTalkQuery.processInstanceId) {
    ElMessage.warning('请输入钉钉审批实例ID')
    return
  }
  dingTalkLoading.value = true
  try {
    const res = await request.get(`/dingtalk/process/instance/${dingTalkQuery.processInstanceId}`)
    if (res.code === 200 && res.data) {
      dingTalkProcess.value = res.data
      ElMessage.success('查询成功')
    } else {
      ElMessage.error(res.msg || '查询失败')
      dingTalkProcess.value = null
    }
  } catch (e) {
    ElMessage.error('查询失败: ' + (e.message || '未知错误'))
    dingTalkProcess.value = null
  } finally {
    dingTalkLoading.value = false
  }
}

// 钉钉状态相关辅助函数
const getDingTalkStatusType = (status) => {
  const map = {
    'NEW': 'info',
    'RUNNING': 'warning', 
    'TERMINATED': 'danger',
    'COMPLETED': 'success',
    'CANCELED': 'info'
  }
  return map[status] || 'info'
}

const getDingTalkStatusText = (status) => {
  const map = {
    'NEW': '新建',
    'RUNNING': '审批中',
    'TERMINATED': '已终止',
    'COMPLETED': '已完成',
    'CANCELED': '已取消'
  }
  return map[status] || status
}

const getTaskTimelineType = (task) => {
  if (task.taskResult === 'AGREE' || task.operationResult === 'AGREE') return 'success'
  if (task.taskResult === 'REFUSE' || task.operationResult === 'REFUSE') return 'danger'
  if (task.taskStatus === 'RUNNING') return 'primary'
  return 'info'
}

const getTaskStatusType = (task) => {
  if (task.taskResult === 'AGREE' || task.operationResult === 'AGREE') return 'success'
  if (task.taskResult === 'REFUSE' || task.operationResult === 'REFUSE') return 'danger'
  if (task.taskStatus === 'RUNNING') return 'warning'
  return 'info'
}

const getTaskStatusText = (task) => {
  if (task.taskResult === 'AGREE' || task.operationResult === 'AGREE') return '已同意'
  if (task.taskResult === 'REFUSE' || task.operationResult === 'REFUSE') return '已拒绝'
  if (task.taskStatus === 'RUNNING') return '审批中'
  if (task.taskStatus === 'COMPLETED') return '已完成'
  if (task.operationType === 'START_PROCESS_INSTANCE') return '发起申请'
  return task.taskStatus || task.operationType || '待审批'
}

onMounted(() => {
  loadWorkflows()
})
</script>

<style scoped>
.table-toolbar {
  margin-bottom: 15px;
}

.node-config-header {
  margin-bottom: 15px;
}

.text-gray {
  color: #909399;
  font-size: 12px;
}

.section-title {
  margin: 25px 0 15px;
  padding-top: 15px;
  border-top: 1px solid #ebeef5;
}

.section-title h4 {
  margin: 0;
  color: #303133;
}

.pagination-container {
  margin-top: 15px;
  display: flex;
  justify-content: flex-end;
}

/* 审批进度样式 */
.progress-container {
  min-height: 300px;
}

.progress-info {
  margin-bottom: 20px;
}

.status-overview {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 30px;
  padding: 20px;
  background: #f5f7fa;
  border-radius: 8px;
  margin-bottom: 20px;
}

.status-card {
  text-align: center;
  padding: 15px 30px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.status-card.local {
  border-left: 4px solid #409eff;
}

.status-card.oa {
  border-left: 4px solid #67c23a;
}

.status-label {
  font-size: 13px;
  color: #909399;
  margin-bottom: 10px;
}

.status-arrow {
  display: flex;
  align-items: center;
  gap: 5px;
  color: #c0c4cc;
  font-size: 12px;
}

.status-arrow .el-icon {
  font-size: 16px;
}

.sync-status {
  margin-bottom: 20px;
}

.sync-time {
  margin-left: 10px;
  color: #909399;
  font-size: 12px;
}

.approval-flow {
  margin-bottom: 20px;
}

.approval-flow h4 {
  margin: 0 0 15px;
  color: #303133;
}

.flow-steps {
  padding: 20px;
  background: #fafafa;
  border-radius: 8px;
}

.approval-records {
  margin-top: 20px;
}

.record-card {
  padding: 10px !important;
}

.record-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.record-header .approver {
  font-weight: 600;
  color: #303133;
}

.record-node,
.record-dept {
  color: #909399;
  font-size: 12px;
  margin-bottom: 4px;
}

.record-comment {
  color: #606266;
  font-size: 13px;
  padding: 8px;
  background: #f5f7fa;
  border-radius: 4px;
  margin-top: 8px;
}

/* 钉钉审批流样式 */
.dingtalk-section {
  background: #f8fafc;
  border-radius: 8px;
  padding: 20px;
  margin-bottom: 20px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 15px;
}

.section-header h4 {
  margin: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #303133;
}

.dingtalk-query {
  display: flex;
  align-items: center;
  margin-bottom: 15px;
}

.dingtalk-flow {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  margin-top: 15px;
  border: 1px solid #e4e7ed;
}

.task-card {
  padding: 10px !important;
}

.task-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 5px;
}

.task-name {
  font-weight: 600;
  color: #303133;
}

.task-info {
  font-size: 12px;
  color: #909399;
}

.task-remark {
  display: block;
  margin-top: 5px;
  padding: 5px 8px;
  background: #f5f7fa;
  border-radius: 4px;
}

/* 流程映射样式 */
.section-title {
  margin: 20px 0 15px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.section-title h4 {
  margin: 0;
  display: flex;
  align-items: center;
  gap: 6px;
  color: #303133;
  font-size: 16px;
}

.section-desc {
  font-size: 12px;
  color: #909399;
}

.field-mapping-container {
  background: #f8fafc;
  border-radius: 8px;
  padding: 15px;
}

.field-mapping-header {
  display: grid;
  grid-template-columns: 1fr 40px 1fr 60px;
  gap: 10px;
  padding-bottom: 10px;
  border-bottom: 1px solid #e4e7ed;
  margin-bottom: 10px;
  font-weight: 600;
  color: #606266;
  font-size: 13px;
}

.field-mapping-row {
  display: grid;
  grid-template-columns: 1fr 40px 1fr 60px;
  gap: 10px;
  align-items: center;
  margin-bottom: 8px;
}

.mapping-arrow {
  text-align: center;
  color: #409eff;
  font-size: 18px;
}
</style>
