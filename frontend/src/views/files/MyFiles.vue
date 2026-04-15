<template>
  <div class="file-manager">
    <div class="sidebar" :style="{ width: sidebarWidth + 'px' }">
      <div class="sidebar-header">
        <span class="sidebar-title">文件目录</span>
        <el-tooltip content="新建文件夹">
          <el-icon class="add-btn" @click="fm.showCreateFolder(0)"><FolderAdd /></el-icon>
        </el-tooltip>
      </div>
      <el-tree ref="treeRef" :data="folderTree" :props="{ label: 'name', children: 'children' }" node-key="id" highlight-current :expand-on-click-node="false" @node-click="onFolderClick">
        <template #default="{ data }">
          <span
            class="folder-node"
            :class="{ 'drag-over': dragOverTreeFolderId === data.id }"
            @dragover.prevent="onTreeNodeDragOver(data, $event)"
            @dragleave="onTreeNodeDragLeave(data)"
            @drop.prevent="onTreeNodeDrop(data, $event)"
          >
            <el-icon><Folder /></el-icon>
            <span class="node-label">{{ data.name }}</span>
            <span class="node-actions">
              <el-icon @click.stop="fm.showCreateFolder(data.id)" title="新建子文件夹"><Plus /></el-icon>
              <el-icon @click.stop="fm.startRenameFolder(data)" title="重命名"><Edit /></el-icon>
              <el-icon @click.stop="fm.startMoveFolder(data)" title="移动"><Rank /></el-icon>
              <el-icon @click.stop="fm.deleteFolder(data, refresh)" title="删除"><Delete /></el-icon>
              <el-icon @click.stop="fm.openPermission(data, 2)" title="权限管理"><Setting /></el-icon>
            </span>
          </span>
        </template>
      </el-tree>
      <div class="storage-info" v-if="storageData">
        <div class="storage-label">存储空间</div>
        <el-progress :percentage="storageData.percentage" :stroke-width="6" :color="storageData.percentage > 80 ? '#f56c6c' : '#409eff'" />
        <div class="storage-text">{{ storageData.usedStr }} / {{ storageData.quotaStr }}</div>
      </div>
    </div>
    <div class="resize-bar" @mousedown="startResize"></div>

    <div class="main-area">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item @click="navigateTo(null)"><span class="breadcrumb-link">全部文件</span></el-breadcrumb-item>
            <el-breadcrumb-item v-for="crumb in breadcrumbs" :key="crumb.id" @click="navigateTo(crumb)"><span class="breadcrumb-link">{{ crumb.name }}</span></el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="toolbar-right">
          <el-input v-model="fm.searchKeyword.value" placeholder="搜索文件名" clearable style="width:180px;margin-right:8px" @keyup.enter="loadFiles" @clear="loadFiles">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-select v-model="fm.filterExt.value" placeholder="文件类型" clearable style="width:110px;margin-right:8px" @change="loadFiles">
            <el-option label="PDF" value="pdf" /><el-option label="Word" value="docx" /><el-option label="Excel" value="xlsx" /><el-option label="图片" value="jpg" /><el-option label="压缩包" value="zip" />
          </el-select>
          <el-select v-model="fm.filterTagId.value" placeholder="标签筛选" clearable style="width:120px" @change="loadFiles">
            <el-option v-for="tag in fm.allTags.value" :key="tag.id" :label="tag.name" :value="tag.id" />
          </el-select>
          <el-button type="primary" @click="triggerUpload"><el-icon><Upload /></el-icon> 上传文件</el-button>
          <el-button type="success" @click="triggerFolderUpload"><el-icon><FolderAdd /></el-icon> 上传文件夹</el-button>
          <el-button @click="fm.showCreateFolder(currentFolderId)"><el-icon><FolderAdd /></el-icon> 新建文件夹</el-button>
          <el-button type="warning" @click="syncMyFiles" :loading="syncing"><el-icon><Refresh /></el-icon> 同步</el-button>
          <input ref="fileInput" type="file" multiple style="display:none" @change="handleFileSelect" />
          <input ref="folderInput" type="file" multiple webkitdirectory directory style="display:none" @change="handleFolderSelect" />
        </div>
      </div>

      <div class="batch-bar" v-if="fm.selectedRows.value.length > 0">
        <span>已选 {{ fm.selectedRows.value.length }} 项</span>
        <el-button size="small" type="danger" @click="fm.batchDelete(fm.selectedRows.value, refresh)" v-if="fm.selectedRows.value.some(r => r.isOwner)">批量删除</el-button>
        <el-button size="small" @click="fm.startBatchMove(fm.selectedRows.value, `批量移动 ${fm.selectedRows.value.filter(r=>!r.isFolder).length} 个文件`)">批量移动</el-button>
        <el-button size="small" @click="fm.batchDownload(fm.selectedRows.value)">批量下载</el-button>
      </div>

      <FileTable
        :data="displayList" :loading="fm.loading.value" :total="fm.total.value"
        :page="fm.page.value" :pageSize="fm.pageSize.value" :show-shared-tag="true"
        :enable-drag="true"
        :get-file-icon="fm.getFileIcon" :parse-tag-ids="fm.parseTagIds" :get-tag-name="fm.getTagName" :get-tag-color="fm.getTagColor"
        @update:page="v => { fm.page.value = v }" @update:pageSize="v => { fm.pageSize.value = v }"
        @selection-change="fm.onSelectionChange" @dblclick-row="onDblClick" @page-change="loadFiles"
        @row-drag-start="onRowDragStart"
        @row-drag-drop="onRowDropToFolderRow"
      >
        <template #actions="{ row }">
          <template v-if="row.isFolder">
            <el-button size="small" type="primary" @click="openFolderRow(row)">打开</el-button>
            <el-button size="small" @click="fm.startRenameFolder(row)">重命名</el-button>
            <el-dropdown trigger="click" @command="cmd => onFolderCmd(cmd, row)">
              <el-button size="small">更多<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="move">移动</el-dropdown-item>
                  <el-dropdown-item command="permission">权限管理</el-dropdown-item>
                  <el-dropdown-item command="copyToDept">复制到部门文件</el-dropdown-item>
                  <el-dropdown-item command="copyToCompany" v-if="isAdmin">复制到公司文件</el-dropdown-item>
                  <el-dropdown-item command="delete" divided>移至回收站</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button v-if="row.canView" size="small" @click="fm.previewFile(row)">预览</el-button>
            <el-button v-if="row.canDownload" size="small" @click="fm.downloadFile(row)">下载</el-button>
            <el-dropdown trigger="click" @command="cmd => onFileCmd(cmd, row)">
              <el-button size="small">更多<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="rename" v-if="row.isOwner">重命名</el-dropdown-item>
                  <el-dropdown-item command="favorite">{{ row.isFavorite ? '取消收藏' : '收藏' }}</el-dropdown-item>
                  <el-dropdown-item command="share" v-if="row.canShare">分享</el-dropdown-item>
                  <el-dropdown-item command="permission" v-if="row.canGrant">权限管理</el-dropdown-item>
                  <el-dropdown-item command="version" v-if="row.isOwner || row.canView">版本历史</el-dropdown-item>
                  <el-dropdown-item command="tags" v-if="row.isOwner">标签管理</el-dropdown-item>
                  <el-dropdown-item command="move" v-if="row.isOwner">移动到...</el-dropdown-item>
                  <el-dropdown-item command="copyToDept">复制到部门文件</el-dropdown-item>
                  <el-dropdown-item command="copyToCompany" v-if="isAdmin">复制到公司文件</el-dropdown-item>
                  <el-dropdown-item command="delete" v-if="row.isOwner" divided>移至回收站</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </template>
      </FileTable>
    </div>

    <FileDialogs :fm="fm" :on-refresh="refresh" />

    <!-- 选择部门对话框 -->
    <el-dialog v-model="deptSelectVisible" title="选择目标部门" width="500px">
      <p style="margin-bottom:12px;color:#666">请选择要复制到的部门：</p>
      <el-tree :data="deptTree" :props="{ label: 'dept_name', children: 'children' }" highlight-current default-expand-all @node-click="onDeptNodeClick">
        <template #default="{ data }">
          <span><el-icon><Folder /></el-icon> {{ data.dept_name }}</span>
        </template>
      </el-tree>
      <div v-if="selectedDeptName" style="margin-top:12px;color:#409eff">已选择：{{ selectedDeptName }}</div>
      <template #footer>
        <el-button @click="deptSelectVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmCopyToDept">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Setting, Edit, Delete, Rank } from '@element-plus/icons-vue'
import { useFileManager } from '@/composables/useFileManager'
import { useUserStore } from '@/utils/store'
import FileTable from '@/components/files/FileTable.vue'
import FileDialogs from '@/components/files/FileDialogs.vue'
import request from '@/utils/request'
import axios from 'axios'

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)
const fm = useFileManager()
const treeRef = ref()
const fileInput = ref()
const folderInput = ref()
const folderTree = ref([])
const currentFolderId = ref(null)
const breadcrumbs = ref([])
const storageData = ref(null)
const syncing = ref(false)
const sidebarWidth = ref(220)
const deptSelectVisible = ref(false)
const deptTree = ref([])
const selectedDeptName = ref('')
const copyPendingIds = ref([])
const copyPendingType = ref('file')
const dragItem = ref(null)
const dragOverTreeFolderId = ref(null)

const displayList = computed(() => {
  const kw = fm.searchKeyword.value
  const ext = fm.filterExt.value
  const allFolders = fm.folderList.value.map(f => ({
    ...f, isFolder: true, isOwner: f.ownerId === fm.currentUserId.value,
    rowKey: `folder_${f.id}`, fileSizeStr: `${f.fileCount || 0} 项`, uploaderName: f.ownerName, version: '-', children: undefined
  }))
  const folders = ext ? [] : (kw ? allFolders.filter(f => f.name && f.name.toLowerCase().includes(kw.toLowerCase())) : allFolders)
  const files = fm.fileList.value.map(f => ({ ...f, isFolder: false, rowKey: `file_${f.id}` }))
  if (fm.filterTagId.value) {
    const filtered = files.filter(f => f.tagIds && fm.parseTagIds(f.tagIds).includes(fm.filterTagId.value))
    return [...folders, ...filtered]
  }
  return [...folders, ...files]
})

onMounted(async () => {
  fm.loadAllTags()
  loadFolderTree()
  loadStorageInfo()
  try { await request.post('/minio-sync/sync-my-files') } catch (e) { /* 静默同步 */ }
  loadFiles()
})

async function loadFolderTree() {
  const res = await request.get('/folders/tree?parentId=0')
  if (res.code === 200) folderTree.value = res.data
}
async function loadStorageInfo() {
  const res = await request.get('/files/storage-info')
  if (res.code === 200) storageData.value = res.data
}

function extractDirectChildren(treeData, parentId) {
  if (!parentId || parentId === 0) return (treeData || []).map(n => ({ ...n, children: undefined }))
  const found = findDirectChildrenByParentId(treeData, parentId)
  return Array.isArray(found) ? found : []
}

function findDirectChildrenByParentId(treeData, parentId) {
  for (const node of (treeData || [])) {
    if (node.id === parentId) return (node.children || []).map(n => ({ ...n, children: undefined }))
    if (node.children?.length) {
      const found = findDirectChildrenByParentId(node.children, parentId)
      if (found !== null) return found
    }
  }
  return null
}

function flattenFolders(tree) {
  const result = []
  for (const node of (tree || [])) {
    result.push({ ...node, children: undefined })
    if (node.children?.length) result.push(...flattenFolders(node.children))
  }
  return result
}

async function loadFiles() {
  fm.loading.value = true
  try {
    const hasSearch = !!(fm.searchKeyword.value || fm.filterExt.value)
    fm.folderList.value = hasSearch ? flattenFolders(folderTree.value) : extractDirectChildren(folderTree.value, currentFolderId.value || 0)
    const params = new URLSearchParams({ page: fm.page.value, size: fm.pageSize.value })
    if (!hasSearch && currentFolderId.value) params.append('folderId', currentFolderId.value)
    if (fm.searchKeyword.value) params.append('keyword', fm.searchKeyword.value)
    if (fm.filterExt.value) params.append('fileExt', fm.filterExt.value)
    const res = await request.get('/files/list?' + params.toString())
    if (res.code === 200) { fm.fileList.value = res.data.records; fm.total.value = (fm.folderList.value?.length || 0) + res.data.total }
  } finally { fm.loading.value = false }
}

async function refresh() {
  await loadFolderTree()
  await loadFiles()
  await loadStorageInfo()
}

function onFolderClick(data) {
  currentFolderId.value = data.id
  breadcrumbs.value = findFolderPath(folderTree.value, data.id) || [{ id: data.id, name: data.name }]
  fm.page.value = 1; loadFiles()
}
function findFolderPath(tree, targetId, path = []) {
  for (const node of tree) {
    const p = [...path, { id: node.id, name: node.name }]
    if (node.id === targetId) return p
    if (node.children?.length) {
      const f = findFolderPath(node.children, targetId, p)
      if (f !== null) return f
    }
  }
  return null
}
function navigateTo(crumb) {
  if (!crumb) { currentFolderId.value = null; breadcrumbs.value = [] }
  else { currentFolderId.value = crumb.id; const idx = breadcrumbs.value.findIndex(b => b.id === crumb.id); if (idx >= 0) breadcrumbs.value = breadcrumbs.value.slice(0, idx + 1) }
  fm.page.value = 1; loadFiles()
}
function openFolderRow(folder) {
  fm.searchKeyword.value = ''
  fm.filterExt.value = ''
  currentFolderId.value = folder.id
  breadcrumbs.value = findFolderPath(folderTree.value, folder.id) || [{ id: folder.id, name: folder.name }]
  fm.page.value = 1; loadFiles()
  if (treeRef.value) treeRef.value.setCurrentKey(folder.id)
}
function onDblClick(row) { row.isFolder ? openFolderRow(row) : fm.previewFile(row) }

function onRowDragStart(row) {
  if (!row || !row.isOwner) {
    dragItem.value = null
    return
  }
  dragItem.value = {
    id: row.id,
    isFolder: !!row.isFolder,
    name: row.isFolder ? row.name : row.fileName,
    parentId: row.isFolder ? (row.parentId || 0) : (row.folderId || 0)
  }
}

function onRowDropToFolderRow(targetRow) {
  if (!targetRow || !targetRow.isFolder || !dragItem.value) return
  moveDraggedItem(targetRow.id, targetRow.name || targetRow.fileName)
}

function onTreeNodeDragOver(nodeData, event) {
  if (!dragItem.value) return
  if (dragItem.value.isFolder && dragItem.value.id === nodeData.id) return
  event.preventDefault()
  dragOverTreeFolderId.value = nodeData.id
}

function onTreeNodeDragLeave(nodeData) {
  if (dragOverTreeFolderId.value === nodeData.id) dragOverTreeFolderId.value = null
}

function onTreeNodeDrop(nodeData, event) {
  if (!dragItem.value) return
  event.preventDefault()
  dragOverTreeFolderId.value = null
  moveDraggedItem(nodeData.id, nodeData.name)
}

async function moveDraggedItem(targetFolderId, targetFolderName) {
  const item = dragItem.value
  if (!item || targetFolderId == null) return
  if (item.isFolder) {
    if (item.id === targetFolderId) {
      dragItem.value = null
      return ElMessage.warning('不能移动到自身')
    }
    if (item.parentId === targetFolderId) {
      dragItem.value = null
      return
    }
    const res = await request.put(`/folders/${item.id}/move`, { parentId: targetFolderId })
    if (res.code !== 200) return ElMessage.error(res.message || '移动失败')
    ElMessage.success(`文件夹已移动到 ${targetFolderName}`)
  } else {
    if (item.parentId === targetFolderId) {
      dragItem.value = null
      return
    }
    const res = await request.post('/files/batch/move', { ids: [item.id], targetFolderId })
    if (res.code !== 200) return ElMessage.error(res.message || '移动失败')
    ElMessage.success(`文件已移动到 ${targetFolderName}`)
  }
  dragItem.value = null
  await refresh()
}

function triggerUpload() { fileInput.value.click() }
function triggerFolderUpload() { folderInput.value.click() }
async function handleFolderSelect(e) {
  const files = Array.from(e.target.files)
  if (!files.length) return
  const folderCreatedMap = {}
  let successCount = 0, failCount = 0
  const baseParentId = currentFolderId.value || 0
  const sortedFiles = files.sort((a, b) => a.webkitRelativePath.localeCompare(b.webkitRelativePath))
  const token = localStorage.getItem('token')
  for (const file of sortedFiles) {
    const relativePath = file.webkitRelativePath
    if (!relativePath) continue
    const parts = relativePath.split('/')
    parts.pop()
    let parentId = baseParentId
    let pathKey = ''
    for (const folderName of parts) {
      pathKey = pathKey ? pathKey + '/' + folderName : folderName
      if (folderCreatedMap[pathKey]) {
        parentId = folderCreatedMap[pathKey]
      } else {
        let folderId = null
        try {
          const findRes = await axios.get(`/api/folders/find?parentId=${parentId}&name=${encodeURIComponent(folderName)}`, { headers: { Authorization: `Bearer ${token}` } })
          if (findRes.data?.code === 200 && findRes.data?.data?.id) {
            folderId = findRes.data.data.id
          }
        } catch (_) { /* 文件夹不存在，需要创建 */ }
        if (!folderId) {
          try {
            const res = await request.post('/folders', { name: folderName, parentId })
            if (res.code === 200) folderId = res.data.id || res.data
          } catch (err) { console.error('创建文件夹失败:', folderName, err) }
        }
        if (folderId) {
          parentId = folderId
          folderCreatedMap[pathKey] = folderId
        }
      }
    }
    try {
      const fd = new FormData()
      fd.append('file', file)
      fd.append('folderId', parentId)
      const res = await request.post('/files/upload', fd)
      if (res.code === 200) successCount++
      else failCount++
    } catch { failCount++ }
  }
  e.target.value = ''
  if (successCount > 0) ElMessage.success(`文件夹上传完成：${successCount} 个文件成功${failCount > 0 ? '，' + failCount + ' 个失败' : ''}`)
  else if (failCount > 0) ElMessage.error('文件夹上传失败')
  refresh()
}
async function handleFileSelect(e) {
  const files = Array.from(e.target.files); if (!files.length) return
  for (const file of files) {
    const fd = new FormData(); fd.append('file', file)
    if (currentFolderId.value) fd.append('folderId', currentFolderId.value)
    const res = await request.post('/files/upload', fd)
    if (res.code === 200) ElMessage.success(`${file.name} 上传成功`)
    else ElMessage.error(`${file.name} 上传失败: ${res.message}`)
  }
  e.target.value = ''; refresh()
}
async function syncMyFiles() {
  syncing.value = true
  try {
    const res = await request.post('/minio-sync/sync-my-files')
    if (res.code === 200) { ElMessage.success(`同步完成：成功 ${res.data.successCount} 个`); refresh() }
    else ElMessage.error(res.message || '同步失败')
  } catch (e) { ElMessage.error('同步失败') } finally { syncing.value = false }
}

async function loadDeptTree() {
  try {
    const res = await request.get('/files/dept-folders')
    if (res.code === 200) deptTree.value = res.data || []
  } catch (e) { console.error(e) }
}

function findLeafDept(nodes) {
  if (!nodes || !nodes.length) return null
  for (const n of nodes) {
    if (n.children && n.children.length) {
      const found = findLeafDept(n.children)
      if (found) return found
    } else if (n.dept_name) {
      return n.dept_name
    }
  }
  return null
}

async function openDeptSelect(ids, type = 'file') {
  copyPendingIds.value = ids
  copyPendingType.value = type
  if (!isAdmin.value) {
    let deptName = userStore.user?.deptName || ''
    if (!deptName) {
      try {
        const infoRes = await request.get('/auth/info')
        if (infoRes.code === 200 && infoRes.data?.user) {
          userStore.user = infoRes.data.user
          localStorage.setItem('user', JSON.stringify(infoRes.data.user))
          deptName = infoRes.data.user.deptName || ''
        }
      } catch (e) { /* ignore */ }
    }
    if (!deptName) {
      try {
        const fRes = await request.get('/files/dept-folders')
        if (fRes.code === 200 && fRes.data?.length) {
          const leaf = findLeafDept(fRes.data)
          if (leaf) deptName = leaf
        }
      } catch (e) { /* ignore */ }
    }
    if (!deptName) { ElMessage.warning('无法获取您的部门信息'); return }
    await ElMessageBox.confirm(`确定将选中的文件复制到部门文件（${deptName}）？`, '复制到部门文件', { type: 'info' })
    const payload = { scope: 2, deptName }
    if (type === 'folder') payload.folderIds = ids
    else payload.ids = ids
    const res = await request.post('/files/copy-to-scope', payload)
    if (res.code === 200) { ElMessage.success(res.message || '复制成功'); refresh() }
    else ElMessage.error(res.message || '复制失败')
    return
  }
  selectedDeptName.value = ''
  loadDeptTree()
  deptSelectVisible.value = true
}

function onDeptNodeClick(data) {
  selectedDeptName.value = data.dept_name || ''
}

async function confirmCopyToDept() {
  if (!selectedDeptName.value) return ElMessage.warning('请选择目标部门')
  const payload = { scope: 2, deptName: selectedDeptName.value }
  if (copyPendingType.value === 'folder') payload.folderIds = copyPendingIds.value
  else payload.ids = copyPendingIds.value
  const res = await request.post('/files/copy-to-scope', payload)
  if (res.code === 200) { ElMessage.success(res.message || '复制成功'); deptSelectVisible.value = false; refresh() }
  else ElMessage.error(res.message || '复制失败')
}

async function copyToCompany(ids, type = 'file') {
  await ElMessageBox.confirm('确定将选中的文件复制到公司文件？', '提示', { type: 'warning' })
  const payload = { scope: 3 }
  if (type === 'folder') payload.folderIds = ids
  else payload.ids = ids
  const res = await request.post('/files/copy-to-scope', payload)
  if (res.code === 200) { ElMessage.success(res.message || '复制成功'); refresh() }
  else ElMessage.error(res.message || '复制失败')
}

function onFolderCmd(cmd, row) {
  if (cmd === 'move') fm.startMoveFolder(row)
  if (cmd === 'permission') fm.openPermission(row, 2)
  if (cmd === 'copyToDept') openDeptSelect([row.id], 'folder')
  if (cmd === 'copyToCompany') copyToCompany([row.id], 'folder')
  if (cmd === 'delete') fm.deleteFolder(row, refresh)
}
function onFileCmd(cmd, row) {
  if (cmd === 'rename') fm.startRenameFile(row)
  if (cmd === 'favorite') fm.toggleFavorite(row)
  if (cmd === 'share') fm.openShare(row)
  if (cmd === 'permission') fm.openPermission(row, 1)
  if (cmd === 'version') fm.showVersions(row)
  if (cmd === 'tags') fm.openTagDialog(row)
  if (cmd === 'move') fm.startMoveFile(row)
  if (cmd === 'copyToDept') openDeptSelect([row.id])
  if (cmd === 'copyToCompany') copyToCompany([row.id])
  if (cmd === 'delete') fm.deleteFile(row, refresh)
}

let startX = 0, startW = 0
function startResize(e) { startX = e.clientX; startW = sidebarWidth.value; document.addEventListener('mousemove', onResize); document.addEventListener('mouseup', stopResize) }
function onResize(e) { sidebarWidth.value = Math.max(160, Math.min(400, startW + (e.clientX - startX))) }
function stopResize() { document.removeEventListener('mousemove', onResize); document.removeEventListener('mouseup', stopResize) }
</script>

<style lang="scss" scoped>
.file-manager { display:flex; height:calc(100vh - 120px); background:#fff; border-radius:8px; overflow:hidden; box-shadow:0 2px 8px rgba(0,0,0,0.06); }
.sidebar { background:#fafafa; border-right:1px solid #e8e8e8; display:flex; flex-direction:column; overflow:hidden; flex-shrink:0;
  .sidebar-header { display:flex; align-items:center; justify-content:space-between; padding:14px 16px; border-bottom:1px solid #e8e8e8; font-weight:600; font-size:14px; color:#333; .add-btn { cursor:pointer; color:#409eff; font-size:18px; &:hover { color:#337ecc } } }
  .el-tree { flex:1; overflow-y:auto; padding:8px 0; background:transparent; }
  .folder-node { display:flex; align-items:center; gap:6px; flex:1; font-size:13px; overflow:hidden; .node-label { flex:1; overflow:hidden; text-overflow:ellipsis; white-space:nowrap } .node-actions { display:none; color:#409eff; gap:2px } &:hover .node-actions { display:flex } &.drag-over { background:#ecf5ff; border-radius:4px; } }
  .storage-info { padding:12px 16px; border-top:1px solid #e8e8e8; .storage-label { font-size:12px; color:#999; margin-bottom:6px } .storage-text { font-size:11px; color:#666; margin-top:4px; text-align:right } }
}
.resize-bar { width:4px; background:transparent; cursor:col-resize; flex-shrink:0; &:hover { background:#e0e0e0 } }
.main-area { flex:1; display:flex; flex-direction:column; overflow:hidden;
  .toolbar { display:flex; align-items:center; justify-content:space-between; padding:12px 16px; border-bottom:1px solid #e8e8e8; flex-shrink:0; .toolbar-left { display:flex; align-items:center; .breadcrumb-link { cursor:pointer; &:hover { color:#409eff } } } .toolbar-right { display:flex; align-items:center; gap:8px; flex-wrap:wrap } }
  .batch-bar { display:flex; align-items:center; gap:12px; padding:8px 16px; background:#ecf5ff; border-bottom:1px solid #d9ecff; font-size:13px; color:#409eff }
}
</style>
