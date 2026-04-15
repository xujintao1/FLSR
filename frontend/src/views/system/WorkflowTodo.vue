<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <el-tabs v-model="activeTab" @tab-change="onTabChange">
            <el-tab-pane name="todo">
              <template #label>
                <el-badge :value="todoCount" :hidden="todoCount === 0" :max="99">
                  我的待办
                </el-badge>
              </template>
            </el-tab-pane>
            <el-tab-pane label="我的已办" name="done" />
            <el-tab-pane label="我的申请" name="applications" />
          </el-tabs>
        </div>
      </template>

      <!-- 筛选栏 -->
      <div class="filter-bar">
        <el-select v-model="filterType" placeholder="流程类型" clearable style="width: 150px" @change="loadData">
          <el-option label="全部" value="" />
          <el-option label="入职流程" value="entry" />
          <el-option label="转正流程" value="regular" />
          <el-option label="离职流程" value="resign" />
          <el-option label="招聘需求" value="recruit_demand" />
        </el-select>
        <el-select v-if="activeTab === 'applications'" v-model="filterStatus" placeholder="状态" clearable style="width: 120px; margin-left: 10px" @change="loadData">
          <el-option label="全部" value="" />
          <el-option label="待审批" value="pending" />
          <el-option label="已通过" value="approved" />
          <el-option label="已拒绝" value="rejected" />
          <el-option label="已撤回" value="withdrawn" />
        </el-select>
      </div>

      <!-- 待办/已办列表 -->
      <el-table v-if="activeTab !== 'applications'" :data="todoList" v-loading="loading" stripe>
        <el-table-column prop="title" label="申请标题" min-width="200">
          <template #default="{ row }">
            <el-link type="primary" @click="viewDetail(row)">{{ row.title }}</el-link>
          </template>
        </el-table-column>
        <el-table-column prop="workflowName" label="流程类型" width="120" />
        <el-table-column prop="applicantName" label="申请人" width="100" />
        <el-table-column prop="nodeName" label="当前节点" width="120" />
        <el-table-column prop="instanceStatus" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.instanceStatus)" size="small">
              {{ getStatusLabel(row.instanceStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="160">
          <template #default="{ row }">
            {{ activeTab === 'todo' ? formatTime(row.createTime) : formatTime(row.handleTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <template v-if="activeTab === 'todo'">
              <el-button type="primary" link size="small" @click="handleApprove(row)">审批</el-button>
            </template>
            <el-button type="info" link size="small" @click="viewDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 我的申请列表 -->
      <el-table v-else :data="applicationList" v-loading="loading" stripe>
        <el-table-column prop="title" label="申请标题" min-width="200">
          <template #default="{ row }">
            <el-link type="primary" @click="viewInstanceDetail(row)">{{ row.title }}</el-link>
          </template>
        </el-table-column>
        <el-table-column prop="workflowName" label="流程类型" width="120" />
        <el-table-column prop="currentNodeName" label="当前节点" width="120">
          <template #default="{ row }">
            {{ row.currentNodeName || (row.status === 'approved' ? '已完成' : '-') }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="申请时间" width="160">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'pending'" type="warning" link size="small" @click="handleWithdraw(row)">撤回</el-button>
            <el-button type="info" link size="small" @click="viewInstanceDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @change="loadData"
        style="margin-top: 16px; justify-content: flex-end"
      />
    </el-card>

    <!-- 审批弹窗 -->
    <el-dialog v-model="approvalDialogVisible" title="审批处理" width="500px">
      <el-form :model="approvalForm" label-width="80px">
        <el-form-item label="申请标题">
          <span>{{ currentItem?.title }}</span>
        </el-form-item>
        <el-form-item label="申请人">
          <span>{{ currentItem?.applicantName }}</span>
        </el-form-item>
        <el-form-item label="审批意见">
          <el-input v-model="approvalForm.comment" type="textarea" :rows="3" placeholder="请输入审批意见" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="approvalDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="doReject" :loading="submitting">拒绝</el-button>
        <el-button type="warning" @click="doReturn" :loading="submitting">退回</el-button>
        <el-button type="primary" @click="doApprove" :loading="submitting">通过</el-button>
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
          <el-input v-model="transferForm.comment" type="textarea" :rows="2" placeholder="请输入转办原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="doTransfer" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { useUserStore } from '@/utils/store'

const router = useRouter()
const userStore = useUserStore()
const currentUser = computed(() => userStore.user)

const activeTab = ref('todo')
const loading = ref(false)
const todoList = ref([])
const applicationList = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const todoCount = ref(0)

const filterType = ref('')
const filterStatus = ref('')

const approvalDialogVisible = ref(false)
const transferDialogVisible = ref(false)
const submitting = ref(false)
const currentItem = ref(null)
const userList = ref([])

const approvalForm = reactive({
  comment: ''
})

const transferForm = reactive({
  toUserId: null,
  comment: ''
})

const onTabChange = () => {
  page.value = 1
  loadData()
}

const loadData = async () => {
  loading.value = true
  try {
    const userId = currentUser.value?.id
    if (!userId) return
    
    if (activeTab.value === 'todo') {
      const res = await request.get('/workflow/approval/todo', {
        params: { current: page.value, size: size.value, userId, workflowType: filterType.value }
      })
      todoList.value = res.data.records || []
      total.value = res.data.total || 0
    } else if (activeTab.value === 'done') {
      const res = await request.get('/workflow/approval/done', {
        params: { current: page.value, size: size.value, userId, workflowType: filterType.value }
      })
      todoList.value = res.data.records || []
      total.value = res.data.total || 0
    } else {
      const res = await request.get('/workflow/approval/applications', {
        params: { current: page.value, size: size.value, applicantId: userId, workflowType: filterType.value, status: filterStatus.value }
      })
      applicationList.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const loadTodoCount = async () => {
  try {
    const userId = currentUser.value?.id
    if (!userId) return
    const res = await request.get('/workflow/approval/todo/count', { params: { userId } })
    todoCount.value = res.data.count || 0
  } catch (e) {}
}

const loadUserList = async () => {
  try {
    const res = await request.get('/system/user/list')
    userList.value = res.data || []
  } catch (e) {}
}

const getStatusType = (status) => {
  const map = { pending: 'warning', approved: 'success', rejected: 'danger', withdrawn: 'info', returned: 'warning' }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = { pending: '待审批', approved: '已通过', rejected: '已拒绝', withdrawn: '已撤回', returned: '已退回' }
  return map[status] || status
}

const formatTime = (time) => {
  if (!time) return '-'
  return time.replace('T', ' ').substring(0, 16)
}

const viewDetail = (row) => {
  router.push(`/system/workflow/instance?id=${row.instanceId}`)
}

const viewInstanceDetail = (row) => {
  router.push(`/system/workflow/instance?id=${row.id}`)
}

const handleApprove = (row) => {
  currentItem.value = row
  approvalForm.comment = ''
  approvalDialogVisible.value = true
}

const doApprove = async () => {
  submitting.value = true
  try {
    await request.post('/workflow/approval/approve', {
      instanceId: currentItem.value.instanceId,
      approverId: currentUser.value.id,
      comment: approvalForm.comment || '同意'
    })
    ElMessage.success('审批通过')
    approvalDialogVisible.value = false
    loadData()
    loadTodoCount()
  } catch (e) {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

const doReject = async () => {
  if (!approvalForm.comment) {
    ElMessage.warning('请输入拒绝原因')
    return
  }
  submitting.value = true
  try {
    await request.post('/workflow/approval/reject', {
      instanceId: currentItem.value.instanceId,
      approverId: currentUser.value.id,
      comment: approvalForm.comment
    })
    ElMessage.success('已拒绝')
    approvalDialogVisible.value = false
    loadData()
    loadTodoCount()
  } catch (e) {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

const doReturn = async () => {
  submitting.value = true
  try {
    await request.post('/workflow/approval/return', {
      instanceId: currentItem.value.instanceId,
      approverId: currentUser.value.id,
      comment: approvalForm.comment || '退回'
    })
    ElMessage.success('已退回')
    approvalDialogVisible.value = false
    loadData()
    loadTodoCount()
  } catch (e) {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

const handleWithdraw = async (row) => {
  await ElMessageBox.confirm('确定撤回此申请吗？', '提示', { type: 'warning' })
  try {
    await request.post('/workflow/approval/withdraw', {
      instanceId: row.id,
      applicantId: currentUser.value.id
    })
    ElMessage.success('已撤回')
    loadData()
  } catch (e) {
    ElMessage.error('撤回失败')
  }
}

const doTransfer = async () => {
  if (!transferForm.toUserId) {
    ElMessage.warning('请选择转办人')
    return
  }
  submitting.value = true
  try {
    await request.post('/workflow/approval/transfer', {
      instanceId: currentItem.value.instanceId,
      fromUserId: currentUser.value.id,
      toUserId: transferForm.toUserId,
      comment: transferForm.comment
    })
    ElMessage.success('已转办')
    transferDialogVisible.value = false
    loadData()
    loadTodoCount()
  } catch (e) {
    ElMessage.error('转办失败')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadData()
  loadTodoCount()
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
.filter-bar {
  margin-bottom: 16px;
}
</style>
