<template>
  <div class="file-manager">
    <div class="main-area">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item @click="goRoot" :class="{ clickable: pathSegments.length > 0 }">公司文件</el-breadcrumb-item>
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
          <el-button v-if="isAdmin" type="primary" @click="triggerUpload"><el-icon><Upload /></el-icon> 上传公司文件</el-button>
          <el-button v-if="isAdmin" @click="triggerFolderUpload"><el-icon><Upload /></el-icon> 上传文件夹</el-button>
          <el-button v-if="isAdmin" @click="openCreateFolder">新建文件夹</el-button>
          <input ref="fileInput" type="file" multiple style="display:none" @change="handleFileSelect" />
          <input ref="folderInput" type="file" webkitdirectory directory multiple style="display:none" @change="handleFolderSelect" />
        </div>
      </div>
      <div class="batch-bar" v-if="fm.selectedRows.value.length > 0">
        <span>已选 {{ fm.selectedRows.value.length }} 项</span>
        <el-button size="small" @click="fm.batchDownload(fm.selectedRows.value.filter(r => !r.isFolder))">批量下载</el-button>
        <el-button v-if="isAdmin" size="small" type="danger" @click="batchDeleteCompanyFiles">批量删除</el-button>
      </div>
      <FileTable
        :data="displayList" :loading="fm.loading.value" :total="fm.total.value"
        :page="fm.page.value" :pageSize="fm.pageSize.value" :action-width="300"
        :get-file-icon="fm.getFileIcon" :parse-tag-ids="fm.parseTagIds" :get-tag-name="fm.getTagName" :get-tag-color="fm.getTagColor"
        @update:page="v => { fm.page.value = v }" @update:pageSize="v => { fm.pageSize.value = v }"
        @selection-change="fm.onSelectionChange" @dblclick-row="onRowDblClick" @page-change="loadFiles"
      >
        <template #actions="{ row }">
          <template v-if="row.isFolder">
            <el-button size="small" type="primary" @click="enterSubfolder(row.name)">打开</el-button>
            <el-button v-if="isAdmin" size="small" type="danger" @click="deleteSubfolder(row.name)">删除</el-button>
          </template>
          <template v-else>
            <el-button v-if="row.canView" size="small" @click="fm.previewFile(row)">预览</el-button>
            <el-button v-if="row.canDownload" size="small" @click="fm.downloadFile(row)">下载</el-button>
            <el-dropdown trigger="click" @command="cmd => onCmd(cmd, row)">
              <el-button size="small">更多<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="rename" v-if="isAdmin">重命名</el-dropdown-item>
                  <el-dropdown-item command="favorite">{{ row.isFavorite ? '取消收藏' : '收藏' }}</el-dropdown-item>
                  <el-dropdown-item command="savecopy" v-if="!row.isOwner && row.canView">保存到我的文件</el-dropdown-item>
                  <el-dropdown-item command="delete" v-if="isAdmin" divided><span style="color:#f56c6c">删除</span></el-dropdown-item>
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
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, Upload } from '@element-plus/icons-vue'
import { useFileManager } from '@/composables/useFileManager'
import { useUserStore } from '@/utils/store'
import FileTable from '@/components/files/FileTable.vue'
import FileDialogs from '@/components/files/FileDialogs.vue'
import request from '@/utils/request'

const fm = useFileManager()
const userStore = useUserStore()
const fileInput = ref()
const folderInput = ref()
const createFolderVisible = ref(false)
const newFolderName = ref('')
const isAdmin = computed(() => userStore.user?.roleId === 1)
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

onMounted(() => { loadFiles(); fm.loadAllTags() })

function currentFolderPath() {
  if (pathSegments.value.length === 0) return ''
  return pathSegments.value.join('/')
}

function goRoot() {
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

async function loadFiles() {
  fm.loading.value = true
  try {
    const params = new URLSearchParams({ page: fm.page.value, size: fm.pageSize.value, viewMode: 'company' })
    const fp = currentFolderPath()
    if (fp) params.append('companyFolder', fp)
    if (fm.searchKeyword.value) params.append('keyword', fm.searchKeyword.value)
    if (fm.filterExt.value) params.append('fileExt', fm.filterExt.value)
    const res = await request.get('/files/list?' + params.toString())
    if (res.code === 200) { fm.fileList.value = res.data.records; fm.total.value = res.data.total }
    try {
      const subRes = await request.get('/files/company-subfolders' + (fp ? '?folderPath=' + encodeURIComponent(fp) : ''))
      subfolders.value = (subRes.code === 200 && subRes.data) ? subRes.data : []
    } catch { subfolders.value = [] }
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
  const parentPath = currentFolderPath()
  const res = await request.post('/files/create-scope-folder', {
    scope: '3',
    folderName,
    parentPath
  })
  if (res.code === 200) {
    ElMessage.success('文件夹创建成功')
    createFolderVisible.value = false
    loadFiles()
  } else {
    ElMessage.error(res.message || '创建失败')
  }
}
async function handleFileSelect(e) {
  const files = Array.from(e.target.files); if (!files.length) return
  const currentSub = pathSegments.value.length ? pathSegments.value.join('/') : ''
  for (const file of files) {
    const fd = new FormData(); fd.append('file', file)
    if (currentSub) fd.append('subPath', currentSub)
    const res = await request.post('/files/upload-company', fd)
    if (res.code === 200) ElMessage.success(`${file.name} 上传成功`)
    else ElMessage.error(`${file.name} 上传失败: ${res.message}`)
  }
  e.target.value = ''; loadFiles()
}
async function handleFolderSelect(e) {
  const files = Array.from(e.target.files)
  if (!files.length) return
  const currentSub = pathSegments.value.length ? pathSegments.value.join('/') : ''
  let successCount = 0, failCount = 0
  for (const file of files) {
    const relativePath = file.webkitRelativePath || ''
    const parts = relativePath.split('/')
    parts.pop()
    const folderPart = parts.join('/')
    const subPath = currentSub ? (folderPart ? currentSub + '/' + folderPart : currentSub) : folderPart
    const fd = new FormData(); fd.append('file', file)
    if (subPath) fd.append('subPath', subPath)
    try {
      const res = await request.post('/files/upload-company', fd)
      if (res.code === 200) successCount++; else failCount++
    } catch { failCount++ }
  }
  e.target.value = ''
  if (successCount > 0) ElMessage.success(`上传完成：${successCount} 个文件成功${failCount > 0 ? '，' + failCount + ' 个失败' : ''}`)
  else if (failCount > 0) ElMessage.error('上传失败')
  loadFiles()
}

function companyPathPrefix() {
  const fp = currentFolderPath()
  return fp || ''
}

async function batchDeleteCompanyFiles() {
  const folders = fm.selectedRows.value.filter(r => r.isFolder)
  const files = fm.selectedRows.value.filter(r => !r.isFolder)
  if (!folders.length && !files.length) return ElMessage.warning('请选择要删除的文件或文件夹')
  const desc = []
  if (folders.length) desc.push(`${folders.length} 个文件夹`)
  if (files.length) desc.push(`${files.length} 个文件`)
  await ElMessageBox.confirm(`确定将选中的 ${desc.join('和')} 移到回收站？`, '批量删除', { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' })
  let totalCount = 0
  for (const f of folders) {
    const fp = companyPathPrefix()
    const pathPrefix = fp ? fp + '/' + f.name : f.name
    const res = await request.post('/files/delete-by-path', { pathPrefix, scope: 3 })
    if (res.code === 200) totalCount += (res.data?.successCount || 0)
  }
  if (files.length) {
    const ids = files.map(r => r.id)
    const res = await request.post('/files/batch/delete', { ids })
    if (res.code === 200) totalCount += (res.data?.successCount || 0)
  }
  ElMessage.success(`已移到回收站：${totalCount} 个文件`)
  loadFiles()
}

async function deleteSubfolder(name) {
  await ElMessageBox.confirm(`确定将文件夹「${name}」及其所有文件移到回收站？`, '删除文件夹', { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' })
  const fp = companyPathPrefix()
  const pathPrefix = fp ? fp + '/' + name : name
  const res = await request.post('/files/delete-by-path', { pathPrefix, scope: 3 })
  if (res.code === 200) { ElMessage.success(`已移到回收站：${res.data?.successCount || 0} 个文件`); loadFiles() }
  else ElMessage.error(res.message || '删除失败')
}

function onCmd(cmd, row) {
  if (cmd === 'rename') fm.startRenameFile(row)
  if (cmd === 'favorite') fm.toggleFavorite(row)
  if (cmd === 'savecopy') fm.startSaveCopy(row)
  if (cmd === 'delete') fm.deleteFile(row, loadFiles)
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
}
</style>
