<template>
  <div class="page-container">
    <el-card shadow="never">
      <!-- 发起流程按钮 -->
      <div style="margin-bottom: 16px;">
        <el-button type="primary" @click="goToDetail('entry')">入职</el-button>
        <el-button type="success" @click="goToDetail('regular')">转正</el-button>
        <el-button @click="goToDetail('renewal')">续签</el-button>
        <el-button type="info" @click="goToDetail('transfer')">调转</el-button>
        <el-button type="warning" @click="goToDetail('leave')">离职</el-button>
      </div>

      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="我发起的" name="mine">
          <el-table :data="myWorkflows" v-loading="loading">
            <el-table-column prop="title" label="流程标题" min-width="200" />
            <el-table-column prop="workflowType" label="流程类型" width="120">
              <template #default="{ row }">{{ typeMap[row.workflowType] }}</template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="statusType[row.status]">{{ statusMap[row.status] }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="发起时间" width="180" />
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button type="primary" text @click="handleView(row)">查看</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="待我审批" name="pending">
          <el-table :data="pendingWorkflows" v-loading="loading">
            <el-table-column prop="title" label="流程标题" min-width="200" />
            <el-table-column prop="workflowType" label="流程类型" width="120">
              <template #default="{ row }">{{ typeMap[row.workflowType] }}</template>
            </el-table-column>
            <el-table-column prop="applicantName" label="申请人" width="100" />
            <el-table-column prop="createTime" label="发起时间" width="180" />
            <el-table-column label="操作" width="180">
              <template #default="{ row }">
                <el-button type="success" text @click="handleApprove(row, 'approved')">通过</el-button>
                <el-button type="danger" text @click="handleApprove(row, 'rejected')">拒绝</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="全部流程" name="all">
          <el-table :data="allWorkflows" v-loading="loading">
            <el-table-column prop="title" label="流程标题" min-width="200" />
            <el-table-column prop="workflowType" label="流程类型" width="120">
              <template #default="{ row }">{{ typeMap[row.workflowType] }}</template>
            </el-table-column>
            <el-table-column prop="applicantName" label="发起人" width="100" />
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="statusType[row.status]">{{ statusMap[row.status] }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="发起时间" width="180" />
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button type="primary" text @click="handleView(row)">查看</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const activeTab = ref('mine')
const myWorkflows = ref([])
const pendingWorkflows = ref([])
const allWorkflows = ref([])

const typeMap = { entry: '入职', regular: '转正', renewal: '续签', transfer: '调转', leave: '离职' }
const statusMap = { pending: '待审批', approved: '已通过', rejected: '已拒绝' }
const statusType = { pending: 'warning', approved: 'success', rejected: 'danger' }

const loadData = async () => {
  loading.value = true
  try {
    // 加载我发起的流程
    const mineRes = await request.get('/hr/workflow/list', { params: { type: 'mine' } })
    if (mineRes.code === 200) {
      myWorkflows.value = mineRes.data?.records || []
    }
    
    // 加载待我审批的流程
    const pendingRes = await request.get('/hr/workflow/list', { params: { type: 'pending' } })
    if (pendingRes.code === 200) {
      pendingWorkflows.value = pendingRes.data?.records || []
    }
    
    // 加载全部流程
    const allRes = await request.get('/hr/workflow/list', { params: { type: 'all' } })
    if (allRes.code === 200) {
      allWorkflows.value = allRes.data?.records || []
    }
  } catch (e) {
    console.error('加载流程列表失败', e)
  } finally {
    loading.value = false
  }
}

const goToDetail = (type, empId = null, empName = '') => {
  router.push({
    path: '/hr/workflow/detail',
    query: { type, empId, empName }
  })
}

const handleView = (row) => {
  router.push({
    path: '/hr/workflow/view',
    query: { id: row.id, type: row.workflowType }
  })
}

const handleApprove = (row, action) => {
  const actionText = action === 'approved' ? '通过' : '拒绝'
  ElMessageBox.confirm(`确定要${actionText}该流程吗？`, '提示', { type: 'warning' }).then(() => {
    ElMessage.success(`已${actionText}`)
    loadData()
  })
}

const handleTabChange = (tab) => {
  loadData()
}

onMounted(() => {
  loadData()
  // 从 URL 参数读取流程类型和员工信息（花名册跳转过来时使用）
  const typeParam = route.query.type
  const empId = route.query.empId ? parseInt(route.query.empId) : null
  const empName = route.query.empName || ''
  if (typeParam && ['entry', 'leave', 'regular', 'transfer', 'renewal'].includes(typeParam)) {
    setTimeout(() => goToDetail(typeParam, empId, empName), 100)
  }
})
</script>
