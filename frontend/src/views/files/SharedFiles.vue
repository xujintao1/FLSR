<template>
  <div class="file-manager">
    <div class="main-area">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-breadcrumb separator="/" v-if="folderBreadcrumbs.length > 0">
            <el-breadcrumb-item @click="backToRoot"><span class="breadcrumb-link">共享给我的文件</span></el-breadcrumb-item>
            <el-breadcrumb-item v-for="crumb in folderBreadcrumbs" :key="crumb.id"><span class="breadcrumb-link">{{ crumb.name }}</span></el-breadcrumb-item>
          </el-breadcrumb>
          <span v-else class="page-title">共享给我的文件</span>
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
          <template v-if="currentFolderCanUpload">
            <el-button type="primary" @click="triggerSharedUpload"><el-icon><Upload /></el-icon> 上传文件到此文件夹</el-button>
            <input ref="sharedFileInput" type="file" multiple style="display:none" @change="handleSharedFileSelect" />
          </template>
        </div>
      </div>

      <div class="batch-bar" v-if="fm.selectedRows.value.length > 0">
        <span>已选 {{ fm.selectedRows.value.length }} 项</span>
        <el-button size="small" @click="fm.startBatchMove(fm.selectedRows.value, `批量保存 ${fm.selectedRows.value.filter(r=>!r.isFolder).length} 个文件到我的文件`)">批量保存到我的文件</el-button>
        <el-button size="small" @click="fm.batchDownload(fm.selectedRows.value)">批量下载</el-button>
        <el-button size="small" type="warning" @click="fm.batchDismiss(fm.selectedRows.value, loadFiles)">批量从列表移除</el-button>
      </div>

      <FileTable
        :data="displayList" :loading="fm.loading.value" :total="fm.total.value"
        :page="fm.page.value" :pageSize="fm.pageSize.value" :action-width="340"
        :get-file-icon="fm.getFileIcon" :parse-tag-ids="fm.parseTagIds" :get-tag-name="fm.getTagName" :get-tag-color="fm.getTagColor"
        @update:page="v => { fm.page.value = v }" @update:pageSize="v => { fm.pageSize.value = v }"
        @selection-change="fm.onSelectionChange" @dblclick-row="onDblClick" @page-change="loadFiles"
      >
        <template #actions="{ row }">
          <!-- 文件夹操作 -->
          <template v-if="row.isFolder">
            <el-button size="small" type="primary" @click="openFolder(row)">打开</el-button>
            <el-dropdown trigger="click" @command="cmd => onFolderCmd(cmd, row)">
              <el-button size="small">更多<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="copyfolder">复制到我的文件</el-dropdown-item>
                  <el-dropdown-item command="favorite">{{ row.isFavorite ? '取消收藏' : '收藏' }}</el-dropdown-item>
                  <el-dropdown-item command="permission" v-if="row.canGrant">权限管理</el-dropdown-item>
                  <el-dropdown-item command="dismiss" divided><span style="color:#e6a23c">从共享列表移除</span></el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <!-- 文件操作 -->
          <template v-else>
            <el-button v-if="row.canView" size="small" @click="fm.previewFile(row)">预览</el-button>
            <el-button v-if="row.canDownload" size="small" @click="fm.downloadFile(row)">下载</el-button>
            <el-dropdown trigger="click" @command="cmd => onFileCmd(cmd, row)">
              <el-button size="small">更多<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="rename" v-if="row.canEdit">重命名</el-dropdown-item>
                  <el-dropdown-item command="favorite">{{ row.isFavorite ? '取消收藏' : '收藏' }}</el-dropdown-item>
                  <el-dropdown-item command="savecopy" v-if="row.canView">保存到我的文件</el-dropdown-item>
                  <el-dropdown-item command="share" v-if="row.canShare">分享</el-dropdown-item>
                  <el-dropdown-item command="permission" v-if="row.canGrant">权限管理</el-dropdown-item>
                  <el-dropdown-item command="version" v-if="row.canView">版本历史</el-dropdown-item>
                  <el-dropdown-item command="delete" v-if="row.canDelete" divided><span style="color:#f56c6c">删除</span></el-dropdown-item>
                  <el-dropdown-item command="dismiss" v-if="!row.canDelete" divided><span style="color:#e6a23c">从共享列表移除</span></el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </template>
      </FileTable>
    </div>

    <FileDialogs :fm="fm" :on-refresh="loadFiles" />

    <!-- 复制共享文件夹对话框 -->
    <el-dialog v-model="copyFolderDialogVisible" title="复制共享文件夹到我的文件" width="500px">
      <p style="margin-bottom:12px;color:#666">选择目标位置：</p>
      <el-tree :data="copyFolderTree" :props="{ label: 'name', children: 'children' }" node-key="id" highlight-current default-expand-all @node-click="d => { copyTargetId = d.id; copyTargetName = d.name }">
        <template #default="{ data }"><span><el-icon><Folder /></el-icon> {{ data.name }}</span></template>
      </el-tree>
      <div style="margin-top:12px">
        <el-button size="small" @click="copyTargetId = 0">复制到根目录</el-button>
        <span v-if="copyTargetId !== null" style="margin-left:12px;color:#409eff">目标：{{ copyTargetId === 0 ? '根目录' : copyTargetName }}</span>
      </div>
      <template #footer>
        <el-button @click="copyFolderDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmCopyFolder">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useFileManager } from '@/composables/useFileManager'
import FileTable from '@/components/files/FileTable.vue'
import FileDialogs from '@/components/files/FileDialogs.vue'
import request from '@/utils/request'

const fm = useFileManager()
const sharedFileInput = ref()
const currentFolderId = ref(null)
const folderBreadcrumbs = ref([])
const currentFolderCanUpload = ref(false)

// 复制文件夹
const copyFolderDialogVisible = ref(false)
const copyFolderTree = ref([])
const copyTargetId = ref(null)
const copyTargetName = ref('')
const copySourceFolder = ref(null)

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
    return [...folders, ...files.filter(f => f.tagIds && fm.parseTagIds(f.tagIds).includes(fm.filterTagId.value))]
  }
  return [...folders, ...files]
})

onMounted(() => { loadFiles(); fm.loadAllTags() })

async function loadFiles() {
  fm.loading.value = true
  try {
    // 加载文件夹
    const folderUrl = currentFolderId.value ? `/files/shared-folders?parentId=${currentFolderId.value}` : '/files/shared-folders'
    const folderRes = await request.get(folderUrl)
    fm.folderList.value = folderRes.code === 200 ? folderRes.data : []

    // 加载文件
    const params = new URLSearchParams({ page: fm.page.value, size: fm.pageSize.value, viewMode: 'shared' })
    if (currentFolderId.value) params.append('folderId', currentFolderId.value)
    if (fm.searchKeyword.value) params.append('keyword', fm.searchKeyword.value)
    if (fm.filterExt.value) params.append('fileExt', fm.filterExt.value)
    const res = await request.get('/files/list?' + params.toString())
    if (res.code === 200) { fm.fileList.value = res.data.records; fm.total.value = (fm.folderList.value?.length || 0) + res.data.total }
  } finally { fm.loading.value = false }
}

function openFolder(folder) {
  currentFolderId.value = folder.id
  folderBreadcrumbs.value.push({ id: folder.id, name: folder.name })
  currentFolderCanUpload.value = !!folder.canUpload
  fm.page.value = 1; loadFiles()
}
function backToRoot() {
  currentFolderId.value = null; folderBreadcrumbs.value = []; currentFolderCanUpload.value = false
  fm.page.value = 1; loadFiles()
}
function onDblClick(row) { row.isFolder ? openFolder(row) : fm.previewFile(row) }

function triggerSharedUpload() { sharedFileInput.value.click() }
async function handleSharedFileSelect(e) {
  const files = Array.from(e.target.files); if (!files.length) return
  for (const file of files) {
    const fd = new FormData(); fd.append('file', file); fd.append('folderId', currentFolderId.value)
    const res = await request.post('/files/upload-to-shared-folder', fd)
    if (res.code === 200) ElMessage.success(`${file.name} 上传成功`)
    else ElMessage.error(`${file.name} 上传失败: ${res.message}`)
  }
  e.target.value = ''; loadFiles()
}

function onFolderCmd(cmd, row) {
  if (cmd === 'copyfolder') startCopyFolder(row)
  if (cmd === 'favorite') fm.toggleFavorite(row, true)
  if (cmd === 'permission') fm.openPermission(row, 2)
  if (cmd === 'dismiss') fm.dismissItem(row, true, loadFiles)
}
function onFileCmd(cmd, row) {
  if (cmd === 'rename') fm.startRenameFile(row)
  if (cmd === 'favorite') fm.toggleFavorite(row)
  if (cmd === 'savecopy') fm.startSaveCopy(row)
  if (cmd === 'share') fm.openShare(row)
  if (cmd === 'permission') fm.openPermission(row, 1)
  if (cmd === 'version') fm.showVersions(row)
  if (cmd === 'delete') fm.deleteFile(row, loadFiles)
  if (cmd === 'dismiss') fm.dismissItem(row, false, loadFiles)
}

async function startCopyFolder(folder) {
  copySourceFolder.value = folder
  copyTargetId.value = null; copyTargetName.value = ''
  const res = await request.get('/folders/tree?parentId=0')
  if (res.code === 200) copyFolderTree.value = res.data
  copyFolderDialogVisible.value = true
}
async function confirmCopyFolder() {
  if (copyTargetId.value === null) return ElMessage.warning('请选择目标文件夹')
  fm.copySharedFolder(copySourceFolder.value, copyTargetId.value, () => {
    copyFolderDialogVisible.value = false
    ElMessage.success('文件夹已复制到我的文件')
  })
}
</script>

<style lang="scss" scoped>
.file-manager { display:flex; height:calc(100vh - 120px); background:#fff; border-radius:8px; overflow:hidden; box-shadow:0 2px 8px rgba(0,0,0,0.06); }
.main-area { flex:1; display:flex; flex-direction:column; overflow:hidden;
  .toolbar { display:flex; align-items:center; justify-content:space-between; padding:12px 16px; border-bottom:1px solid #e8e8e8; flex-shrink:0; .toolbar-left { display:flex; align-items:center; .page-title { font-size:16px; font-weight:600; color:#333 } .breadcrumb-link { cursor:pointer; &:hover { color:#409eff } } } .toolbar-right { display:flex; align-items:center; gap:8px; flex-wrap:wrap } }
  .batch-bar { display:flex; align-items:center; gap:12px; padding:8px 16px; background:#ecf5ff; border-bottom:1px solid #d9ecff; font-size:13px; color:#409eff }
}
</style>
