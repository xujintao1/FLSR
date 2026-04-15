<template>
  <div class="page-container">
    <el-card shadow="never">
      <div class="table-toolbar">
        <el-button type="primary" @click="handleAdd" v-permission="'system:role:add'"><el-icon><Plus /></el-icon> 新增角色</el-button>
      </div>

      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="roleName" label="角色名称" width="150" />
        <el-table-column prop="roleCode" label="角色编码" width="150" />
        <el-table-column prop="description" label="描述" min-width="200" />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-switch v-model="row.status" :active-value="1" :inactive-value="0" @change="handleStatusChange(row)" 
                       :disabled="row.id === 1" v-permission="'system:role:edit'" />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" text @click="handleEdit(row)" v-permission="'system:role:edit'">编辑</el-button>
            <el-button type="success" text @click="handlePermission(row)" v-permission="'system:role:permission'">权限</el-button>
            <el-button type="danger" text @click="handleDelete(row)" :disabled="row.id === 1" v-permission="'system:role:delete'">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination v-model:current-page="queryParams.current" v-model:page-size="queryParams.size"
          :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next, jumper"
          @size-change="loadData" @current-change="loadData" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="500px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="form.roleName" placeholder="请输入角色名称" />
        </el-form-item>
        <el-form-item label="角色编码" prop="roleCode">
          <el-input v-model="form.roleCode" placeholder="请输入角色编码" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入描述" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="permDialogVisible" :title="'分配权限 - ' + currentRole?.roleName" width="500px">
      <el-alert title="勾选菜单权限后，该角色用户可访问对应菜单和功能" type="info" :closable="false" style="margin-bottom: 15px;" />
      <el-tree ref="menuTreeRef" :data="menuTree" show-checkbox node-key="id" default-expand-all
        :default-checked-keys="checkedMenuIds"
        :props="{ label: 'menuName', children: 'children' }" />
      <template #footer>
        <el-button @click="permDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSavePermission" :loading="permLoading">保存权限</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const dialogTitle = ref('')
const formRef = ref()
const permDialogVisible = ref(false)
const menuTreeRef = ref()
const menuTree = ref([])
const currentRole = ref(null)
const checkedMenuIds = ref([])
const permLoading = ref(false)

const queryParams = reactive({ current: 1, size: 10 })
const form = reactive({ id: null, roleName: '', roleCode: '', description: '', status: 1 })
const rules = {
  roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  roleCode: [{ required: true, message: '请输入角色编码', trigger: 'blur' }]
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/role/page', { params: queryParams })
    tableData.value = res.data.records
    total.value = res.data.total
  } finally { loading.value = false }
}

const handleAdd = () => {
  dialogTitle.value = '新增角色'
  Object.assign(form, { id: null, roleName: '', roleCode: '', description: '', status: 1 })
  dialogVisible.value = true
}

const handleEdit = (row) => { dialogTitle.value = '编辑角色'; Object.assign(form, row); dialogVisible.value = true }

const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (form.id) { await request.put('/system/role', form) } else { await request.post('/system/role', form) }
  ElMessage.success('操作成功'); dialogVisible.value = false; loadData()
}

const handleDelete = (row) => {
  ElMessageBox.confirm('确定要删除该角色吗？', '提示', { type: 'warning' }).then(async () => {
    await request.delete(`/system/role/${row.id}`); ElMessage.success('删除成功'); loadData()
  })
}

const handlePermission = async (row) => {
  currentRole.value = row
  // 获取菜单树
  const menuRes = await request.get('/system/role/menuTree')
  menuTree.value = menuRes.data
  // 获取角色已有权限
  const permRes = await request.get(`/system/role/${row.id}/menuIds`)
  checkedMenuIds.value = permRes.data || []
  permDialogVisible.value = true
}

const handleSavePermission = async () => {
  permLoading.value = true
  try {
    // 获取所有选中的节点（包括半选）
    const checkedKeys = menuTreeRef.value.getCheckedKeys()
    const halfCheckedKeys = menuTreeRef.value.getHalfCheckedKeys()
    const menuIds = [...checkedKeys, ...halfCheckedKeys]
    
    await request.post(`/system/role/${currentRole.value.id}/menus`, { menuIds })
    ElMessage.success('权限保存成功')
    permDialogVisible.value = false
  } finally {
    permLoading.value = false
  }
}

const handleStatusChange = async (row) => {
  try {
    await request.put('/system/role', { id: row.id, status: row.status })
    ElMessage.success('状态更新成功')
  } catch (e) {
    row.status = row.status === 1 ? 0 : 1
  }
}

onMounted(() => loadData())
</script>
