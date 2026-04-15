<template>
  <div class="file-manager">
    <div class="main-area">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item @click="goRoot" :class="{ clickable: pathSegments.length > 0 }">回收站</el-breadcrumb-item>
            <el-breadcrumb-item
              v-for="(seg, idx) in visiblePathSegments"
              :key="idx"
              @click="goToVisibleSegment(idx)"
              :class="{ clickable: idx < visiblePathSegments.length - 1 }"
            >{{ seg }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="toolbar-right"></div>
      </div>
      <div class="batch-bar" v-if="fm.selectedRows.value.length > 0">
        <span>已选 {{ fm.selectedRows.value.length }} 项</span>
        <el-button size="small" type="danger" @click="batchPermanentDeleteTrash">批量彻底删除</el-button>
      </div>
      <FileTable
        :data="displayList" :loading="fm.loading.value" :total="fm.total.value"
        :page="fm.page.value" :pageSize="fm.pageSize.value" :action-width="220"
        :get-file-icon="fm.getFileIcon" :parse-tag-ids="fm.parseTagIds" :get-tag-name="fm.getTagName" :get-tag-color="fm.getTagColor"
        @update:page="v => { fm.page.value = v }" @update:pageSize="v => { fm.pageSize.value = v }"
        @selection-change="fm.onSelectionChange" @page-change="loadFiles" @dblclick-row="onRowDblClick"
      >
        <template #actions="{ row }">
          <template v-if="row.isFolder && row.isVirtualFolder">
            <el-button size="small" type="primary" @click="enterSubfolder(row)">打开</el-button>
            <el-button size="small" @click="restoreSubfolder(row)">恢复</el-button>
            <el-button size="small" type="danger" @click="permanentDeleteSubfolder(row)">彻底删除</el-button>
          </template>
          <template v-else-if="row.isFolder">
            <el-button size="small" type="primary" @click="fm.restoreItem(row, loadFiles)">恢复</el-button>
            <el-button size="small" type="danger" @click="fm.permanentDeleteItem(row, loadFiles)">彻底删除</el-button>
          </template>
          <template v-else>
            <el-button size="small" type="primary" @click="fm.restoreItem(row, loadFiles)">恢复</el-button>
            <el-button size="small" type="danger" @click="fm.permanentDeleteItem(row, loadFiles)">彻底删除</el-button>
          </template>
        </template>
      </FileTable>
    </div>
    <FileDialogs :fm="fm" :on-refresh="loadFiles" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useFileManager } from '@/composables/useFileManager'
import FileTable from '@/components/files/FileTable.vue'
import FileDialogs from '@/components/files/FileDialogs.vue'
import request from '@/utils/request'

const fm = useFileManager()
const pathSegments = ref([])
const subfolders = ref([])

function formatFolderSize(bytes) {
  if (!bytes || bytes <= 0) return '0 B'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  if (bytes < 1024 * 1024 * 1024) return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
  return (bytes / (1024 * 1024 * 1024)).toFixed(2) + ' GB'
}

function currentTrashPath() {
  if (!pathSegments.value.length) return ''
  return pathSegments.value.join('/')
}

const visiblePathSegments = computed(() => {
  if (!pathSegments.value.length) return []
  const segs = pathSegments.value
    .filter(s => typeof s === 'string')
    .filter(s => s && s.trim().length > 0)
  if (!segs.length) return []
  if (segs[0] === 'company') return segs.slice(1)
  if (segs[0] === 'dept') return segs.slice(2)
  return segs
})

function resolveSubfolderPath(row) {
  if (row.fullPath) return row.fullPath
  const cp = currentTrashPath()
  return cp ? `${cp}/${row.name}` : row.name
}

function goRoot() {
  if (!pathSegments.value.length) return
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

function goToVisibleSegment(idx) {
  if (idx >= visiblePathSegments.value.length - 1) return
  const offset = pathSegments.value.length - visiblePathSegments.value.length
  goToSegment(offset + idx)
}

function enterSubfolder(target) {
  if (target && typeof target === 'object') {
    if (target.fullPath && String(target.fullPath).trim()) {
      pathSegments.value = String(target.fullPath).split('/').filter(Boolean)
    } else if (target.name && String(target.name).trim()) {
      pathSegments.value = [...pathSegments.value, String(target.name)]
    } else {
      return
    }
  } else if (typeof target === 'string' && target.trim()) {
    pathSegments.value = [...pathSegments.value, target]
  } else {
    return
  }
  fm.page.value = 1
  loadFiles()
}

function onRowDblClick(row) {
  if (row.isFolder && row.isVirtualFolder) enterSubfolder(row)
}

const displayList = computed(() => {
  const folders = subfolders.value.map(item => {
    const name = item.sub_name || item
    const fileCount = item.file_count || 0
    const totalSize = item.total_size || 0
    const latestUploader = item.latest_uploader || '-'
    const latestTime = item.latest_time || ''
    return {
      id: `subfolder_${name}`,
      name,
      isFolder: true,
      isVirtualFolder: true,
      rowKey: `subfolder_${name}`,
      fileName: name,
      fileSizeStr: `${formatFolderSize(totalSize)} (${fileCount}个文件)`,
      fullPath: item.full_path || null,
      uploaderName: latestUploader,
      version: 1,
      fileExt: 'folder',
      createdAt: latestTime,
      canView: false,
      canDownload: false,
      canEdit: false,
      canDelete: true
    }
  })
  const rootFolders = pathSegments.value.length === 0
    ? (fm.folderList.value || []).map(f => ({
      ...f,
      isFolder: true,
      isVirtualFolder: false,
      rowKey: `folder_${f.id}`,
      fileName: f.name,
      fileSizeStr: `${f.fileCount || 0} 项`,
      uploaderName: f.ownerName || '-',
      version: 1,
      fileExt: 'folder'
    }))
    : []
  const files = fm.fileList.value.map(f => ({ ...f, isFolder: false, rowKey: `file_${f.id}` }))
  return [...rootFolders, ...folders, ...files]
})

onMounted(() => { loadFiles(); fm.loadAllTags() })

async function loadFiles() {
  fm.loading.value = true
  try {
    const tp = currentTrashPath()
    const params = new URLSearchParams({ viewMode: 'trash', page: fm.page.value, size: fm.pageSize.value })
    if (tp) params.append('trashPath', tp)
    const reqs = [request.get('/files/list?' + params.toString())]
    if (tp) {
      reqs.unshift(request.get('/files/trash-subfolders?folderPath=' + encodeURIComponent(tp)))
    } else {
      reqs.unshift(loadRootTrashFolders())
    }
    const [subRes, fileRes] = await Promise.all(reqs)
    subfolders.value = Array.isArray(subRes) ? subRes : ((subRes.code === 200 && subRes.data) ? subRes.data : [])
    if (fileRes.code === 200) {
      fm.fileList.value = fileRes.data.records || []
      if (!tp) {
        const folderRes = await request.get('/folders/trash')
        fm.folderList.value = folderRes.code === 200 ? (folderRes.data || []) : []
      } else {
        fm.folderList.value = []
      }
      fm.total.value = (subfolders.value?.length || 0) + (fm.folderList.value?.length || 0) + (fileRes.data.total || 0)
    }
  } finally { fm.loading.value = false }
}

async function loadRootTrashFolders() {
  const [companyRes, deptRes] = await Promise.all([
    request.get('/files/trash-subfolders?folderPath=company'),
    request.get('/files/trash-subfolders?folderPath=dept')
  ])
  const merged = []
  const companyRows = (companyRes.code === 200 && companyRes.data) ? companyRes.data : []
  for (const item of companyRows) {
    merged.push({ ...item, full_path: `company/${item.sub_name}` })
  }
  const deptRows = (deptRes.code === 200 && deptRes.data) ? deptRes.data : []
  const deptReqs = deptRows.map(item => request.get('/files/trash-subfolders?folderPath=' + encodeURIComponent(`dept/${item.sub_name}`)))
  const deptResults = deptReqs.length ? await Promise.all(deptReqs) : []
  for (let i = 0; i < deptRows.length; i++) {
    const deptName = deptRows[i].sub_name
    const res = deptResults[i]
    const folderRows = (res && res.code === 200 && res.data) ? res.data : []
    for (const row of folderRows) {
      merged.push({ ...row, full_path: `dept/${deptName}/${row.sub_name}` })
    }
  }
  return merged
}

async function restoreSubfolder(row) {
  const pathPrefix = resolveSubfolderPath(row)
  const res = await request.post('/files/restore-by-path', { pathPrefix })
  if (res.code === 200) {
    ElMessage.success(`已恢复：${res.data?.successCount || 0} 个文件`)
    loadFiles()
  } else {
    ElMessage.error(res.message || '恢复失败')
  }
}

async function permanentDeleteSubfolder(row) {
  const pathPrefix = resolveSubfolderPath(row)
  await ElMessageBox.confirm(`确定彻底删除文件夹「${row.name}」及其内容？此操作不可恢复！`, '警告', { type: 'warning' })
  const res = await request.post('/files/permanent-delete-by-path', { pathPrefix })
  if (res.code === 200) {
    ElMessage.success(`已彻底删除：${res.data?.successCount || 0} 个文件`)
    loadFiles()
  } else {
    ElMessage.error(res.message || '删除失败')
  }
}

async function batchPermanentDeleteTrash() {
  const folders = fm.selectedRows.value.filter(r => r.isFolder)
  const files = fm.selectedRows.value.filter(r => !r.isFolder)
  if (!folders.length && !files.length) return ElMessage.warning('请选择要彻底删除的项目')
  const parts = []
  if (folders.length) parts.push(`${folders.length} 个文件夹`)
  if (files.length) parts.push(`${files.length} 个文件`)
  await ElMessageBox.confirm(`确定彻底删除选中的 ${parts.join('和')}？此操作不可恢复！`, '警告', { type: 'warning' })
  let totalCount = 0
  for (const folder of folders) {
    if (folder.isVirtualFolder) {
      const pathPrefix = resolveSubfolderPath(folder)
      const res = await request.post('/files/permanent-delete-by-path', { pathPrefix })
      if (res.code === 200) totalCount += (res.data?.successCount || 0)
    } else {
      const res = await request.delete(`/folders/${folder.id}/permanent`)
      if (res.code === 200) totalCount += 1
    }
  }
  if (files.length) {
    const ids = files.map(r => r.id)
    const res = await request.post('/files/batch/permanent-delete', { ids })
    if (res.code === 200) totalCount += (res.data?.successCount || 0)
  }
  ElMessage.success(`已彻底删除：${totalCount} 个文件`)
  loadFiles()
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
