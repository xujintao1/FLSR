<template>
  <div>
    <el-drawer
      v-model="visible"
      :title="`权限管理 - ${targetName}`"
      size="600px"
      destroy-on-close
    >
      <div class="permission-drawer">
        <div class="section-title">
          已授权成员
          <el-button type="primary" size="small" @click="showGrantForm = true" style="float:right">
            <el-icon><Plus /></el-icon> 添加授权
          </el-button>
        </div>

        <el-table :data="permissions" v-loading="loading" style="width:100%">
          <el-table-column label="被授权方" min-width="160">
            <template #default="{ row }">
              <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap">
                <el-tag :type="granteeTypeTag(row.granteeType)" size="small">
                  {{ granteeTypeLabel(row.granteeType) }}
                </el-tag>
                <span>{{ row.granteeName }}</span>
                <el-tag v-if="row.inherited" size="small" type="info" effect="plain">
                  继承自: {{ row.inheritedFrom }}
                </el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="权限" min-width="220">
            <template #default="{ row }">
              <el-space wrap>
                <el-tag v-if="row.canView" size="small" effect="plain">预览</el-tag>
                <el-tag v-if="row.canDownload" size="small" type="success" effect="plain">下载</el-tag>
                <el-tag v-if="row.canEdit" size="small" type="warning" effect="plain">编辑</el-tag>
                <el-tag v-if="row.canDelete" size="small" type="danger" effect="plain">删除</el-tag>
                <el-tag v-if="row.canShare" size="small" type="info" effect="plain">分享</el-tag>
                <el-tag v-if="row.canGrant" size="small" effect="dark">再授权</el-tag>
              </el-space>
            </template>
          </el-table-column>
          <el-table-column label="有效期" width="120">
            <template #default="{ row }">
              <span v-if="row.expireAt">{{ row.expireAt.substring(0, 10) }}</span>
              <el-tag v-else size="small" type="success" effect="plain">永久</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="140">
            <template #default="{ row }">
              <template v-if="row.canManage">
                <el-button size="small" type="primary" link @click="editPermission(row)">编辑</el-button>
                <el-button size="small" type="danger" link @click="confirmRevoke(row)">撤销</el-button>
              </template>
              <span v-else style="color:#999;font-size:12px">-</span>
            </template>
          </el-table-column>
        </el-table>

        <el-dialog v-model="showGrantForm" :title="editingPermission ? '编辑权限' : '添加授权'" width="480px" append-to-body>
          <el-form :model="grantForm" label-width="90px">
            <el-form-item label="授权对象">
              <el-radio-group v-model="grantForm.granteeType" @change="onGranteeTypeChange">
                <el-radio :label="1">指定用户</el-radio>
                <el-radio :label="2">部门</el-radio>
                <el-radio :label="4">全员</el-radio>
              </el-radio-group>
            </el-form-item>

            <el-form-item label="用户" v-if="grantForm.granteeType === 1">
              <div class="select-trigger" @click="openMemberSelect">
                <span v-if="selectedUser" class="selected-text">{{ selectedUser.realName || selectedUser.username }}</span>
                <span v-else class="placeholder-text">点击选择用户</span>
                <el-icon class="arrow-icon"><ArrowRight /></el-icon>
              </div>
            </el-form-item>

            <el-form-item label="部门" v-if="grantForm.granteeType === 2">
              <div class="select-trigger" @click="openDeptSelect">
                <span v-if="selectedDept" class="selected-text">{{ selectedDept.deptName || selectedDept.departmentName }}</span>
                <span v-else class="placeholder-text">点击选择部门</span>
                <el-icon class="arrow-icon"><ArrowRight /></el-icon>
              </div>
            </el-form-item>

            <el-form-item label="操作权限">
              <el-checkbox-group v-model="grantForm.permissions">
                <el-checkbox label="view">预览</el-checkbox>
                <el-checkbox label="download">下载</el-checkbox>
                <el-checkbox label="edit">编辑/上传新版本</el-checkbox>
                <el-checkbox label="delete">删除</el-checkbox>
                <el-checkbox label="share">分享</el-checkbox>
                <el-checkbox label="grant">再次授权他人</el-checkbox>
              </el-checkbox-group>
            </el-form-item>

            <el-form-item label="有效期">
              <el-date-picker v-model="grantForm.expireAt" type="datetime"
                placeholder="不填则永久有效" style="width:100%" />
            </el-form-item>

            <el-form-item label="继承子级">
              <el-switch v-model="grantForm.inherit" :active-value="1" :inactive-value="0" />
              <span style="margin-left:8px;color:#999;font-size:12px">开启后权限自动继承到子文件夹/文件</span>
            </el-form-item>
          </el-form>

          <template #footer>
            <el-button @click="showGrantForm = false">取消</el-button>
            <el-button type="primary" @click="submitGrant" :loading="submitting">确认授权</el-button>
          </template>
        </el-dialog>
      </div>
    </el-drawer>

    <OaUserPicker v-model="memberPickerVisible" :multiple="false" @select="onMemberConfirm" />
    <DeptSelect ref="deptSelectRef" :single-select="true" @confirm="onDeptConfirm" />
  </div>
</template>

<script setup>
import { ref, watch, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, ArrowRight } from '@element-plus/icons-vue'
import request from '@/utils/request'
import OaUserPicker from '@/components/OaUserPicker.vue'
import DeptSelect from '@/components/dept-select/index.vue'
import { ElMessageBox } from 'element-plus'

const props = defineProps({
  modelValue: Boolean,
  targetId: Number,
  targetType: { type: Number, default: 1 },
  targetName: String,
})
const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: v => emit('update:modelValue', v),
})

const loading = ref(false)
const permissions = ref([])
const showGrantForm = ref(false)
const submitting = ref(false)
const editingPermission = ref(null) // 编辑中的权限记录

const memberPickerVisible = ref(false)
const deptSelectRef = ref(null)
const selectedUser = ref(null)
const selectedDept = ref(null)

const grantForm = ref({
  granteeType: 1,
  granteeId: null,
  granteeName: '',
  permissions: ['view'],
  expireAt: null,
  inherit: 1,
})

watch(() => props.modelValue, val => {
  if (val && props.targetId) {
    loadPermissions()
  }
})

const onGranteeTypeChange = () => {
  selectedUser.value = null
  selectedDept.value = null
  grantForm.value.granteeId = null
  grantForm.value.granteeName = ''
}

const openMemberSelect = () => {
  memberPickerVisible.value = true
}

const openDeptSelect = () => {
  deptSelectRef.value?.open()
}

const onMemberConfirm = (users) => {
  if (users && users.length > 0) {
    const user = users[0]
    selectedUser.value = user
    grantForm.value.granteeId = user.id
    grantForm.value.granteeName = user.realName || user.username
  }
}

const onDeptConfirm = (depts) => {
  if (depts && depts.length > 0) {
    const dept = depts[0]
    selectedDept.value = dept
    grantForm.value.granteeId = dept.id
    grantForm.value.granteeName = dept.deptName || dept.departmentName
  }
}

async function loadPermissions() {
  loading.value = true
  try {
    const res = await request.get('/file-permissions/list', {
      params: { targetType: props.targetType, targetId: props.targetId }
    })
    if (res.code === 200) permissions.value = res.data
  } catch (e) {
    console.error('加载权限列表失败:', e)
  }
  loading.value = false
}

async function revokePermission(id) {
  try {
    const res = await request.delete(`/file-permissions/${id}`)
    if (res.code === 200) {
      ElMessage.success('已撤销')
      loadPermissions()
    }
  } catch (e) {
    console.error('撤销权限失败:', e)
  }
}

function confirmRevoke(row) {
  const msg = row.inherited 
    ? `确定在当前${props.targetType === 2 ? '文件夹' : '文件'}撤销此继承权限？（不影响父级）` 
    : '确定撤销此授权？'
  ElMessageBox.confirm(msg, '确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    if (row.inherited) {
      excludeInheritedPermission(row)
    } else {
      revokePermission(row.id)
    }
  }).catch(() => {})
}

async function excludeInheritedPermission(row) {
  try {
    const res = await request.post('/file-permissions/exclude', null, {
      params: {
        targetType: props.targetType,
        targetId: props.targetId,
        granteeType: row.granteeType,
        granteeId: row.granteeId
      }
    })
    if (res.code === 200) {
      ElMessage.success('已撤销')
      loadPermissions()
    } else {
      ElMessage.error(res.message || '撤销失败')
    }
  } catch (e) {
    console.error('撤销继承权限失败:', e)
  }
}

// 编辑权限
function editPermission(row) {
  editingPermission.value = row
  // 填充表单
  const perms = []
  if (row.canView) perms.push('view')
  if (row.canDownload) perms.push('download')
  if (row.canEdit) perms.push('edit')
  if (row.canDelete) perms.push('delete')
  if (row.canShare) perms.push('share')
  if (row.canGrant) perms.push('grant')
  
  grantForm.value = {
    granteeType: row.granteeType,
    granteeId: row.granteeId,
    granteeName: row.granteeName,
    permissions: perms,
    expireAt: row.expireAt,
    inherit: row.inherit || 1,
  }
  
  // 设置选中的用户/部门显示
  if (row.granteeType === 1) {
    selectedUser.value = { id: row.granteeId, realName: row.granteeName }
  } else if (row.granteeType === 2) {
    selectedDept.value = { id: row.granteeId, deptName: row.granteeName }
  }
  
  showGrantForm.value = true
}

async function submitGrant() {
  const p = grantForm.value
  if (p.granteeType !== 4 && !p.granteeId) return ElMessage.warning('请选择授权对象')
  if (!p.permissions.length) return ElMessage.warning('请至少选择一项权限')

  const payload = {
    targetType: props.targetType,
    targetId: props.targetId,
    granteeType: p.granteeType,
    granteeId: p.granteeType === 4 ? null : p.granteeId,
    granteeName: p.granteeType === 4 ? '全员' : p.granteeName,
    canView: p.permissions.includes('view') ? 1 : 0,
    canDownload: p.permissions.includes('download') ? 1 : 0,
    canEdit: p.permissions.includes('edit') ? 1 : 0,
    canDelete: p.permissions.includes('delete') ? 1 : 0,
    canShare: p.permissions.includes('share') ? 1 : 0,
    canGrant: p.permissions.includes('grant') ? 1 : 0,
    canUpload: p.permissions.includes('edit') ? 1 : 0,
    inherit: p.inherit,
    expireAt: p.expireAt,
  }

  submitting.value = true
  try {
    let res
    if (editingPermission.value) {
      // 编辑模式：调用更新接口
      payload.id = editingPermission.value.id
      res = await request.put(`/file-permissions/${editingPermission.value.id}`, payload)
    } else {
      // 新增模式
      res = await request.post('/file-permissions/grant', payload)
    }
    
    if (res.code === 200) {
      ElMessage.success(editingPermission.value ? '权限已更新' : '授权成功')
      showGrantForm.value = false
      resetForm()
      loadPermissions()
    } else {
      ElMessage.error(res.message)
    }
  } catch (e) {
    ElMessage.error(editingPermission.value ? '更新失败' : '授权失败')
  }
  submitting.value = false
}

function resetForm() {
  grantForm.value = { granteeType: 1, granteeId: null, granteeName: '', permissions: ['view'], expireAt: null, inherit: 1 }
  selectedUser.value = null
  selectedDept.value = null
  editingPermission.value = null
}

function granteeTypeLabel(type) {
  return { 1: '用户', 2: '部门', 3: '角色', 4: '全员' }[type] || ''
}

function granteeTypeTag(type) {
  return { 1: '', 2: 'success', 3: 'warning', 4: 'info' }[type] || ''
}
</script>

<style lang="scss" scoped>
.permission-drawer {
  padding: 0 4px;

  .section-title {
    font-weight: 600;
    font-size: 14px;
    margin-bottom: 12px;
    color: #333;
  }
}

.select-trigger {
  width: 100%;
  height: 32px;
  padding: 0 12px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  display: flex;
  align-items: center;
  cursor: pointer;
  background: #fff;
  transition: border-color 0.2s;

  &:hover {
    border-color: #409eff;
  }

  .selected-text {
    flex: 1;
    color: #303133;
  }

  .placeholder-text {
    flex: 1;
    color: #c0c4cc;
  }

  .arrow-icon {
    color: #c0c4cc;
    font-size: 14px;
  }
}
</style>
