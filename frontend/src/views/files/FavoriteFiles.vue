<template>
  <div class="file-manager">
    <div class="main-area">
      <div class="toolbar">
        <div class="toolbar-left"><span class="page-title">我的收藏</span></div>
        <div class="toolbar-right"></div>
      </div>
      <FileTable
        :data="displayList" :loading="fm.loading.value" :total="fm.total.value"
        :show-pagination="false" :action-width="260"
        :get-file-icon="fm.getFileIcon" :parse-tag-ids="fm.parseTagIds" :get-tag-name="fm.getTagName" :get-tag-color="fm.getTagColor"
        @dblclick-row="row => { if (!row.isFolder) fm.previewFile(row) }"
      >
        <template #actions="{ row }">
          <el-button v-if="row.canView" size="small" @click="fm.previewFile(row)">预览</el-button>
          <el-button v-if="row.canDownload" size="small" @click="fm.downloadFile(row)">下载</el-button>
          <el-button size="small" type="warning" @click="unfavorite(row)">取消收藏</el-button>
        </template>
      </FileTable>
    </div>
    <FileDialogs :fm="fm" :on-refresh="loadFiles" />
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useFileManager } from '@/composables/useFileManager'
import FileTable from '@/components/files/FileTable.vue'
import FileDialogs from '@/components/files/FileDialogs.vue'
import request from '@/utils/request'

const fm = useFileManager()
const displayList = computed(() => fm.fileList.value.map(f => ({ ...f, isFolder: false, rowKey: `file_${f.id}` })))

onMounted(() => { loadFiles(); fm.loadAllTags() })

async function loadFiles() {
  fm.loading.value = true
  try {
    const res = await request.get('/files/favorites')
    if (res.code === 200) { fm.fileList.value = res.data; fm.total.value = res.data.length }
  } finally { fm.loading.value = false }
}

async function unfavorite(row) {
  const res = await request.post(`/files/${row.id}/favorite`)
  if (res.code === 200) { ElMessage.success('已取消收藏'); loadFiles() }
}
</script>

<style lang="scss" scoped>
.file-manager { display:flex; height:calc(100vh - 120px); background:#fff; border-radius:8px; overflow:hidden; box-shadow:0 2px 8px rgba(0,0,0,0.06); }
.main-area { flex:1; display:flex; flex-direction:column; overflow:hidden;
  .toolbar { display:flex; align-items:center; justify-content:space-between; padding:12px 16px; border-bottom:1px solid #e8e8e8; flex-shrink:0; .toolbar-left { .page-title { font-size:16px; font-weight:600; color:#333 } } .toolbar-right { display:flex; align-items:center; gap:8px } }
}
</style>
