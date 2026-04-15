<template>
  <div class="audit-log-page">
    <div class="page-header">
      <h2>审计日志</h2>
    </div>
    <div class="filter-bar">
      <el-input v-model="filters.userName" placeholder="操作人" clearable style="width:140px" size="default" />
      <el-input v-model="filters.targetName" placeholder="文件名" clearable style="width:160px" size="default" />
      <el-select v-model="filters.action" placeholder="操作类型" clearable style="width:130px" size="default">
        <el-option label="上传" value="upload" />
        <el-option label="下载" value="download" />
        <el-option label="预览" value="view" />
        <el-option label="编辑" value="edit" />
        <el-option label="重命名" value="rename" />
        <el-option label="删除" value="delete" />
        <el-option label="彻底删除" value="permanent_delete" />
      </el-select>
      <el-date-picker v-model="filters.startDate" type="date" placeholder="开始日期" value-format="YYYY-MM-DD" style="width:150px" size="default" />
      <el-date-picker v-model="filters.endDate" type="date" placeholder="结束日期" value-format="YYYY-MM-DD" style="width:150px" size="default" />
      <el-button type="primary" @click="loadLogs" size="default"><el-icon><Search /></el-icon> 查询</el-button>
      <el-button @click="resetFilters" size="default">重置</el-button>
    </div>
    <el-table :data="logs" v-loading="loading" style="width:100%">
      <el-table-column label="时间" width="170" prop="createdAt" />
      <el-table-column label="操作人" width="110" prop="userName" />
      <el-table-column label="操作类型" width="120">
        <template #default="{ row }">
          <el-tag :type="actionTagType(row.action)" size="small">{{ actionLabel(row.action) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="目标类型" width="100">
        <template #default="{ row }">
          {{ row.targetType === 1 ? '文件' : row.targetType === 2 ? '文件夹' : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="文件/目标" min-width="200" prop="targetName">
        <template #default="{ row }">
          {{ row.targetName || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="详情" min-width="200" prop="detail">
        <template #default="{ row }">
          <span style="color:#999">{{ row.detail || '-' }}</span>
        </template>
      </el-table-column>
    </el-table>
    <div class="pagination">
      <el-pagination v-model:current-page="page" v-model:page-size="pageSize" :total="total" :page-sizes="[20, 50, 100]" layout="total, sizes, prev, pager, next" @change="loadLogs" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import request from '@/utils/request'

const loading = ref(false)
const logs = ref([])
const page = ref(1)
const pageSize = ref(20)
const total = ref(0)
const filters = reactive({
  userName: '',
  targetName: '',
  action: '',
  startDate: '',
  endDate: ''
})

const actionMap = {
  upload: '上传', download: '下载', view: '预览', edit: '编辑',
  rename: '重命名', delete: '删除', permanent_delete: '彻底删除',
  share: '分享', restore: '恢复', move: '移动', favorite: '收藏'
}

function actionLabel(action) {
  return actionMap[action] || action
}

function actionTagType(action) {
  if (action === 'delete' || action === 'permanent_delete') return 'danger'
  if (action === 'upload' || action === 'edit') return 'success'
  if (action === 'download') return 'primary'
  if (action === 'share') return 'warning'
  return 'info'
}

function resetFilters() {
  filters.userName = ''
  filters.targetName = ''
  filters.action = ''
  filters.startDate = ''
  filters.endDate = ''
  page.value = 1
  loadLogs()
}

async function loadLogs() {
  loading.value = true
  try {
    const params = new URLSearchParams({ page: page.value, size: pageSize.value })
    if (filters.userName) params.append('userName', filters.userName)
    if (filters.targetName) params.append('targetName', filters.targetName)
    if (filters.action) params.append('action', filters.action)
    if (filters.startDate) params.append('startDate', filters.startDate)
    if (filters.endDate) params.append('endDate', filters.endDate)
    const res = await request.get('/audit-logs/list?' + params.toString())
    if (res.code === 200) {
      logs.value = res.data.records
      total.value = res.data.total
    }
  } finally {
    loading.value = false
  }
}

onMounted(() => loadLogs())
</script>

<style lang="scss" scoped>
.audit-log-page {
  padding: 20px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
  min-height: calc(100vh - 120px);
}
.page-header {
  margin-bottom: 16px;
  h2 { margin: 0; font-size: 18px; color: #333; }
}
.filter-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}
.pagination {
  padding: 16px 0;
  display: flex;
  justify-content: flex-end;
}
</style>
