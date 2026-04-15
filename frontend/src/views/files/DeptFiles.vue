<template>
  <div class="file-manager">
    <div class="main-area">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item @click="goRoot" :class="{ clickable: currentDept }">部门文件</el-breadcrumb-item>
            <el-breadcrumb-item v-if="currentDept" @click="goToDeptRoot" :class="{ clickable: pathSegments.length > 0 }">{{ currentDept.dept_name || '未知部门' }}</el-breadcrumb-item>
            <el-breadcrumb-item v-for="(seg, idx) in pathSegments" :key="idx" @click="goToSegment(idx)" :class="{ clickable: idx < pathSegments.length - 1 }">{{ seg }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="toolbar-right">
          <el-input v-model="fm.searchKeyword.value" placeholder="搜索文件名" clearable style="width:180px;margin-right:8px" @keyup.enter="loadFiles" @clear="loadFiles">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-select v-model="fm.filterExt.value" placeholder="文件类型" clearable style="width:110px" @change="loadFiles">
            <el-option label="PDF" value="pdf" /><el-option label="Word" value="docx" /><el-option label="Excel" value="xlsx" /><el-option label="图片" value="jpg" /><el-option label="压缩包" value="zip" />
          </el-select>
          <el-button v-if="currentDept" type="primary" @click="triggerUpload"><el-icon><Upload /></el-icon> 上传文件</el-button>
          <el-button v-if="currentDept" type="success" @click="triggerFolderUpload"><el-icon><FolderAdd /></el-icon> 上传文件夹</el-button>
          <el-button v-if="currentDept" @click="openCreateFolder">新建文件夹</el-button>
          <input ref="fileInput" type="file" multiple style="display:none" @change="handleFileSelect" />
          <input ref="folderInput" type="file" multiple webkitdirectory directory style="display:none" @change="handleFolderSelect" />
        </div>
      </div>
      <div class="batch-bar" v-if="fm.selectedRows.value.length > 0">
        <span>已选 {{ fm.selectedRows.value.length }} 项</span>
        <el-button size="small" @click="fm.batchDownload(fm.selectedRows.value.filter(r => !r.isFolder))">批量下载</el-button>
        <el-button size="small" type="danger" @click="batchDeleteDeptFiles">批量删除</el-button>
      </div>
      <!-- 部门树视图：未进入具体部门时显示 -->
      <div v-if="!currentDept && !fm.searchKeyword.value" class="dept-tree-area">
        <div v-if="deptFolders.length === 0" class="empty-tip">暂无部门文件</div>
        <DeptTreeNode v-for="node in deptFolders" :key="node.dept_name" :node="node" :level="0" @enter="enterDept" />
      </div>
      <!-- 文件列表：进入具体部门或搜索时显示 -->
      <FileTable v-if="currentDept || fm.searchKeyword.value"
        :data="displayList" :loading="fm.loading.value" :total="fm.total.value"
        :page="fm.page.value" :pageSize="fm.pageSize.value" :action-width="300"
        :get-file-icon="fm.getFileIcon" :parse-tag-ids="fm.parseTagIds" :get-tag-name="fm.getTagName" :get-tag-color="fm.getTagColor"
        @update:page="v => { fm.page.value = v }" @update:pageSize="v => { fm.pageSize.value = v }"
        @selection-change="fm.onSelectionChange" @dblclick-row="onRowDblClick" @page-change="loadFiles"
      >
        <template #actions="{ row }">
          <template v-if="row.isFolder">
            <el-button size="small" type="primary" @click="enterSubfolder(row.name)">打开</el-button>
            <el-button size="small" type="danger" @click="deleteSubfolder(row.name)">删除</el-button>
          </template>
          <template v-else>
            <el-button v-if="row.canView" size="small" @click="fm.previewFile(row)">预览</el-button>
            <el-button v-if="row.canDownload" size="small" @click="fm.downloadFile(row)">下载</el-button>
            <el-dropdown trigger="click" @command="cmd => onCmd(cmd, row)">
              <el-button size="small">更多<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="rename" v-if="row.canEdit">重命名</el-dropdown-item>
                  <el-dropdown-item command="favorite">{{ row.isFavorite ? '取消收藏' : '收藏' }}</el-dropdown-item>
                  <el-dropdown-item command="savecopy" v-if="!row.isOwner && row.canView">保存到我的文件</el-dropdown-item>
                  <el-dropdown-item command="delete" v-if="isAdmin || row.isOwner" divided><span style="color:#f56c6c">删除</span></el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </template>
      </FileTable>
      <el-dialog v-model="createFolderVisible" title="新建文件夹" width="400px">
        <el-input v-model="newFolderName" placeholder="请输入文件夹名称" @keyup.enter="confirmCreateFolder" />
        <template #footer>
          <el-button @click="createFolderVisible = false">取消</el-button>
          <el-button type="primary" @click="confirmCreateFolder">确定</el-button>
        </template>
      </el-dialog>
    </div>
    <FileDialogs :fm="fm" :on-refresh="loadFiles" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, defineComponent, h } from 'vue'
import { ElMessage, ElMessageBox, ElIcon } from 'element-plus'
import { useUserStore } from '@/utils/store'
import { ArrowDown, Upload, Folder, ArrowRight, FolderOpened, FolderAdd } from '@element-plus/icons-vue'
import axios from 'axios'
import { useFileManager } from '@/composables/useFileManager'
import FileTable from '@/components/files/FileTable.vue'
import FileDialogs from '@/components/files/FileDialogs.vue'
import request from '@/utils/request'

const DeptTreeNode = defineComponent({
  name: 'DeptTreeNode',
  props: { node: Object, level: { type: Number, default: 0 } },
  emits: ['enter'],
  setup(props, { emit }) {
    const expanded = ref(props.level === 0)
    const hasChildren = computed(() => props.node.children && props.node.children.length > 0)
    const hasFolderPath = computed(() => !!props.node.folder_path)
    const hasFiles = computed(() => props.node.folder_path && props.node.file_count > 0)
    const toggle = () => { if (hasChildren.value) expanded.value = !expanded.value }
    const enter = (dept) => emit('enter', dept)
    return () => {
      const indent = { paddingLeft: (props.level * 24 + 12) + 'px' }
      const row = h('div', { class: 'dept-tree-row', style: indent }, [
        h('span', {
          class: ['dept-expand-icon', { rotated: expanded.value, invisible: !hasChildren.value }],
          onClick: toggle
        }, [h(ElIcon, { size: 14 }, () => h(ArrowRight))]),
        h(ElIcon, { size: 20, color: expanded.value && hasChildren.value ? '#e6a23c' : '#f0c040', style: 'margin-right:8px' },
          () => h(expanded.value && hasChildren.value ? FolderOpened : Folder)),
        h('span', { class: 'dept-name', onClick: () => { if (hasFolderPath.value) enter(props.node); else toggle() } }, props.node.dept_name || '未知部门'),
        hasFiles.value ? h('span', { class: 'dept-file-count' }, props.node.file_count + ' 个文件') : null,
        hasFolderPath.value ? h('span', { class: 'dept-enter-btn', onClick: () => enter(props.node) }, '打开') : null
      ])
      const children = expanded.value && hasChildren.value
        ? props.node.children.map(child => h(DeptTreeNode, { node: child, level: props.level + 1, onEnter: enter, key: child.dept_name }))
        : []
      return h('div', [row, ...children])
    }
  }
})

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)
const fm = useFileManager()
const fileInput = ref()
const folderInput = ref()
const createFolderVisible = ref(false)
const newFolderName = ref('')
const deptFolders = ref([])
const currentDept = ref(null)
const pathSegments = ref([])
const subfolders = ref([])
function formatFolderSize(bytes) {
  if (!bytes || bytes <= 0) return '-'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  if (bytes < 1024 * 1024 * 1024) return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
  return (bytes / (1024 * 1024 * 1024)).toFixed(2) + ' GB'
}
const displayList = computed(() => {
  const folderRows = subfolders.value.map(item => {
    const name = item.sub_name || item
    const fileCount = item.file_count || 0
    const totalSize = item.total_size || 0
    const latestUploader = item.latest_uploader || '-'
    const latestTime = item.latest_time || ''
    const folderSizeStr = `${formatFolderSize(totalSize || 0)} (${fileCount}个文件)`
    return {
      id: 'subfolder_' + name, name, isFolder: true, isVirtualFolder: true, rowKey: 'subfolder_' + name,
      fileName: name, fileSizeStr: folderSizeStr,
      uploaderName: latestUploader, version: 1, fileExt: 'folder',
      createdAt: latestTime, canView: false, canDownload: false, canEdit: false, canDelete: false
    }
  })
  const fileRows = fm.fileList.value.map(f => ({ ...f, isFolder: false, rowKey: `file_${f.id}` }))
  return [...folderRows, ...fileRows]
})

onMounted(() => { loadDeptFolders(); fm.loadAllTags() })

async function loadDeptFolders() {
  try {
    const res = await request.get('/files/dept-folders')
    if (res.code === 200) deptFolders.value = res.data || []
  } catch (e) { console.error(e) }
}

function enterDept(dept) {
  currentDept.value = dept
  pathSegments.value = []
  fm.page.value = 1
  loadFiles()
}

function goRoot() {
  currentDept.value = null
  pathSegments.value = []
  subfolders.value = []
  fm.fileList.value = []
  fm.total.value = 0
  fm.searchKeyword.value = ''
  fm.filterExt.value = ''
  loadDeptFolders()
}

function goToDeptRoot() {
  if (pathSegments.value.length === 0) return
  pathSegments.value = []
  fm.page.value = 1
  loadFiles()
}

function goToSegment(idx) {
  if (idx >= pathSegments.value.length - 1) return
  pathSegments.value = pathSegments.value.slice(0, idx + 1)
  fm.page.value = 1
  loadFiles()
}

function enterSubfolder(name) {
  pathSegments.value = [...pathSegments.value, name]
  fm.page.value = 1
  loadFiles()
}

function onRowDblClick(row) {
  if (row.isFolder) enterSubfolder(row.name)
  else fm.previewFile(row)
}

function currentFolderPath() {
  if (!currentDept.value) return ''
  let p = currentDept.value.folder_path
  for (const seg of pathSegments.value) p += '/' + seg
  return p
}

async function loadFiles() {
  fm.loading.value = true
  try {
    const folderPath = currentFolderPath()
    const params = new URLSearchParams({ page: fm.page.value, size: fm.pageSize.value, viewMode: 'dept' })
    if (folderPath) params.append('deptFolder', folderPath)
    if (fm.searchKeyword.value) params.append('keyword', fm.searchKeyword.value)
    if (fm.filterExt.value) params.append('fileExt', fm.filterExt.value)
    const res = await request.get('/files/list?' + params.toString())
    if (res.code === 200) { fm.fileList.value = res.data.records; fm.total.value = res.data.total }
    if (folderPath) {
      try {
        const subRes = await request.get('/files/dept-subfolders?folderPath=' + encodeURIComponent(folderPath))
        subfolders.value = (subRes.code === 200 && subRes.data) ? subRes.data : []
      } catch { subfolders.value = [] }
    } else { subfolders.value = [] }
  } finally { fm.loading.value = false }
}

function triggerUpload() { fileInput.value.click() }
function triggerFolderUpload() { folderInput.value.click() }
function openCreateFolder() {
  newFolderName.value = ''
  createFolderVisible.value = true
}
async function confirmCreateFolder() {
  const folderName = newFolderName.value.trim()
  if (!folderName) return ElMessage.warning('请输入文件夹名称')
  if (!currentDept.value) return ElMessage.warning('请先进入部门目录')
  const parentPath = pathSegments.value.length ? pathSegments.value.join('/') : ''
  const res = await request.post('/files/create-scope-folder', {
    scope: '2',
    folderName,
    parentPath,
    deptName: currentDept.value.dept_name || ''
  })
  if (res.code === 200) {
    ElMessage.success('文件夹创建成功')
    createFolderVisible.value = false
    loadFiles()
    loadDeptFolders()
  } else {
    ElMessage.error(res.message || '创建失败')
  }
}
async function handleFileSelect(e) {
  const files = Array.from(e.target.files); if (!files.length) return
  const deptName = currentDept.value?.dept_name || ''
  const currentSub = pathSegments.value.length ? pathSegments.value.join('/') : ''
  for (const file of files) {
    const fd = new FormData(); fd.append('file', file)
    if (deptName) fd.append('deptName', deptName)
    if (currentSub) fd.append('subPath', currentSub)
    const res = await request.post('/files/upload-dept', fd)
    if (res.code === 200) ElMessage.success(`${file.name} 上传成功`)
    else ElMessage.error(`${file.name} 上传失败: ${res.message}`)
  }
  e.target.value = ''; loadFiles(); loadDeptFolders()
}
async function handleFolderSelect(e) {
  const files = Array.from(e.target.files)
  if (!files.length) return
  const deptName = currentDept.value?.dept_name || ''
  const currentSub = pathSegments.value.length ? pathSegments.value.join('/') : ''
  let successCount = 0, failCount = 0
  for (const file of files) {
    const relativePath = file.webkitRelativePath || ''
    const parts = relativePath.split('/')
    parts.pop()
    const folderPart = parts.join('/')
    const subPath = currentSub ? (folderPart ? currentSub + '/' + folderPart : currentSub) : folderPart
    const fd = new FormData(); fd.append('file', file)
    if (deptName) fd.append('deptName', deptName)
    if (subPath) fd.append('subPath', subPath)
    try {
      const res = await request.post('/files/upload-dept', fd)
      if (res.code === 200) successCount++; else failCount++
    } catch { failCount++ }
  }
  e.target.value = ''
  if (successCount > 0) ElMessage.success(`上传完成：${successCount} 个文件成功${failCount > 0 ? '，' + failCount + ' 个失败' : ''}`)
  else if (failCount > 0) ElMessage.error('上传失败')
  loadFiles(); loadDeptFolders()
}

async function batchDeleteDeptFiles() {
  const folders = fm.selectedRows.value.filter(r => r.isFolder)
  const files = fm.selectedRows.value.filter(r => !r.isFolder)
  if (!folders.length && !files.length) return ElMessage.warning('请选择要删除的文件或文件夹')
  const desc = []
  if (folders.length) desc.push(`${folders.length} 个文件夹`)
  if (files.length) desc.push(`${files.length} 个文件`)
  await ElMessageBox.confirm(`确定将选中的 ${desc.join('和')} 移到回收站？`, '批量删除', { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' })
  let totalCount = 0
  for (const f of folders) {
    const pathPrefix = currentFolderPath() + '/' + f.name
    const res = await request.post('/files/delete-by-path', { pathPrefix, scope: 2 })
    if (res.code === 200) totalCount += (res.data?.successCount || 0)
  }
  if (files.length) {
    const ids = files.map(r => r.id)
    const res = await request.post('/files/batch/delete', { ids })
    if (res.code === 200) totalCount += (res.data?.successCount || 0)
  }
  ElMessage.success(`已移到回收站：${totalCount} 个文件`)
  loadFiles(); loadDeptFolders()
}

async function deleteSubfolder(name) {
  await ElMessageBox.confirm(`确定将文件夹「${name}」及其所有文件移到回收站？`, '删除文件夹', { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' })
  const pathPrefix = currentFolderPath() + '/' + name
  const res = await request.post('/files/delete-by-path', { pathPrefix, scope: 2 })
  if (res.code === 200) { ElMessage.success(`已移到回收站：${res.data?.successCount || 0} 个文件`); loadFiles(); loadDeptFolders() }
  else ElMessage.error(res.message || '删除失败')
}

function onCmd(cmd, row) {
  if (cmd === 'rename') fm.startRenameFile(row)
  if (cmd === 'favorite') fm.toggleFavorite(row)
  if (cmd === 'savecopy') fm.startSaveCopy(row)
  if (cmd === 'delete') fm.deleteFile(row, () => { loadFiles(); loadDeptFolders() })
}
</script>

<style lang="scss" scoped>
.file-manager { display:flex; height:calc(100vh - 120px); background:#fff; border-radius:8px; overflow:hidden; box-shadow:0 2px 8px rgba(0,0,0,0.06); }
.main-area { flex:1; display:flex; flex-direction:column; overflow:hidden;
  .toolbar { display:flex; align-items:center; justify-content:space-between; padding:12px 16px; border-bottom:1px solid #e8e8e8; flex-shrink:0;
    .toolbar-left { .clickable { cursor:pointer; color:#409eff; &:hover { text-decoration:underline } } }
    .toolbar-right { display:flex; align-items:center; gap:8px }
  }
  .batch-bar { display:flex; align-items:center; gap:12px; padding:8px 16px; background:#ecf5ff; border-bottom:1px solid #d9ecff; font-size:13px; color:#409eff }
  .dept-tree-area { padding:16px 8px; overflow-y:auto; flex:1;
    .empty-tip { width:100%; text-align:center; color:#999; padding:60px 0; font-size:14px }
  }
}

:deep(.dept-tree-row) {
  display:flex; align-items:center; padding:6px 8px; border-radius:6px; cursor:default; transition:background .15s;
  &:hover { background:#f5f7fa; }
  .dept-expand-icon { display:inline-flex; align-items:center; justify-content:center; width:18px; height:18px; cursor:pointer; transition:transform .2s; margin-right:4px;
    &.rotated { transform:rotate(90deg); }
    &.invisible { visibility:hidden; }
  }
  .dept-name { font-size:14px; color:#303133; font-weight:500; cursor:pointer; flex:1;
    &:hover { color:#409eff; }
  }
  .dept-file-count { font-size:12px; color:#909399; margin-right:12px; }
  .dept-enter-btn { font-size:12px; color:#409eff; cursor:pointer; padding:2px 8px; border-radius:4px;
    &:hover { background:#ecf5ff; }
  }
}
</style>
