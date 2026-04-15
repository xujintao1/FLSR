<template>
  <div class="member-select">
    <!-- 显示已选成员 -->
    <div class="selected-members" @click="openDialog">
      <template v-if="selectedMembers.length > 0">
        <el-tag 
          v-for="member in selectedMembers" 
          :key="member.id"
          closable
          @close.stop="removeMember(member)"
          style="margin-right: 4px; margin-bottom: 4px;"
        >
          {{ member.realName || member.username }}
        </el-tag>
      </template>
      <el-button v-else type="primary" link size="small" style="font-size: 12px;">
        <el-icon><Plus /></el-icon> {{ placeholder }}
      </el-button>
      <el-button v-if="selectedMembers.length > 0" type="primary" link style="margin-left: 8px;">
        <el-icon><Edit /></el-icon> 修改
      </el-button>
    </div>
    
    <!-- 选择成员弹窗 -->
    <el-dialog v-model="dialogVisible" title="选择成员" width="650px" append-to-body>
      <div class="member-dialog-body">
        <!-- 左侧：部门树 -->
        <div class="left-panel">
          <el-input v-model="searchKey" placeholder="搜索成员" clearable style="margin-bottom: 10px;">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          
          <!-- 部门导航 -->
          <div class="dept-nav">
            <span class="nav-item" @click="loadDeptData(null)">全部</span>
            <template v-for="(dept, idx) in breadcrumb" :key="dept.id">
              <span class="nav-sep">&gt;</span>
              <span class="nav-item" @click="loadDeptData(dept.id, idx)">{{ dept.deptName }}</span>
            </template>
          </div>
          
          <!-- 部门和成员列表 -->
          <div class="dept-member-list" v-loading="loading">
            <!-- 子部门 -->
            <div 
              v-for="dept in deptList" 
              :key="'dept-' + dept.id"
              class="dept-item"
              @click="loadDeptData(dept.id)"
            >
              <el-icon><Folder /></el-icon>
              <span>{{ dept.deptName }}</span>
              <el-icon class="arrow-icon"><ArrowRight /></el-icon>
            </div>
            
            <!-- 成员列表（搜索时或当前目录下的成员） -->
            <div 
              v-for="member in filteredMembers" 
              :key="'member-' + member.id"
              class="member-item"
              :class="{ selected: isMemberSelected(member) }"
              @click="toggleMember(member)"
            >
              <el-checkbox :model-value="isMemberSelected(member)" @click.stop />
              <el-avatar :size="28">{{ (member.realName || member.username || '').charAt(0) }}</el-avatar>
              <span class="member-name">{{ member.realName || member.username }}</span>
            </div>
          </div>
        </div>
        
        <!-- 右侧：已选成员 -->
        <div class="right-panel">
          <div class="panel-header">
            共 {{ tempSelected.length }} 人
          </div>
          <div class="selected-list">
            <div v-for="member in tempSelected" :key="member.id" class="selected-item">
              <el-avatar :size="28">{{ (member.realName || member.username || '').charAt(0) }}</el-avatar>
              <span class="name">{{ member.realName || member.username }}</span>
              <el-icon class="remove-icon" @click="removeTempMember(member)"><Close /></el-icon>
            </div>
          </div>
        </div>
      </div>
      
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmSelect">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, watch, onMounted, computed } from 'vue'
import request from '@/utils/request'
import { Plus, Edit, Search, Folder, ArrowRight, Check, Close } from '@element-plus/icons-vue'

const props = defineProps({
  modelValue: {
    type: [Number, Array, Object],
    default: null
  },
  multiple: {
    type: Boolean,
    default: false
  },
  placeholder: {
    type: String,
    default: '选择成员'
  }
})

const emit = defineEmits(['update:modelValue', 'change', 'confirm'])

const dialogVisible = ref(false)
const searchKey = ref('')
const memberList = ref([])
const deptList = ref([])
const breadcrumb = ref([])
const selectedMembers = ref([])
const tempSelected = ref([])
const loading = ref(false)

// 初始化时加载已选成员
watch(() => props.modelValue, async (val) => {
  if (val) {
    if (Array.isArray(val)) {
      selectedMembers.value = val.filter(m => m && m.id)
    } else if (typeof val === 'object' && val.id) {
      selectedMembers.value = [val]
    }
  } else {
    selectedMembers.value = []
  }
}, { immediate: true })

// 过滤成员
const filteredMembers = computed(() => {
  if (!searchKey.value) return memberList.value
  const key = searchKey.value.toLowerCase()
  return memberList.value.filter(m => 
    (m.realName?.toLowerCase().includes(key) || m.username?.toLowerCase().includes(key))
  )
})

// 打开弹窗
const openDialog = async () => {
  dialogVisible.value = true
  tempSelected.value = [...selectedMembers.value]
  breadcrumb.value = []
  await loadDeptData(null)
}

// 加载部门数据（从OA系统）
const loadDeptData = async (deptId, breadcrumbIndex) => {
  loading.value = true
  try {
    // 更新面包屑
    if (deptId === null) {
      breadcrumb.value = []
    } else if (breadcrumbIndex !== undefined) {
      breadcrumb.value = breadcrumb.value.slice(0, breadcrumbIndex + 1)
    }
    
    // 加载部门树
    const deptRes = await request.get('/system/user/oa/depts/tree')
    const deptTree = deptRes.data || []
    
    if (deptId === null) {
      deptList.value = deptTree
    } else {
      const findChildren = (list, id) => {
        for (const dept of list) {
          if (dept.id === id) {
            if (breadcrumbIndex === undefined) {
              breadcrumb.value.push(dept)
            }
            return dept.children || []
          }
          if (dept.children) {
            const result = findChildren(dept.children, id)
            if (result) return result
          }
        }
        return []
      }
      deptList.value = findChildren(deptTree, deptId)
    }
    
    // 加载该部门的成员
    let memberRes
    if (deptId) {
      memberRes = await request.get(`/system/user/oa/depts/${deptId}/users`)
    } else {
      memberRes = await request.get('/system/user/oa/users')
    }
    memberList.value = memberRes.data || []
  } catch (e) {
    console.error('加载数据失败:', e)
  } finally {
    loading.value = false
  }
}

// 判断成员是否已选
const isMemberSelected = (member) => {
  return tempSelected.value.some(m => m.id === member.id)
}

// 切换成员选择
const toggleMember = (member) => {
  const index = tempSelected.value.findIndex(m => m.id === member.id)
  if (index >= 0) {
    tempSelected.value.splice(index, 1)
  } else {
    if (props.multiple) {
      tempSelected.value.push(member)
    } else {
      tempSelected.value = [member]
    }
  }
}

// 从临时列表移除
const removeTempMember = (member) => {
  const index = tempSelected.value.findIndex(m => m.id === member.id)
  if (index >= 0) tempSelected.value.splice(index, 1)
}

// 确认选择
const confirmSelect = () => {
  selectedMembers.value = [...tempSelected.value]
  const value = props.multiple 
    ? selectedMembers.value
    : (selectedMembers.value[0] || null)
  emit('update:modelValue', value)
  emit('change', value, selectedMembers.value)
  emit('confirm', selectedMembers.value)  // 触发 confirm 事件
  dialogVisible.value = false
}

// 暴露 open 方法供外部调用
const open = () => {
  openDialog()
}

defineExpose({ open })

// 移除已选成员
const removeMember = (member) => {
  const index = selectedMembers.value.findIndex(m => m.id === member.id)
  if (index >= 0) {
    selectedMembers.value.splice(index, 1)
    const value = props.multiple 
      ? selectedMembers.value
      : (selectedMembers.value[0] || null)
    emit('update:modelValue', value)
    emit('change', value, selectedMembers.value)
  }
}

onMounted(async () => {
  // 初始加载
})
</script>

<style scoped>
.member-select {
  width: 100%;
}

.selected-members {
  min-height: 24px;
  padding: 2px;
  cursor: pointer;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
}

.member-dialog-body {
  display: flex;
  height: 400px;
  border: 1px solid #f5f5f5;
}

.left-panel {
  flex: 1;
  padding: 10px 12px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  border-right: 1px solid #f5f5f5;
}

.dept-nav {
  margin-bottom: 12px;
  font-size: 12px;
}

.nav-item {
  color: #38adff;
  cursor: pointer;
}

.nav-item:hover {
  text-decoration: underline;
}

.nav-sep {
  color: #999;
  margin: 0 5px;
}

.dept-member-list {
  flex: 1;
  overflow-y: auto;
}

.dept-item {
  display: flex;
  align-items: center;
  padding: 8px 6px;
  cursor: pointer;
  border-radius: 4px;
  font-size: 13px;
}

.dept-item:hover {
  background: #f5f7fa;
}

.dept-item .el-icon {
  margin-right: 6px;
  color: #f0ad4e;
}

.arrow-icon {
  margin-left: auto;
  color: #c0c4cc !important;
}

.member-item {
  display: flex;
  align-items: center;
  padding: 8px 6px;
  cursor: pointer;
  border-radius: 4px;
  gap: 8px;
  font-size: 13px;
}

.member-item:hover {
  background: #f5f7fa;
}

.member-item.selected {
  background: #ecf5ff;
}

.member-name {
  flex: 1;
}

.right-panel {
  width: 180px;
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
}

.panel-header {
  font-size: 13px;
  color: #606266;
  margin-bottom: 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid #f5f5f5;
}

.selected-list {
  flex: 1;
  overflow-y: auto;
}

.selected-item {
  display: flex;
  align-items: center;
  padding: 6px 4px;
  border-radius: 4px;
}

.selected-item:hover {
  background: #f5f7fa;
}

.selected-item:hover .remove-icon {
  display: block;
}

.selected-item .name {
  margin-left: 8px;
  flex: 1;
  font-size: 12px;
}

.remove-icon {
  display: none;
  cursor: pointer;
  color: #909399;
}

.remove-icon:hover {
  color: #f56c6c;
}
</style>
