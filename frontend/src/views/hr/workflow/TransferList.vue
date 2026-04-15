<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span class="title">调转管理</span>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增调转</el-button>
        </div>
      </template>

      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="姓名">
          <el-input v-model="searchForm.name" placeholder="请输入姓名" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="请选择状态" clearable>
            <el-option label="待审批" value="pending" />
            <el-option label="已通过" value="approved" />
            <el-option label="已拒绝" value="rejected" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="loadData">搜索</el-button>
          <el-button :icon="Refresh" @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column prop="fromDeptName" label="原部门" width="150" />
        <el-table-column prop="toDeptName" label="调入部门" width="150" />
        <el-table-column prop="fromPositionName" label="原岗位" width="120" />
        <el-table-column prop="toPositionName" label="调入岗位" width="120" />
        <el-table-column prop="transferDate" label="调转日期" width="120" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType[row.status]">{{ statusMap[row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" text @click="handleView(row)">查看</el-button>
            <el-button v-if="row.status === 'pending'" type="danger" text @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination v-model:current-page="pagination.page" v-model:page-size="pagination.size" :total="pagination.total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next, jumper" @size-change="loadData" @current-change="loadData" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Refresh } from '@element-plus/icons-vue'
import request from '@/utils/request'

const router = useRouter()
const loading = ref(false)
const tableData = ref([])
const searchForm = ref({ name: '', status: '' })
const pagination = ref({ page: 1, size: 10, total: 0 })
const statusMap = { pending: '待审批', approved: '已通过', rejected: '已拒绝' }
const statusType = { pending: 'warning', approved: 'success', rejected: 'danger' }

const loadData = async () => {
  loading.value = true
  try {
    const res = await request.get('/hr/workflow/list', { params: { type: 'transfer', ...searchForm.value, page: pagination.value.page, size: pagination.value.size } })
    tableData.value = res.data?.records || []
    pagination.value.total = res.data?.total || 0
  } catch (e) { tableData.value = [] } finally { loading.value = false }
}

const resetSearch = () => { searchForm.value = { name: '', status: '' }; loadData() }
const handleAdd = () => { router.push({ path: '/hr/workflow/detail', query: { type: 'transfer' } }) }
const handleView = (row) => { router.push({ path: '/hr/workflow/detail', query: { type: 'transfer', id: row.id } }) }
const handleDelete = (row) => {
  ElMessageBox.confirm('确定要删除该记录吗？', '提示', { type: 'warning' }).then(async () => {
    try { await request.delete(`/workflow/${row.id}`); ElMessage.success('删除成功'); loadData() } catch (e) { ElMessage.error('删除失败') }
  })
}
onMounted(() => loadData())
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.card-header .title { font-size: 16px; font-weight: bold; }
.search-form { margin-bottom: 16px; }
.pagination-container { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>
