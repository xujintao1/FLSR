<template>
  <div class="tabs-view">
    <div class="tabs-scroll" ref="scrollContainer">
      <div class="tabs-content">
        <div
          v-for="tag in visitedTags"
          :key="tag.path"
          class="tab-item"
          :class="{ active: isActive(tag) }"
          @click="goTo(tag)"
          @contextmenu.prevent="openContextMenu($event, tag)"
        >
          <span class="tab-dot" :class="{ 'active-dot': isActive(tag) }"></span>
          <span class="tab-title">{{ tag.title }}</span>
          <el-icon
            v-if="!isAffix(tag)"
            class="tab-close"
            @click.stop="closeTag(tag)"
          >
            <Close />
          </el-icon>
        </div>
      </div>
    </div>
    <div class="tabs-action">
      <el-dropdown trigger="click" @command="handleDropdownCmd">
        <el-icon class="action-btn"><ArrowDown /></el-icon>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="refreshCurrent">
              <el-icon><Refresh /></el-icon>刷新当前
            </el-dropdown-item>
            <el-dropdown-item command="closeCurrent" :disabled="isAffix(currentTag)" divided>
              <el-icon><Close /></el-icon>关闭当前
            </el-dropdown-item>
            <el-dropdown-item command="closeOther">
              <el-icon><CircleClose /></el-icon>关闭其他
            </el-dropdown-item>
            <el-dropdown-item command="closeLeft">
              <el-icon><Back /></el-icon>关闭左侧
            </el-dropdown-item>
            <el-dropdown-item command="closeRight">
              <el-icon><Right /></el-icon>关闭右侧
            </el-dropdown-item>
            <el-dropdown-item command="closeAll" divided>
              <el-icon><Remove /></el-icon>关闭全部
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
    <!-- 右键菜单 -->
    <ul
      v-show="contextMenuVisible"
      class="context-menu"
      :style="{ left: contextMenuLeft + 'px', top: contextMenuTop + 'px' }"
    >
      <li @click="refreshSelected">
        <el-icon><Refresh /></el-icon>刷新页面
      </li>
      <li v-if="!isAffix(selectedTag)" @click="closeSelectedTag">
        <el-icon><Close /></el-icon>关闭当前
      </li>
      <li @click="closeOtherTags">
        <el-icon><CircleClose /></el-icon>关闭其他
      </li>
      <li @click="closeLeftTags">
        <el-icon><Back /></el-icon>关闭左侧
      </li>
      <li @click="closeRightTags">
        <el-icon><Right /></el-icon>关闭右侧
      </li>
      <li @click="closeAllTags">
        <el-icon><Remove /></el-icon>关闭全部
      </li>
    </ul>
  </div>
</template>

<script setup>
import { ref, watch, computed, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Close, Refresh, CircleClose, Back, Right, Remove, ArrowDown } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const visitedTags = ref([])
const contextMenuVisible = ref(false)
const contextMenuLeft = ref(0)
const contextMenuTop = ref(0)
const selectedTag = ref(null)
const scrollContainer = ref(null)

// 固定标签（首页不可关闭）
const affixTags = [
  { path: '/dashboard', title: '首页', name: 'Dashboard' }
]

const isActive = (tag) => tag.path === route.path

const isAffix = (tag) => {
  if (!tag) return false
  return affixTags.some(t => t.path === tag.path)
}

const addTag = () => {
  const { path, meta, name } = route
  if (!path || path === '/login') return
  
  const title = meta.title || name || '未命名'
  const exists = visitedTags.value.some(t => t.path === path)
  if (!exists) {
    visitedTags.value.push({ path, title, name })
    saveTags()
  }
}

const goTo = (tag) => {
  router.push(tag.path)
}

const closeTag = (tag) => {
  if (!tag || isAffix(tag)) return
  const index = visitedTags.value.findIndex(t => t.path === tag.path)
  if (index === -1) return
  visitedTags.value.splice(index, 1)
  saveTags()
  
  if (isActive(tag)) {
    const lastTag = visitedTags.value[visitedTags.value.length - 1]
    if (lastTag) {
      router.push(lastTag.path)
    } else {
      router.push('/dashboard')
    }
  }
}

const closeSelectedTag = () => {
  closeTag(selectedTag.value)
  contextMenuVisible.value = false
}

const closeOtherTags = () => {
  visitedTags.value = visitedTags.value.filter(
    t => isAffix(t) || t.path === selectedTag.value?.path
  )
  saveTags()
  if (selectedTag.value) {
    router.push(selectedTag.value.path)
  }
  contextMenuVisible.value = false
}

const closeLeftTags = () => {
  const index = visitedTags.value.findIndex(t => t.path === selectedTag.value?.path)
  if (index > 0) {
    visitedTags.value = visitedTags.value.filter(
      (t, i) => i >= index || isAffix(t)
    )
    saveTags()
  }
  contextMenuVisible.value = false
}

const closeRightTags = () => {
  const index = visitedTags.value.findIndex(t => t.path === selectedTag.value?.path)
  if (index >= 0) {
    visitedTags.value = visitedTags.value.filter(
      (t, i) => i <= index || isAffix(t)
    )
    saveTags()
  }
  contextMenuVisible.value = false
}

const closeAllTags = () => {
  visitedTags.value = visitedTags.value.filter(t => isAffix(t))
  saveTags()
  router.push('/dashboard')
  contextMenuVisible.value = false
}

const refreshSelected = () => {
  contextMenuVisible.value = false
  if (selectedTag.value) {
    // 通过重定向刷新
    const { path } = selectedTag.value
    router.replace('/redirect' + path)
  }
}

const openContextMenu = (e, tag) => {
  selectedTag.value = tag
  contextMenuLeft.value = e.clientX
  contextMenuTop.value = e.clientY
  contextMenuVisible.value = true
}

const closeContextMenu = () => {
  contextMenuVisible.value = false
}

// 持久化标签到sessionStorage
const saveTags = () => {
  sessionStorage.setItem('visitedTags', JSON.stringify(visitedTags.value))
}

const loadTags = () => {
  const saved = sessionStorage.getItem('visitedTags')
  if (saved) {
    try {
      visitedTags.value = JSON.parse(saved)
    } catch (e) {
      visitedTags.value = []
    }
  }
  // 确保固定标签存在
  affixTags.forEach(affix => {
    if (!visitedTags.value.some(t => t.path === affix.path)) {
      visitedTags.value.unshift(affix)
    }
  })
}

// 监听路由变化
watch(
  () => route.path,
  () => {
    addTag()
    // 滚动到当前标签
    nextTick(() => {
      const container = scrollContainer.value
      if (container) {
        const activeEl = container.querySelector('.tab-item.active')
        if (activeEl) {
          activeEl.scrollIntoView({ behavior: 'smooth', inline: 'center', block: 'nearest' })
        }
      }
    })
  }
)

// 点击其他地方关闭右键菜单
watch(contextMenuVisible, (val) => {
  if (val) {
    document.addEventListener('click', closeContextMenu, { once: true })
  }
})

const currentTag = computed(() => visitedTags.value.find(t => t.path === route.path))

const handleDropdownCmd = (cmd) => {
  const tag = currentTag.value
  if (!tag) return
  selectedTag.value = tag
  switch (cmd) {
    case 'refreshCurrent': refreshSelected(); break
    case 'closeCurrent': closeTag(tag); break
    case 'closeOther': closeOtherTags(); break
    case 'closeLeft': closeLeftTags(); break
    case 'closeRight': closeRightTags(); break
    case 'closeAll': closeAllTags(); break
  }
}

onMounted(() => {
  loadTags()
  addTag()
})
</script>

<style lang="scss" scoped>
.tabs-view {
  position: relative;
  background: #f5f5f5;
  padding: 6px 0 0 10px;
  display: flex;
  align-items: flex-end;
}

.tabs-scroll {
  flex: 1;
  overflow-x: auto;
  overflow-y: hidden;
  white-space: nowrap;
  min-width: 0;
  
  &::-webkit-scrollbar {
    height: 0;
  }
}

.tabs-action {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  padding: 0 12px;
  height: 32px;
  border-left: 1px solid #e4e7ed;
  background: #fff;
  
  .action-btn {
    font-size: 16px;
    color: #666;
    cursor: pointer;
    padding: 4px;
    border-radius: 4px;
    transition: all 0.2s;
    
    &:hover {
      color: #409EFF;
      background: #ecf5ff;
    }
  }
}

.tabs-content {
  display: flex;
  align-items: flex-end;
  gap: 4px;
}

.tab-item {
  display: inline-flex;
  align-items: center;
  height: 32px;
  padding: 0 12px;
  font-size: 13px;
  color: #666;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-bottom: none;
  border-radius: 4px 4px 0 0;
  cursor: pointer;
  user-select: none;
  transition: all 0.2s;
  flex-shrink: 0;
  position: relative;
  
  &:hover {
    color: #409EFF;
  }
  
  &.active {
    color: #409EFF;
    background: #fff;
    border-color: #e4e7ed;
    
    &::after {
      content: '';
      position: absolute;
      bottom: -1px;
      left: 0;
      right: 0;
      height: 2px;
      background: #409EFF;
    }
    
    .tab-dot {
      background: #409EFF;
    }
    
    .tab-close:hover {
      color: #fff;
      background: #409EFF;
    }
  }
}

.tab-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #ddd;
  margin-right: 6px;
  flex-shrink: 0;
  transition: background 0.2s;
  
  &.active-dot {
    background: #409EFF;
  }
}

.tab-title {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  line-height: 1;
}

.tab-close {
  font-size: 12px;
  margin-left: 6px;
  border-radius: 50%;
  padding: 2px;
  transition: all 0.2s;
  color: #999;
  
  &:hover {
    color: #fff;
    background: #b4bccc;
  }
}

.context-menu {
  position: fixed;
  z-index: 3000;
  background: #fff;
  border-radius: 6px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  padding: 4px 0;
  margin: 0;
  list-style: none;
  min-width: 150px;
  
  li {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px 16px;
    font-size: 13px;
    color: #333;
    cursor: pointer;
    transition: all 0.15s;
    
    .el-icon {
      font-size: 14px;
      color: #999;
    }
    
    &:hover {
      background: #f5f7fa;
      color: #409EFF;
      
      .el-icon {
        color: #409EFF;
      }
    }
  }
}
</style>
