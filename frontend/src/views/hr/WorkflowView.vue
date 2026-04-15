<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <el-button @click="goBack" :icon="ArrowLeft">返回</el-button>
          <span class="title">流程详情</span>
        </div>
      </template>

      <div v-loading="loading">
        <!-- 流程基本信息 -->
        <el-descriptions :column="3" border v-if="instance">
          <el-descriptions-item label="流程标题">{{ instance.title }}</el-descriptions-item>
          <el-descriptions-item label="流程类型">{{ typeMap[instance.workflowType] }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusType[instance.status]">{{ statusMap[instance.status] }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="申请人">{{ instance.applicantName }}</el-descriptions-item>
          <el-descriptions-item label="申请部门">{{ instance.deptName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="发起时间">{{ instance.createTime }}</el-descriptions-item>
        </el-descriptions>

        <!-- OA同步信息 -->
        <div class="sync-section" v-if="syncInfo">
          <h4>OA同步状态</h4>
          <el-descriptions :column="3" border>
            <el-descriptions-item label="OA流程ID">{{ syncInfo.oaInstanceId || '-' }}</el-descriptions-item>
            <el-descriptions-item label="OA状态">
              <el-tag v-if="syncInfo.oaStatus" :type="getOaStatusType(syncInfo.oaStatus)">
                {{ getOaStatusName(syncInfo.oaStatus) }}
              </el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item label="同步状态">
              <el-tag :type="getSyncStatusType(syncInfo.syncStatus)">
                {{ getSyncStatusName(syncInfo.syncStatus) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="最后同步时间">{{ syncInfo.lastSyncTime || '-' }}</el-descriptions-item>
            <el-descriptions-item label="同步消息" :span="2">{{ syncInfo.syncMessage || '-' }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <!-- 审批进度 - 横向（优先使用OA实际进度） -->
        <div class="timeline-section">
          <h4>审批进度</h4>
          <div v-if="oaTasks.length > 0" class="approval-timeline-horizontal">
            <div v-for="(task, idx) in oaTasks" :key="idx" class="approval-step">
              <div class="step-icon" :class="getTaskIconClass(task)"></div>
              <div class="step-content">
                <div class="step-name">{{ task.taskName }}</div>
                <div class="step-operator">{{ task.assigneeName || '-' }}</div>
                <div class="step-result" :class="getTaskResultClass(task)">
                  {{ task.statusName }}
                </div>
                <div class="step-time">{{ task.completeTime || task.createTime }}</div>
                <div v-if="task.comment" class="step-comment">{{ task.comment }}</div>
              </div>
              <div v-if="idx < oaTasks.length - 1" class="step-arrow">
                <el-icon><ArrowRight /></el-icon>
              </div>
            </div>
          </div>
          <div v-else-if="approvalRecords.length > 0" class="approval-timeline-horizontal">
            <div v-for="(record, idx) in approvalRecords" :key="idx" class="approval-step">
              <div class="step-icon" :class="getRecordIconClass(record)"></div>
              <div class="step-content">
                <div class="step-name">{{ record.nodeName }}</div>
                <div class="step-operator">{{ record.approverName }}</div>
                <div class="step-result" :class="getRecordResultClass(record)">
                  {{ getActionName(record.action) }}
                </div>
                <div class="step-time">{{ record.createTime }}</div>
                <div v-if="record.comment" class="step-comment">{{ record.comment }}</div>
              </div>
              <div v-if="idx < approvalRecords.length - 1" class="step-arrow">
                <el-icon><ArrowRight /></el-icon>
              </div>
            </div>
          </div>
          <el-empty v-else description="暂无审批记录" :image-size="60" />
        </div>

        <!-- 表单数据 -->
        <div class="form-section" v-if="formData">
          <h4>表单数据</h4>
          <el-descriptions :column="2" border>
            <el-descriptions-item v-for="(value, key) in formData" :key="key" :label="getFieldLabel(key)">
              {{ formatFieldValue(value) }}
            </el-descriptions-item>
          </el-descriptions>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, ArrowRight } from '@element-plus/icons-vue'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const instance = ref(null)
const syncInfo = ref(null)
const localRecords = ref([])
const oaRecords = ref([])
const formData = ref(null)

const typeMap = { entry: '入职', regular: '转正', renewal: '续签', transfer: '调转', leave: '离职', resign: '离职' }
const statusMap = { pending: '审批中', approved: '已通过', rejected: '已拒绝' }
const statusType = { pending: 'warning', approved: 'success', rejected: 'danger' }

// 合并本地和OA审批记录
const approvalRecords = computed(() => {
  const all = [...localRecords.value, ...oaRecords.value]
  return all.sort((a, b) => new Date(a.createTime || a.approveTime) - new Date(b.createTime || b.approveTime))
})

const goBack = () => {
  router.back()
}

const oaTasks = ref([])

const loadData = async () => {
  const instanceId = route.query.id
  if (!instanceId) {
    ElMessage.error('缺少流程ID')
    return
  }

  loading.value = true
  try {
    // 1. 加载本地流程信息
    const res = await request.get(`/oa/progress/${instanceId}`)
    if (res.code === 200 && res.data) {
      instance.value = res.data.instance
      syncInfo.value = res.data.syncInfo
      localRecords.value = res.data.localRecords || []
      oaRecords.value = res.data.oaRecords || []
      
      // 解析表单数据
      if (instance.value?.formData) {
        try {
          formData.value = JSON.parse(instance.value.formData)
        } catch (e) {
          console.error('解析表单数据失败', e)
        }
      }
    }
    
    // 2. 加载OA系统的实际审批进度
    try {
      const oaRes = await request.get(`/oa/oa-progress/${instanceId}`)
      if (oaRes.code === 200 && oaRes.data) {
        oaTasks.value = oaRes.data.tasks || []
      }
    } catch (e) {
      console.log('获取OA审批进度失败，可能流程未同步到OA', e)
    }
  } catch (e) {
    console.error('加载流程详情失败', e)
    ElMessage.error('加载流程详情失败')
  } finally {
    loading.value = false
  }
}

// OA状态显示
const getOaStatusType = (status) => {
  const map = { pending: 'warning', approved: 'success', rejected: 'danger' }
  return map[status] || 'info'
}

const getOaStatusName = (status) => {
  const map = { pending: '审批中', approved: '已通过', rejected: '已拒绝' }
  return map[status] || status
}

// 同步状态显示
const getSyncStatusType = (status) => {
  const map = { pending: 'info', synced: 'success', failed: 'danger', callback_sent: 'success', callback_failed: 'warning' }
  return map[status] || 'info'
}

const getSyncStatusName = (status) => {
  const map = { pending: '待同步', synced: '已同步', failed: '同步失败', callback_sent: '回调成功', callback_failed: '回调失败' }
  return map[status] || status
}

// OA任务图标
const getTaskIconClass = (task) => {
  if (task.status === 1) return 'icon-success'  // 已同意
  if (task.status === 2) return 'icon-danger'   // 已拒绝
  return 'icon-pending'  // 待处理
}

const getTaskResultClass = (task) => {
  if (task.status === 1) return 'result-success'
  if (task.status === 2) return 'result-danger'
  return 'result-pending'
}

// 审批记录图标
const getRecordIconClass = (record) => {
  if (record.action === 'approved' || record.action === 'submit') return 'icon-success'
  if (record.action === 'rejected') return 'icon-danger'
  return 'icon-pending'
}

const getRecordResultClass = (record) => {
  if (record.action === 'approved' || record.action === 'submit') return 'result-success'
  if (record.action === 'rejected') return 'result-danger'
  return 'result-pending'
}

const getActionName = (action) => {
  const map = { submit: '提交', approved: '通过', rejected: '拒绝', transfer: '转交', withdraw: '撤回' }
  return map[action] || action || '待审批'
}

// 字段标签映射
const getFieldLabel = (key) => {
  const map = {
    name: '姓名', mobile: '手机号', entryDate: '入职日期', deptId: '部门',
    positionName: '岗位', contractNo: '合同编号', staffType: '人员类型',
    leaveEmpName: '离职人员', leaveDate: '离职日期', leaveReason: '离职原因'
  }
  return map[key] || key
}

const formatFieldValue = (value) => {
  if (value === null || value === undefined) return '-'
  if (typeof value === 'object') return JSON.stringify(value)
  return String(value)
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.page-container {
  padding: 20px;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 16px;
}

.title {
  font-size: 18px;
  font-weight: 600;
}

.sync-section, .timeline-section, .form-section {
  margin-top: 24px;
}

.sync-section h4, .timeline-section h4, .form-section h4 {
  margin: 0 0 16px 0;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  padding-bottom: 12px;
  border-bottom: 1px solid #ebeef5;
}

/* 横向审批流程 */
.approval-timeline-horizontal {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  gap: 0;
  overflow-x: auto;
  padding: 16px 0;
}

.approval-step {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.step-icon {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.step-icon.icon-success {
  background: linear-gradient(135deg, #52c41a 0%, #389e0d 100%);
  box-shadow: 0 4px 12px rgba(82, 196, 26, 0.35);
}

.step-icon.icon-success::after {
  content: '✓';
  color: #fff;
  font-size: 18px;
  font-weight: bold;
}

.step-icon.icon-danger {
  background: linear-gradient(135deg, #ff4d4f 0%, #cf1322 100%);
  box-shadow: 0 4px 12px rgba(255, 77, 79, 0.35);
}

.step-icon.icon-danger::after {
  content: '×';
  color: #fff;
  font-size: 20px;
  font-weight: bold;
}

.step-icon.icon-pending {
  background: #fff;
  border: 3px solid #faad14;
  box-shadow: 0 4px 12px rgba(250, 173, 20, 0.35);
}

.step-content {
  margin-left: 12px;
  text-align: left;
  min-width: 80px;
}

.step-name {
  font-weight: 600;
  font-size: 14px;
  color: #333;
  margin-bottom: 2px;
}

.step-operator {
  font-size: 13px;
  color: #666;
  margin-bottom: 2px;
}

.step-result {
  font-size: 13px;
  font-weight: 500;
  margin-bottom: 2px;
}

.step-result.result-success { color: #52c41a; }
.step-result.result-danger { color: #ff4d4f; }
.step-result.result-pending { color: #faad14; }

.step-time {
  font-size: 12px;
  color: #999;
}

.step-comment {
  font-size: 12px;
  color: #666;
  margin-top: 4px;
  font-style: italic;
}

.step-arrow {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  color: #c0c4cc;
  font-size: 20px;
}
</style>
