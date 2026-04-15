<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>用户管理</span>
          <el-tag type="info" size="small">用户数据同步自OA系统，可在此分配权限</el-tag>
        </div>
      </template>
      
      <div class="search-bar">
        <el-input v-model="queryParams.username" placeholder="用户名/姓名" clearable style="width: 200px" @keyup.enter="loadData" />
        <el-tree-select v-model="queryParams.deptId" :data="deptTree" placeholder="部门" clearable
          :props="{ label: 'deptName', value: 'id', children: 'children' }" style="width: 200px" />
        <el-button type="primary" @click="loadData">搜索</el-button>
        <el-button @click="resetQuery">重置</el-button>
        <el-button @click="loadData" :loading="loading"><el-icon><Refresh /></el-icon> 刷新</el-button>
      </div>

      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="realName" label="姓名" width="100" />
        <el-table-column prop="deptName" label="部门" min-width="120" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '正常' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="HR角色" width="150">
          <template #default="{ row }">
            <el-tag v-if="getUserRole(row)" type="primary">{{ getUserRole(row) }}</el-tag>
            <el-tag v-else type="info">未分配</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="handleEditUser(row)" v-permission="'system:user:edit'">编辑</el-button>
            <el-button type="primary" link @click="handleAssignRole(row)" v-permission="'system:user:edit'">分配角色</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination v-model:current-page="queryParams.current" v-model:page-size="queryParams.size"
          :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next, jumper"
          @size-change="loadData" @current-change="loadData" />
      </div>
    </el-card>

    <!-- 编辑用户状态弹窗 -->
    <el-dialog v-model="editDialogVisible" title="编辑用户" width="400px" destroy-on-close>
      <el-form label-width="80px">
        <el-form-item label="用户名">
          <el-input :value="editUser.username" disabled />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input :value="editUser.realName" disabled />
        </el-form-item>
        <el-form-item label="部门">
          <el-input :value="editUser.deptName" disabled />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="editUserStatus" active-text="启用" inactive-text="禁用"
            :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveStatus" :loading="saving">确定</el-button>
      </template>
    </el-dialog>

    <!-- 分配角色弹窗 -->
    <el-dialog v-model="roleDialogVisible" title="分配角色" width="400px" destroy-on-close>
      <el-form label-width="80px">
        <el-form-item label="用户">
          <el-input :value="currentUser.realName || currentUser.username" disabled />
        </el-form-item>
        <el-form-item label="部门">
          <el-input :value="currentUser.deptName" disabled />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="selectedRoleId" placeholder="请选择角色" style="width: 100%" clearable>
            <el-option v-for="role in roles" :key="role.id" :label="role.roleName" :value="role.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roleDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveRole" :loading="saving">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import request from '@/utils/request'

const loading = ref(false)
const saving = ref(false)
const tableData = ref([])
const total = ref(0)
const deptTree = ref([])
const roles = ref([])
const userRoleMap = ref({}) // 用户角色映射 {username: roleId}

const roleDialogVisible = ref(false)
const currentUser = ref({})
const selectedRoleId = ref(null)

const editDialogVisible = ref(false)
const editUser = ref({})
const editUserStatus = ref(1)

const queryParams = reactive({ current: 1, size: 10, username: '', deptId: null })

const loadData = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/user/page', { params: queryParams })
    tableData.value = res.data.records || []
    total.value = res.data.total || 0
  } finally { loading.value = false }
}

const loadDept = async () => { 
  const res = await request.get('/system/dept/tree')
  deptTree.value = res.data || []
}

const loadRoles = async () => {
  const res = await request.get('/system/role/list')
  roles.value = res.data || []
}

// 加载用户角色映射
const loadUserRoles = async () => {
  try {
    const res = await request.get('/system/user/roles')
    userRoleMap.value = res.data || {}
  } catch (e) {
    console.error('加载用户角色失败', e)
  }
}

// 获取用户角色名称
const getUserRole = (user) => {
  const roleId = userRoleMap.value[user.username]
  if (!roleId) return null
  const role = roles.value.find(r => r.id === roleId)
  return role ? role.roleName : null
}

const handleEditUser = (row) => {
  editUser.value = row
  editUserStatus.value = row.status === 1 ? 1 : 0
  editDialogVisible.value = true
}

const handleSaveStatus = async () => {
  saving.value = true
  try {
    await request.put('/system/user/status', {
      username: editUser.value.username,
      status: editUserStatus.value,
      realName: editUser.value.realName,
      deptName: editUser.value.deptName
    })
    ElMessage.success(editUserStatus.value === 1 ? '用户已启用' : '用户已禁用')
    editDialogVisible.value = false
    loadData()
  } catch (e) {
    ElMessage.error('状态更新失败')
  } finally {
    saving.value = false
  }
}

const resetQuery = () => { 
  queryParams.username = ''
  queryParams.deptId = null
  queryParams.current = 1
  loadData() 
}

// 打开分配角色弹窗
const handleAssignRole = (row) => {
  currentUser.value = row
  selectedRoleId.value = userRoleMap.value[row.username] || null
  roleDialogVisible.value = true
}

// 保存角色
const handleSaveRole = async () => {
  saving.value = true
  try {
    await request.post('/system/user/assign-role', {
      username: currentUser.value.username,
      oaUserId: currentUser.value.id,
      realName: currentUser.value.realName,
      deptName: currentUser.value.deptName,
      roleId: selectedRoleId.value
    })
    ElMessage.success('角色分配成功')
    roleDialogVisible.value = false
    loadUserRoles()
  } catch (e) {
    ElMessage.error('角色分配失败')
  } finally {
    saving.value = false
  }
}

onMounted(() => { 
  loadData()
  loadDept()
  loadRoles()
  loadUserRoles()
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.search-bar {
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.pagination-container {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
