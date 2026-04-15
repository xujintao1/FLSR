<template>
  <!-- 预览 -->
  <el-dialog v-model="fm.previewVisible.value" :title="fm.previewFile_.value?.fileName" width="80%" destroy-on-close>
    <div class="preview-container">
      <template v-if="fm.previewUrl.value">
        <!-- 图片预览 -->
        <img v-if="fm.previewType.value === 'image'" :src="fm.previewUrl.value" class="preview-image" />
        <!-- PDF预览 -->
        <iframe v-else-if="fm.previewType.value === 'pdf'" :src="fm.previewUrl.value" style="width:100%;height:70vh;border:none;" />
        <!-- Excel预览 -->
        <div v-else-if="fm.previewType.value === 'excel'" class="preview-office-wrap">
          <div v-if="xlsConverting" class="preview-loading"><el-icon class="is-loading"><Loading /></el-icon> 文件格式转换中...</div>
          <VueOfficeExcel v-else :src="excelPreviewSrc" style="width:100%;height:70vh;" @error="onOfficeError" />
        </div>
        <!-- Word预览 -->
        <div v-else-if="fm.previewType.value === 'docx'" class="preview-office-wrap">
          <VueOfficeDocx :src="fm.previewUrl.value" style="width:100%;height:70vh;overflow:auto;" @error="onOfficeError" />
        </div>
        <!-- 其他Office文件（ppt等）：提示下载 -->
        <div v-else-if="fm.previewType.value === 'office'" class="preview-unsupported">
          <el-icon :size="56" color="#409eff"><Document /></el-icon>
          <p class="unsupported-title">{{ fm.previewFile_.value?.fileName }}</p>
          <p class="unsupported-meta" v-if="fm.previewFile_.value?.fileSizeStr">文件大小：{{ fm.previewFile_.value.fileSizeStr }}</p>
          <p class="unsupported-text">该Office文件暂不支持在线预览</p>
          <el-button type="primary" size="large" @click="fm.downloadFile(fm.previewFile_.value)">
            <el-icon style="margin-right:6px"><Download /></el-icon>下载文件查看
          </el-button>
        </div>
        <!-- 视频预览 -->
        <video v-else-if="fm.previewType.value === 'video'" :src="fm.previewUrl.value" controls style="max-width:100%;max-height:70vh;" />
        <!-- 音频预览 -->
        <audio v-else-if="fm.previewType.value === 'audio'" :src="fm.previewUrl.value" controls style="width:100%;" />
        <!-- 文本预览 -->
        <iframe v-else-if="fm.previewType.value === 'text'" :src="fm.previewUrl.value" style="width:100%;height:70vh;border:none;" />
        <!-- 不支持预览 -->
        <div v-else class="preview-unsupported">
          <el-icon :size="48" color="#c0c4cc"><Document /></el-icon>
          <p class="unsupported-text">该文件类型暂不支持在线预览</p>
          <el-button type="primary" @click="fm.downloadFile(fm.previewFile_.value)">下载文件查看</el-button>
        </div>
      </template>
      <div v-else class="preview-loading"><el-icon class="is-loading"><Loading /></el-icon> 加载预览中...</div>
    </div>
  </el-dialog>

  <!-- 新建文件夹 -->
  <el-dialog v-model="fm.createFolderVisible.value" title="新建文件夹" width="400px">
    <el-input v-model="fm.newFolderName.value" placeholder="请输入文件夹名称" @keyup.enter="fm.confirmCreateFolder(onRefresh)" />
    <template #footer>
      <el-button @click="fm.createFolderVisible.value = false">取消</el-button>
      <el-button type="primary" @click="fm.confirmCreateFolder(onRefresh)">确定</el-button>
    </template>
  </el-dialog>

  <!-- 重命名 -->
  <el-dialog v-model="fm.renameDialogVisible.value" :title="fm.renameIsFolder.value ? '重命名文件夹' : '重命名文件'" width="400px">
    <el-input v-model="fm.renameNewName.value" placeholder="请输入新名称" @keyup.enter="fm.confirmRename(onRefresh)" />
    <template #footer>
      <el-button @click="fm.renameDialogVisible.value = false">取消</el-button>
      <el-button type="primary" @click="fm.confirmRename(onRefresh)">确定</el-button>
    </template>
  </el-dialog>

  <!-- 移动 -->
  <el-dialog v-model="fm.moveDialogVisible.value" :title="fm.moveDialogTitle.value" width="500px">
    <p style="margin-bottom:12px;color:#666">选择目标文件夹：</p>
    <el-tree :data="fm.moveFolderTree.value" :props="{ label: 'name', children: 'children' }" node-key="id" highlight-current default-expand-all @node-click="fm.onMoveTargetClick">
      <template #default="{ data }">
        <span><el-icon><Folder /></el-icon> {{ data.name }}</span>
      </template>
    </el-tree>
    <div style="margin-top:12px">
      <el-button size="small" @click="fm.moveTargetId.value = 0">移动到根目录</el-button>
      <span v-if="fm.moveTargetId.value !== null" style="margin-left:12px;color:#409eff">
        目标：{{ fm.moveTargetId.value === 0 ? '根目录' : fm.moveTargetName.value }}
      </span>
    </div>
    <template #footer>
      <el-button @click="fm.moveDialogVisible.value = false">取消</el-button>
      <el-button type="primary" @click="fm.confirmMove(onRefresh)">确定</el-button>
    </template>
  </el-dialog>

  <!-- 标签管理 -->
  <el-dialog v-model="fm.tagDialogVisible.value" title="标签管理" width="500px">
    <div class="tag-manager">
      <div class="tag-section-title">选择标签</div>
      <div class="tag-list">
        <div v-if="fm.allTags.value.length === 0" class="tag-empty">暂无标签，请先创建</div>
        <el-check-tag v-for="tag in fm.allTags.value" :key="tag.id" :checked="fm.selectedTagIds.value.includes(tag.id)" @change="fm.toggleTag(tag.id)" class="tag-item">
          <span class="tag-dot" :style="{ background: tag.color || '#409eff' }"></span>
          {{ tag.name }}
          <span class="tag-count">({{ tag.useCount || 0 }})</span>
        </el-check-tag>
      </div>
      <el-divider />
      <div class="tag-section-title">新建标签</div>
      <div class="tag-create">
        <el-input v-model="fm.newTagName.value" placeholder="标签名称" size="small" style="width:160px" @keyup.enter="fm.createTag" />
        <el-color-picker v-model="fm.newTagColor.value" size="small" />
        <el-button size="small" type="primary" @click="fm.createTag">添加</el-button>
      </div>
    </div>
    <template #footer>
      <el-button @click="fm.tagDialogVisible.value = false">取消</el-button>
      <el-button type="primary" @click="fm.saveFileTags(onRefresh)">保存标签</el-button>
    </template>
  </el-dialog>

  <!-- 版本历史 -->
  <el-dialog v-model="fm.versionVisible.value" title="版本历史" width="700px">
    <el-table :data="fm.versions.value" style="width:100%">
      <el-table-column label="版本" width="70"><template #default="{ row }"><el-tag>v{{ row.version }}</el-tag></template></el-table-column>
      <el-table-column label="文件名" prop="fileName" />
      <el-table-column label="大小" width="100" prop="fileSizeStr" />
      <el-table-column label="上传者" width="100" prop="uploaderName" />
      <el-table-column label="时间" width="160">
        <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="说明" prop="remark" />
      <el-table-column label="操作" width="100" v-if="fm.versionFileIsOwner.value">
        <template #default="{ row }">
          <el-button size="small" @click="fm.rollbackVersion(row, onRefresh)">回滚</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-dialog>

  <!-- 权限抽屉 -->
  <PermissionDrawer v-model="fm.permissionDrawerVisible.value" :target-id="fm.permissionTarget.value?.id" :target-type="fm.permissionTargetType.value" :target-name="fm.permissionTarget.value?.fileName" />
  <!-- 分享 -->
  <ShareDialog v-model="fm.shareDialogVisible.value" :target-id="fm.shareTarget.value?.id" :target-type="1" :target-name="fm.shareTarget.value?.fileName" />
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import VueOfficeExcel from '@vue-office/excel'
import '@vue-office/excel/lib/index.css'
import VueOfficeDocx from '@vue-office/docx'
import '@vue-office/docx/lib/index.css'
import PermissionDrawer from '@/components/files/PermissionDrawer.vue'
import ShareDialog from '@/components/files/ShareDialog.vue'
import * as XLSX from 'xlsx'
import request from '@/utils/request'

const props = defineProps({
  fm: { type: Object, required: true },
  onRefresh: { type: Function, default: () => {} }
})

const xlsConvertedUrl = ref(null)
const xlsConverting = ref(false)

const excelPreviewSrc = computed(() => {
  if (xlsConverting.value) return null
  if (xlsConvertedUrl.value) return xlsConvertedUrl.value
  return props.fm.previewUrl.value
})

watch(() => props.fm.previewVisible.value, async (visible) => {
  if (xlsConvertedUrl.value) {
    URL.revokeObjectURL(xlsConvertedUrl.value)
    xlsConvertedUrl.value = null
  }
  xlsConverting.value = false
  if (!visible) return
  const file = props.fm.previewFile_.value
  if (!file) return
  const ext = (file.fileExt || '').toLowerCase()
  if (ext !== 'xls' || props.fm.previewType.value !== 'excel') return
  xlsConverting.value = true
  try {
    const sourceBlob = await request.get(`/files/${file.id}/download`, { responseType: 'blob' })
    const ab = await sourceBlob.arrayBuffer()
    const wb = XLSX.read(ab, { type: 'array' })
    const xlsxBuf = XLSX.write(wb, { bookType: 'xlsx', type: 'array' })
    const convertedBlob = new Blob([xlsxBuf], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    xlsConvertedUrl.value = URL.createObjectURL(convertedBlob)
  } catch (e) {
    console.error('xls转xlsx失败:', e)
  } finally {
    xlsConverting.value = false
  }
})

function formatTime(t) {
  if (!t) return ''
  return String(t).replace('T', ' ').replace(/\.\d+$/, '')
}

function onOfficeError(e) {
  console.error('Office预览失败:', e)
  ElMessage.warning('文件预览加载失败，请尝试下载查看')
}
</script>

<style lang="scss" scoped>
.preview-container {
  min-height: 400px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  .preview-loading { display: flex; align-items: center; gap: 8px; color: #999; font-size: 16px; }
  .preview-image { max-width: 100%; max-height: 70vh; object-fit: contain; border-radius: 4px; }
  .preview-office-wrap { width: 100%; height: 70vh; overflow: auto; }
  .preview-unsupported { display: flex; flex-direction: column; align-items: center; gap: 12px; padding: 60px 0;
    .unsupported-title { font-size: 16px; font-weight: 600; color: #303133; margin: 0; }
    .unsupported-meta { font-size: 13px; color: #909399; margin: 0; }
    .unsupported-text { font-size: 14px; color: #909399; margin: 0; }
  }
}
.tag-manager {
  .tag-section-title { font-size: 13px; color: #666; margin-bottom: 10px; font-weight: 500; }
  .tag-list {
    display: flex; flex-wrap: wrap; gap: 8px; min-height: 40px;
    .tag-empty { color: #999; font-size: 13px; }
    .tag-item {
      display: inline-flex; align-items: center; gap: 4px;
      .tag-dot { width: 10px; height: 10px; border-radius: 2px; flex-shrink: 0; }
      .tag-count { font-size: 11px; color: #999; }
    }
  }
  .tag-create { display: flex; align-items: center; gap: 8px; }
}
</style>
