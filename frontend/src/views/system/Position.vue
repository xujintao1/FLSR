<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>岗位管理</span>
          <el-button type="primary" @click="openDialog()">
            <el-icon><Plus /></el-icon> 新增岗位
          </el-button>
        </div>
      </template>

      <!-- 搜索 -->
      <div style="margin-bottom: 16px;">
        <el-input v-model="keyword" placeholder="搜索岗位名称" style="width: 300px" @keyup.enter="loadData">
          <template #prefix><el-icon><Search /></el-icon></template>
          <template #append>
            <el-button @click="loadData">搜索</el-button>
          </template>
        </el-input>
      </div>

      <!-- 表格 -->
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="projectName" label="项目名称" width="150" />
        <el-table-column prop="deptName" label="部门" width="150" />
        <el-table-column prop="positionName" label="岗位名称" min-width="150" />
        <el-table-column prop="positionCode" label="岗位编码" width="120" />
        <el-table-column prop="positionLevel" label="人员类型" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            {{ staffTypeMap[row.positionLevel] || row.positionLevel || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" text size="small" @click="openDialog(row)">编辑</el-button>
            <el-button type="danger" text size="small" @click="handleDelete(row)">删除</el-button>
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

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑岗位' : '新增岗位'" width="500px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="项目名称" prop="projectId">
          <el-tree-select
            v-model="form.projectId"
            :data="projectTree"
            :props="{ label: 'deptName', value: 'id', children: 'children' }"
            placeholder="请选择项目"
            style="width: 100%"
            filterable
            clearable
            check-strictly
            @change="onProjectChange"
          />
        </el-form-item>
        <el-form-item label="部门" prop="deptId">
          <el-tree-select
            v-model="form.deptId"
            :data="filteredDeptTree"
            :props="{ label: 'deptName', value: 'id', children: 'children' }"
            placeholder="请先选择项目名称"
            style="width: 100%"
            filterable
            check-strictly
            :disabled="!form.projectId"
          />
        </el-form-item>
        <el-form-item label="岗位名称" prop="positionName">
          <el-input v-model="form.positionName" placeholder="请输入岗位名称" />
        </el-form-item>
        <el-form-item label="岗位编码" prop="positionCode">
          <el-input v-model="form.positionCode" placeholder="请输入岗位编码" />
        </el-form-item>
        <el-form-item label="人员类型">
          <el-select v-model="form.positionLevel" placeholder="请选择人员类型" style="width: 100%" clearable>
            <el-option label="集团公司及子公司经理级（含）以下其他人员" value="staff" />
            <el-option label="集团公司及子公司（副）总监及以上，总经理、副总经理" value="manager" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :label="1">启用</el-radio>
            <el-radio :label="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import request from '@/utils/request'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')

// 人员类型映射
const staffTypeMap = {
  'staff': '集团公司及子公司经理级（含）以下其他人员',
  'manager': '集团公司及子公司（副）总监及以上，总经理、副总经理'
}

const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref()
const deptTree = ref([])

const form = reactive({
  id: null,
  positionName: '',
  positionCode: '',
  projectId: null,
  deptId: null,
  positionLevel: '',
  status: 1,
  remark: ''
})

const rules = {
  positionName: [{ required: true, message: '请输入岗位名称', trigger: 'blur' }],
  positionCode: [{ required: true, message: '请输入岗位编码', trigger: 'blur' }]
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/position/page', {
      params: { page: page.value, size: size.value, keyword: keyword.value }
    })
    tableData.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    tableData.value = []
  } finally {
    loading.value = false
  }
}

const loadDeptTree = async () => {
  try {
    const res = await request.get('/system/dept/tree')
    deptTree.value = res.data || []
  } catch (e) {
    deptTree.value = []
  }
}

// 项目树（3级部门树）
const projectTree = computed(() => {
  const buildTree = (nodes, maxLevel, currentLevel = 1) => {
    if (!nodes || currentLevel > maxLevel) return []
    return nodes.map(node => ({
      ...node,
      children: currentLevel < maxLevel ? buildTree(node.children, maxLevel, currentLevel + 1) : undefined
    }))
  }
  return buildTree(deptTree.value, 3)
})

// 递归查找节点
const findNodeById = (nodes, id) => {
  for (const node of nodes) {
    if (node.id === id) return node
    if (node.children) {
      const found = findNodeById(node.children, id)
      if (found) return found
    }
  }
  return null
}

// 根据项目过滤的部门（显示项目的下一级部门）
const filteredDeptTree = computed(() => {
  if (!form.projectId) return []
  const project = findNodeById(deptTree.value, form.projectId)
  return project?.children || []
})

// 项目切换时清空部门选择
const onProjectChange = () => {
  form.deptId = null
}

const resetForm = () => {
  form.id = null
  form.positionName = ''
  form.positionCode = ''
  form.projectId = null
  form.deptId = null
  form.positionLevel = ''
  form.status = 1
  form.remark = ''
}

const openDialog = (row = null) => {
  resetForm()
  isEdit.value = !!row
  if (row) {
    Object.assign(form, row)
  }
  dialogVisible.value = true
}

const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    if (isEdit.value) {
      await request.put('/system/position', form)
      ElMessage.success('修改成功')
    } else {
      await request.post('/system/position', form)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    loadData()
  } catch (e) {
    ElMessage.error(isEdit.value ? '修改失败' : '新增失败')
  } finally {
    submitting.value = false
  }
}

const handleDelete = (row) => {
  ElMessageBox.confirm('确定要删除该岗位吗？', '提示', { type: 'warning' }).then(async () => {
    try {
      await request.delete(`/system/position/${row.id}`)
      ElMessage.success('删除成功')
      loadData()
    } catch (e) {
      ElMessage.error('删除失败')
    }
  })
}

onMounted(() => {
  loadData()
  loadDeptTree()
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
