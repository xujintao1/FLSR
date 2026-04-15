<template>
  <el-dialog
    v-model="visible"
    title="选择人员"
    width="900px"
    append-to-body
    class="user-select-dialog"
    @open="loadData"
  >
    <div class="dialog-content">
      <!-- 左侧：组织架构 -->
      <div class="left-panel">
        <div class="panel-header">
          <span>组织架构</span>
        </div>
        <div class="search-box">
          <el-input
            v-model="searchKey"
            placeholder="搜索部门或人员"
            clearable
            :prefix-icon="Search"
          />
        </div>
        <div class="tree-wrapper" v-loading="loading">
          <el-tree
            ref="treeRef"
            :data="treeData"
            :props="treeProps"
            node-key="nodeKey"
            :filter-node-method="filterNode"
            :default-expanded-keys="defaultExpandedKeys"
            show-checkbox
            check-strictly
            @check-change="handleCheckChange"
          >
            <template #default="{ node, data }">
              <div class="tree-node">
                <el-icon v-if="data.isDept" class="dept-icon"><Folder /></el-icon>
                <el-icon v-else class="user-icon"><User /></el-icon>
                <span class="node-name">{{ data.label }}</span>
                <span v-if="data.isDept && data.userCount" class="node-count">({{ data.userCount }}人)</span>
              </div>
            </template>
          </el-tree>
        </div>
      </div>

      <!-- 右侧：已选人员 -->
      <div class="right-panel">
        <div class="panel-header">
          <span>已选人员<span class="select-mode-hint" v-if="!multiple">（单选）</span></span>
          <span class="selected-count">{{ selectedUsers.length }}人</span>
          <el-button type="danger" link @click="clearAll" v-if="selectedUsers.length > 0">
            清空
          </el-button>
        </div>
        <div class="selected-list">
          <div
            v-for="user in selectedUsers"
            :key="user.nodeKey"
            class="selected-item"
          >
            <div class="user-avatar">
              <el-icon><User /></el-icon>
            </div>
            <div class="user-name">{{ user.label }}</div>
            <div class="user-details">
              <span class="user-dept">{{ user.deptName }}</span>
              <span class="user-position">{{ user.position || '-' }}</span>
            </div>
            <el-icon class="remove-icon" @click="removeUser(user)">
              <Close />
            </el-icon>
          </div>
        </div>
      </div>
    </div>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="confirm">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch, nextTick } from 'vue'
import { Close, Search, Folder, User } from '@element-plus/icons-vue'
import { useOaOrganizationStore } from '@/store/oaOrganization'
import { pinyin, match } from 'pinyin-pro'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  multiple: { type: Boolean, default: true },
  selected: { type: Array, default: () => [] }
})

const emit = defineEmits(['update:modelValue', 'select'])

const orgStore = useOaOrganizationStore()

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const treeRef = ref(null)
const searchKey = ref('')
const treeData = ref([])
const defaultExpandedKeys = ref([])
const selectedUsers = ref([])
const loading = ref(false)
const nodeMap = ref(new Map())

const treeProps = {
  children: 'children',
  label: 'label'
}

// 加载数据（使用全局缓存）
const loadData = async () => {
  loading.value = true
  selectedUsers.value = []
  
  try {
    await orgStore.loadOrganization()
    treeData.value = orgStore.treeData
    nodeMap.value = new Map(orgStore.nodeMap)
    
    if (treeData.value.length > 0) {
      defaultExpandedKeys.value = [treeData.value[0].nodeKey]
    }
  } catch (e) {
    console.error('加载OA数据失败', e)
  } finally {
    loading.value = false
  }
}

// 获取节点下所有用户
const getAllUserNodes = (node) => {
  const users = []
  if (!node.isDept) {
    users.push({ ...node })
  }
  if (node.children) {
    for (const child of node.children) {
      users.push(...getAllUserNodes(child))
    }
  }
  return users
}

// 处理勾选变化
const handleCheckChange = (data, checked) => {
  const node = nodeMap.value.get(data.nodeKey)
  if (!node) return
  
  // 单选模式
  if (!props.multiple && checked) {
    if (selectedUsers.value.length > 0) {
      const oldKeys = selectedUsers.value.map(u => u.nodeKey)
      selectedUsers.value = []
      nextTick(() => {
        for (const key of oldKeys) {
          treeRef.value?.setChecked(key, false, false)
        }
      })
    }
  }
  
  if (node.isDept) {
    // 单选不允许选部门
    if (!props.multiple) {
      nextTick(() => treeRef.value?.setChecked(data.nodeKey, false, false))
      return
    }
    
    // 勾选部门：同时勾选所有子节点
    const setChildrenChecked = (n) => {
      if (n.children) {
        for (const child of n.children) {
          treeRef.value?.setChecked(child.nodeKey, checked, false)
          setChildrenChecked(child)
        }
      }
    }
    nextTick(() => setChildrenChecked(node))
    
    // 更新已选人员
    const deptUsers = getAllUserNodes(node)
    if (checked) {
      for (const u of deptUsers) {
        if (!selectedUsers.value.find(s => s.nodeKey === u.nodeKey)) {
          selectedUsers.value.push(u)
        }
      }
    } else {
      selectedUsers.value = selectedUsers.value.filter(
        s => !deptUsers.find(u => u.nodeKey === s.nodeKey)
      )
    }
  } else {
    // 勾选人员
    if (checked) {
      if (!selectedUsers.value.find(s => s.nodeKey === node.nodeKey)) {
        selectedUsers.value.push({ ...node })
      }
    } else {
      selectedUsers.value = selectedUsers.value.filter(s => s.nodeKey !== node.nodeKey)
    }
  }
}

// 移除用户
const removeUser = (user) => {
  selectedUsers.value = selectedUsers.value.filter(s => s.nodeKey !== user.nodeKey)
  treeRef.value?.setChecked(user.nodeKey, false, false)
}

// 清空
const clearAll = () => {
  selectedUsers.value = []
  treeRef.value?.setCheckedKeys([])
}

// 检查文本是否匹配搜索值（支持汉字、拼音全拼、拼音首字母）
const matchText = (text, searchValue) => {
  if (!text || !searchValue) return false
  const lowerSearchValue = searchValue.toLowerCase()
  
  // 1. 汉字匹配
  if (text.includes(searchValue)) return true
  
  // 2. 拼音全拼匹配（如 "zhangsan" 匹配 "张三"）
  const fullPinyin = pinyin(text, { toneType: 'none', type: 'array' }).join('').toLowerCase()
  if (fullPinyin.includes(lowerSearchValue)) return true
  
  // 3. 拼音首字母匹配（如 "zs" 匹配 "张三"）
  const firstLetters = pinyin(text, { pattern: 'first', toneType: 'none', type: 'array' }).join('').toLowerCase()
  if (firstLetters.includes(lowerSearchValue)) return true
  
  // 4. 使用 pinyin-pro 的 match 函数进行模糊匹配
  if (match(text, searchValue)) return true
  
  return false
}

// 过滤节点 - 支持汉字、拼音全拼、拼音首字母搜索
const filterNode = (value, data) => {
  if (!value) return true
  return matchText(data.label || '', value)
}

watch(searchKey, (val) => {
  treeRef.value?.filter(val)
})

// 确认
const confirm = () => {
  // 转换为统一格式
  const result = selectedUsers.value.map(u => ({
    id: u.id,
    username: u.username || '',
    realName: u.label,
    deptName: u.deptName,
    position: u.position
  }))
  emit('select', result)
  visible.value = false
}
</script>

<style lang="scss" scoped>
.user-select-dialog {
  :deep(.el-dialog__body) {
    padding: 0;
  }
}

.dialog-content {
  display: flex;
  height: 500px;
  border-top: 1px solid #e4e7ed;
  border-bottom: 1px solid #e4e7ed;
}

.left-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  border-right: 1px solid #e4e7ed;
}

.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.panel-header {
  padding: 12px 16px;
  font-weight: 600;
  font-size: 14px;
  color: #333;
  border-bottom: 1px solid #e4e7ed;
  display: flex;
  align-items: center;
  gap: 8px;

  .selected-count {
    font-weight: normal;
    color: #409eff;
  }

  .select-mode-hint {
    font-weight: normal;
    font-size: 12px;
    color: #e6a23c;
  }
}

.search-box {
  padding: 12px 16px;
  border-bottom: 1px solid #f0f0f0;
}

.tree-wrapper {
  flex: 1;
  overflow-y: auto;
  padding: 8px;

  .tree-node {
    display: flex;
    align-items: center;
    gap: 6px;

    .dept-icon {
      color: #e6a23c;
    }

    .user-icon {
      color: #409eff;
    }

    .node-name {
      color: #333;
    }

    .node-count {
      color: #999;
      font-size: 12px;
    }
  }
}

.selected-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}

.selected-item {
  display: flex;
  align-items: center;
  padding: 10px 12px;
  border-radius: 6px;
  background: #f5f7fa;
  margin-bottom: 8px;
  gap: 10px;

  .user-avatar {
    width: 36px;
    height: 36px;
    border-radius: 50%;
    background: #409eff;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    
    .el-icon {
      color: #fff;
      font-size: 18px;
    }
  }

  .user-name {
    font-size: 14px;
    color: #333;
    font-weight: 500;
    white-space: nowrap;
  }

  .user-details {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: 2px;
    min-width: 0;

    .user-dept {
      font-size: 12px;
      color: #666;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
      max-width: 100%;
    }

    .user-position {
      font-size: 12px;
      color: #999;
    }
  }

  .remove-icon {
    cursor: pointer;
    color: #999;
    flex-shrink: 0;
    margin-left: 8px;
    
    &:hover {
      color: #f56c6c;
    }
  }
}
</style>
