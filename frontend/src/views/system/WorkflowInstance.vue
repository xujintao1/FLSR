<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <el-button @click="goBack" :icon="ArrowLeft">返回</el-button>
          <span class="title">流程详情</span>
          <div>
            <el-button v-if="instance?.status === 'pending' && isApprover" type="primary" @click="showApprovalDialog">审批</el-button>
            <el-button v-if="instance?.status === 'pending' && isApplicant" type="warning" @click="handleWithdraw">撤回</el-button>
          </div>
        </div>
      </template>

      <div class="instance-detail" v-loading="loading">
        <!-- 基本信息 -->
        <el-descriptions title="申请信息" :column="3" border>
          <el-descriptions-item label="申请标题">{{ instance?.title }}</el-descriptions-item>
          <el-descriptions-item label="流程类型">{{ instance?.workflowName }}</el-descriptions-item>
          <el-descriptions-item label="当前状态">
            <el-tag :type="getStatusType(instance?.status)" size="small">
              {{ getStatusLabel(instance?.status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="申请人">{{ instance?.applicantName }}</el-descriptions-item>
          <el-descriptions-item label="申请时间">{{ formatTime(instance?.createTime) }}</el-descriptions-item>
          <el-descriptions-item label="当前节点">{{ instance?.currentNodeName || '-' }}</el-descriptions-item>
        </el-descriptions>

        <!-- 表单数据 -->
        <div class="section" v-if="formData && Object.keys(formData).length > 0">
          <h3>申请内容</h3>
          <el-descriptions :column="2" border>
            <el-descriptions-item v-for="(value, key) in formData" :key="key" :label="key">
              {{ value }}
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <!-- 审批流程图 -->
        <div class="section">
          <h3>审批流程</h3>
          <div class="flow-timeline">
            <el-timeline>
              <el-timeline-item
                v-for="(record, index) in records"
                :key="index"
                :type="getTimelineType(record.action)"
                :timestamp="formatTime(record.createTime)"
                placement="top"
              >
                <el-card shadow="hover">
                  <div class="record-header">
                    <span class="record-node">{{ record.nodeName || '系统' }}</span>
                    <el-tag :type="getActionType(record.action)" size="small">{{ getActionLabel(record.action) }}</el-tag>
                  </div>
                  <div class="record-approver">{{ record.approverName }}</div>
                  <div class="record-comment" v-if="record.comment">{{ record.comment }}</div>
                </el-card>
              </el-timeline-item>
            </el-timeline>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 审批弹窗 -->
    <el-dialog v-model="approvalDialogVisible" title="审批处理" width="500px">
      <el-form :model="approvalForm" label-width="80px">
        <el-form-item label="审批意见">
          <el-input v-model="approvalForm.comment" type="textarea" :rows="3" placeholder="请输入审批意见" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="approvalDialogVisible = false">取消</el-button>
        <el-button type="info" @click="showTransferDialog">转办</el-button>
        <el-button type="warning" @click="doReturn">退回</el-button>
        <el-button type="danger" @click="doReject">拒绝</el-button>
        <el-button type="primary" @click="doApprove">通过</el-button>
      </template>
    </el-dialog>

    <!-- 转办弹窗 -->
    <el-dialog v-model="transferDialogVisible" title="转办" width="400px">
      <el-form :model="transferForm" label-width="80px">
        <el-form-item label="转办给">
          <el-select v-model="transferForm.toUserId" placeholder="请选择" filterable style="width: 100%">
            <el-option v-for="u in userList" :key="u.id" :label="u.realName" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="转办原因">
          <el-input v-model="transferForm.comment" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="doTransfer">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { useUserStore } from '@/utils/store'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const currentUser = computed(() => userStore.user)

const loading = ref(false)
const instance = ref(null)
const records = ref([])
const formData = ref({})
const userList = ref([])

const approvalDialogVisible = ref(false)
const transferDialogVisible = ref(false)

const approvalForm = reactive({ comment: '' })
const transferForm = reactive({ toUserId: null, comment: '' })

const isApplicant = computed(() => instance.value?.applicantId === currentUser.value?.id)
const isApprover = computed(() => {
  // 简单判断：当前用户是否在待办列表中（可以根据实际需求完善）
  return true
})

const goBack = () => {
  router.push('/system/workflow/todo')
}

const loadInstance = async () => {
  loading.value = true
  try {
    const id = route.query.id
    const res = await request.get(`/workflow/approval/instance/${id}`)
    instance.value = res.data
    
    // 解析表单数据
    if (instance.value?.formData) {
      try {
        formData.value = JSON.parse(instance.value.formData)
      } catch (e) {
        formData.value = {}
      }
    }
    
    // 加载审批记录
    const recordsRes = await request.get(`/workflow/approval/instance/${id}/records`)
    records.value = recordsRes.data || []
  } catch (e) {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

const loadUserList = async () => {
  try {
    const res = await request.get('/system/user/list')
    userList.value = res.data || []
  } catch (e) {}
}

const getStatusType = (status) => {
  const map = { pending: 'warning', approved: 'success', rejected: 'danger', withdrawn: 'info' }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = { pending: '待审批', approved: '已通过', rejected: '已拒绝', withdrawn: '已撤回', returned: '已退回' }
  return map[status] || status
}

const getActionType = (action) => {
  const map = { submit: 'primary', approve: 'success', reject: 'danger', return: 'warning', transfer: 'info', withdraw: 'info' }
  return map[action] || 'info'
}

const getActionLabel = (action) => {
  const map = { submit: '提交', approve: '通过', reject: '拒绝', return: '退回', transfer: '转办', withdraw: '撤回' }
  return map[action] || action
}

const getTimelineType = (action) => {
  const map = { submit: 'primary', approve: 'success', reject: 'danger', return: 'warning' }
  return map[action] || ''
}

const formatTime = (time) => {
  if (!time) return '-'
  return time.replace('T', ' ').substring(0, 16)
}

const showApprovalDialog = () => {
  approvalForm.comment = ''
  approvalDialogVisible.value = true
}

const showTransferDialog = () => {
  approvalDialogVisible.value = false
  transferForm.toUserId = null
  transferForm.comment = ''
  transferDialogVisible.value = true
}

const doApprove = async () => {
  try {
    await request.post('/workflow/approval/approve', {
      instanceId: instance.value.id,
      approverId: currentUser.value.id,
      comment: approvalForm.comment || '同意'
    })
    ElMessage.success('审批通过')
    approvalDialogVisible.value = false
    loadInstance()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const doReject = async () => {
  if (!approvalForm.comment) {
    ElMessage.warning('请输入拒绝原因')
    return
  }
  try {
    await request.post('/workflow/approval/reject', {
      instanceId: instance.value.id,
      approverId: currentUser.value.id,
      comment: approvalForm.comment
    })
    ElMessage.success('已拒绝')
    approvalDialogVisible.value = false
    loadInstance()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const doReturn = async () => {
  try {
    await request.post('/workflow/approval/return', {
      instanceId: instance.value.id,
      approverId: currentUser.value.id,
      comment: approvalForm.comment || '退回'
    })
    ElMessage.success('已退回')
    approvalDialogVisible.value = false
    loadInstance()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const doTransfer = async () => {
  if (!transferForm.toUserId) {
    ElMessage.warning('请选择转办人')
    return
  }
  try {
    await request.post('/workflow/approval/transfer', {
      instanceId: instance.value.id,
      fromUserId: currentUser.value.id,
      toUserId: transferForm.toUserId,
      comment: transferForm.comment
    })
    ElMessage.success('已转办')
    transferDialogVisible.value = false
    loadInstance()
  } catch (e) {
    ElMessage.error('转办失败')
  }
}

const handleWithdraw = async () => {
  await ElMessageBox.confirm('确定撤回此申请吗？', '提示', { type: 'warning' })
  try {
    await request.post('/workflow/approval/withdraw', {
      instanceId: instance.value.id,
      applicantId: currentUser.value.id
    })
    ElMessage.success('已撤回')
    loadInstance()
  } catch (e) {
    ElMessage.error('撤回失败')
  }
}

onMounted(() => {
  loadInstance()
  loadUserList()
})
</script>

<style scoped>
.page-container {
  padding: 16px;
  background: #f5f7fa;
  min-height: calc(100vh - 32px);
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.card-header .title {
  font-size: 16px;
  font-weight: bold;
}
.section {
  margin-top: 24px;
}
.section h3 {
  margin-bottom: 16px;
  font-size: 15px;
  color: #303133;
}
.flow-timeline {
  padding: 20px;
  background: #fafafa;
  border-radius: 8px;
}
.record-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.record-node {
  font-weight: bold;
  color: #409eff;
}
.record-approver {
  color: #606266;
  margin-bottom: 4px;
}
.record-comment {
  color: #909399;
  font-size: 13px;
}
</style>
