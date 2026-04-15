<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span class="title">入职管理</span>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增入职</el-button>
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
        <el-table-column prop="mobile" label="手机号码" width="140" />
        <el-table-column prop="deptName" label="入职部门" min-width="150" />
        <el-table-column prop="positionName" label="入职岗位" width="120" />
        <el-table-column prop="entryDate" label="入职日期" width="120" />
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
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.size"
          :total="pagination.total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="loadData"
          @current-change="loadData"
        />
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

const statusMap = { pending: '审批中', approved: '已通过', rejected: '已拒绝' }
const statusType = { pending: 'primary', approved: 'success', rejected: 'danger' }

const loadData = async () => {
  loading.value = true
  try {
    // 从候选人表获取正在入职办理的数据（status=onboarding）
    const res = await request.get('/recruit/candidate/list', {
      params: { status: 'onboarding', name: searchForm.value.name, page: pagination.value.page, size: pagination.value.size }
    })
    // 转换数据格式（后端返回 list 字段）
    const records = res.data?.list || res.data?.records || []
    tableData.value = records.map(c => ({
      id: c.id,
      candidateId: c.id,
      name: c.name,
      mobile: c.phone,
      deptName: c.deptName || '',
      positionName: c.applyPosition || '',
      entryDate: c.entryDate || '',
      status: c.oaApprovalStatus || 'pending',
      createTime: c.createTime || ''
    }))
    pagination.value.total = res.data?.total || 0
  } catch (e) {
    tableData.value = []
  } finally {
    loading.value = false
  }
}

const resetSearch = () => {
  searchForm.value = { name: '', status: '' }
  loadData()
}

const handleAdd = () => {
  router.push({ path: '/hr/workflow/detail', query: { type: 'entry' } })
}

const handleView = (row) => {
  router.push({ path: '/hr/workflow/detail', query: { type: 'entry', id: row.id } })
}

const handleDelete = (row) => {
  ElMessageBox.confirm('确定要删除该入职记录吗？删除后候选人将退回"待入职"状态。', '提示', { type: 'warning' }).then(async () => {
    try {
      // 将候选人状态改回 offered（待入职），而不是删除记录
      await request.put(`/recruit/candidate/${row.id}/status`, null, { params: { status: 'offered' } })
      ElMessage.success('已退回待入职状态')
      loadData()
    } catch (e) {
      ElMessage.error('操作失败')
    }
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
