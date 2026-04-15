<template>
  <div class="file-manager">
    <div class="main-area">
      <div class="toolbar">
        <div class="toolbar-left"><span class="page-title">最近访问</span></div>
        <div class="toolbar-right">
          <el-input v-model="keyword" clearable placeholder="搜索文件名" style="width:180px" @clear="onSearchChange" @keyup.enter="onSearchChange" />
          <el-select v-model="extFilter" clearable placeholder="文件类型" style="width:110px" @change="onSearchChange">
            <el-option label="PDF" value="pdf" />
            <el-option label="Word" value="docx" />
            <el-option label="Excel" value="xlsx" />
            <el-option label="图片" value="jpg" />
            <el-option label="压缩包" value="zip" />
          </el-select>
        </div>
      </div>
      <div class="batch-bar" v-if="fm.selectedRows.value.length > 0">
        <span>已选 {{ fm.selectedRows.value.length }} 项</span>
        <el-button size="small" type="danger" @click="batchRemoveRecent">批量移除记录</el-button>
      </div>
      <FileTable
        :data="displayList" :loading="fm.loading.value" :total="fm.total.value"
        :page="fm.page.value" :page-size="fm.pageSize.value" :action-width="300"
        :get-file-icon="fm.getFileIcon" :parse-tag-ids="fm.parseTagIds" :get-tag-name="fm.getTagName" :get-tag-color="fm.getTagColor"
        @update:page="v => { fm.page.value = v }" @update:pageSize="v => { fm.pageSize.value = v; fm.page.value = 1 }"
        @selection-change="fm.onSelectionChange" @page-change="loadFiles"
        @dblclick-row="row => { if (!row.isFolder) fm.previewFile(row) }"
      >
        <template #actions="{ row }">
          <el-button v-if="row.canView" size="small" @click="fm.previewFile(row)">预览</el-button>
          <el-button v-if="row.canDownload" size="small" @click="fm.downloadFile(row)">下载</el-button>
          <el-button size="small" type="danger" @click="removeRecent(row)">移除记录</el-button>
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
const allRows = ref([])
const keyword = ref('')
const extFilter = ref('')

const filteredRows = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  return allRows.value.filter(f => {
    if (kw && !(f.fileName || '').toLowerCase().includes(kw)) return false
    if (extFilter.value && (f.fileExt || '').toLowerCase() !== extFilter.value) return false
    return true
  })
})

const displayList = computed(() => {
  const page = fm.page.value || 1
  const size = fm.pageSize.value || 20
  const start = (page - 1) * size
  const rows = filteredRows.value.slice(start, start + size)
  return rows.map(f => ({ ...f, isFolder: false, rowKey: `file_${f.id}` }))
})

onMounted(() => { loadFiles(); fm.loadAllTags() })

function refreshTotal() {
  fm.total.value = filteredRows.value.length
}

function onSearchChange() {
  fm.page.value = 1
  refreshTotal()
}

async function loadFiles() {
  fm.loading.value = true
  try {
    const res = await request.get('/files/recent?limit=1000')
    if (res.code === 200) {
      allRows.value = res.data || []
      refreshTotal()
    }
  } finally { fm.loading.value = false }
}

async function removeRecent(row) {
  await ElMessageBox.confirm(`确定移除最近访问记录「${row.fileName}」？`, '提示', { type: 'warning' })
  const res = await request.post('/files/shared/dismiss', { targetType: 3, targetId: row.id })
  if (res.code === 200) {
    fm.selectedRows.value = fm.selectedRows.value.filter(r => r.id !== row.id)
    await loadFiles()
    if (displayList.value.length === 0 && fm.page.value > 1) {
      fm.page.value -= 1
      refreshTotal()
    }
    ElMessage.success('已移除记录')
  } else {
    ElMessage.error(res.message || '移除失败')
  }
}

async function batchRemoveRecent() {
  const rows = fm.selectedRows.value || []
  if (!rows.length) return ElMessage.warning('请先选择记录')
  await ElMessageBox.confirm(`确定移除选中的 ${rows.length} 条最近访问记录？`, '提示', { type: 'warning' })
  const items = rows.map(r => ({ targetType: 3, targetId: r.id }))
  const res = await request.post('/files/shared/batch-dismiss', { items })
  if (res.code === 200) {
    fm.selectedRows.value = []
    await loadFiles()
    if (displayList.value.length === 0 && fm.page.value > 1) {
      fm.page.value -= 1
      refreshTotal()
    }
    ElMessage.success('已批量移除记录')
  } else {
    ElMessage.error(res.message || '批量移除失败')
  }
}
</script>

<style lang="scss" scoped>
.file-manager { display:flex; height:calc(100vh - 120px); background:#fff; border-radius:8px; overflow:hidden; box-shadow:0 2px 8px rgba(0,0,0,0.06); }
.main-area { flex:1; display:flex; flex-direction:column; overflow:hidden;
  .toolbar { display:flex; align-items:center; justify-content:space-between; padding:12px 16px; border-bottom:1px solid #e8e8e8; flex-shrink:0; .toolbar-left { .page-title { font-size:16px; font-weight:600; color:#333 } } .toolbar-right { display:flex; align-items:center; gap:8px } }
  .batch-bar { display:flex; align-items:center; gap:12px; padding:8px 16px; background:#ecf5ff; border-bottom:1px solid #d9ecff; font-size:13px; color:#409eff }
}
</style>
