<template>
  <div class="file-table-wrap">
    <el-table v-loading="loading" :data="data" row-key="rowKey" style="width: 100%" @selection-change="$emit('selection-change', $event)">
      <el-table-column type="selection" width="40" />
      <el-table-column label="文件名" min-width="260">
        <template #default="{ row }">
          <div
            class="file-name-cell"
            :draggable="enableDrag"
            @dblclick="$emit('dblclick-row', row)"
            @dragstart="onRowDragStart($event, row)"
            @dragover="onRowDragOver($event, row)"
            @drop="onRowDrop($event, row)"
          >
            <el-icon v-if="isFolderLike(row)" style="font-size:20px;color:#f0c040;margin-right:8px"><Folder /></el-icon>
            <img v-else :src="getFileIcon(row.fileExt)" class="file-icon" />
            <span class="name-text">{{ isFolderLike(row) ? (row.name || row.fileName) : row.fileName }}</span>
            <el-tag v-if="row.isFavorite" size="small" type="warning" effect="plain" style="margin-left:6px">已收藏</el-tag>
            <el-tag v-if="!isFolderLike(row) && !row.isOwner && showSharedTag" size="small" type="info" effect="plain" style="margin-left:6px">共享</el-tag>
            <template v-if="!isFolderLike(row) && row.tagIds">
              <el-tag v-for="tid in parseTagIds(row.tagIds)" :key="tid" size="small" :color="getTagColor(tid)" effect="dark" style="margin-left:4px;border:none;color:#fff">{{ getTagName(tid) }}</el-tag>
            </template>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="大小" width="100">
        <template #default="{ row }">
          {{ row.fileSizeStr || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="类型" width="80">
        <template #default="{ row }">
          <el-tag v-if="isFolderLike(row)" size="small" type="warning" effect="plain">文件夹</el-tag>
          <el-tag v-else size="small" effect="plain">{{ row.fileExt?.toUpperCase() || '-' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="上传者" width="110">
        <template #default="{ row }">
          {{ row.uploaderName || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="时间" width="160">
        <template #default="{ row }">
          {{ formatTime(row.createdAt) || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="版本" width="70" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.version && row.version !== '-'" size="small">v{{ row.version }}</el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" :width="actionWidth" fixed="right">
        <template #default="{ row }">
          <div class="action-btns">
            <slot name="actions" :row="row"></slot>
          </div>
        </template>
      </el-table-column>
    </el-table>
    <div class="pagination" v-if="showPagination">
      <el-pagination
        :current-page="currentPage"
        :page-size="currentPageSize"
        :total="total"
        :page-sizes="[20, 50, 100]"
        layout="total, sizes, prev, pager, next"
        @update:current-page="v => { currentPage = v }"
        @update:page-size="v => { currentPageSize = v }"
        @change="$emit('page-change')"
      />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

function formatTime(t) {
  if (!t) return ''
  return String(t).replace('T', ' ').replace(/\.\d+$/, '')
}

function isFolderLike(row) {
  return !!(row && (row.isFolder || row.fileExt === 'folder' || row.mimeType === 'inode/directory'))
}

const props = defineProps({
  data: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  total: { type: Number, default: 0 },
  page: { type: Number, default: 1 },
  pageSize: { type: Number, default: 20 },
  showPagination: { type: Boolean, default: true },
  showSharedTag: { type: Boolean, default: false },
  enableDrag: { type: Boolean, default: false },
  actionWidth: { type: Number, default: 300 },
  getFileIcon: { type: Function, required: true },
  parseTagIds: { type: Function, required: true },
  getTagName: { type: Function, required: true },
  getTagColor: { type: Function, required: true }
})

const emit = defineEmits(['selection-change', 'dblclick-row', 'page-change', 'update:page', 'update:pageSize', 'row-drag-start', 'row-drag-drop'])

function onRowDragStart(e, row) {
  if (!props.enableDrag) return
  e.dataTransfer.effectAllowed = 'move'
  emit('row-drag-start', row)
}

function onRowDragOver(e, row) {
  if (!props.enableDrag || !isFolderLike(row)) return
  e.preventDefault()
  e.dataTransfer.dropEffect = 'move'
}

function onRowDrop(e, row) {
  if (!props.enableDrag || !isFolderLike(row)) return
  e.preventDefault()
  emit('row-drag-drop', row)
}

const currentPage = computed({
  get: () => props.page,
  set: v => emit('update:page', v)
})
const currentPageSize = computed({
  get: () => props.pageSize,
  set: v => emit('update:pageSize', v)
})
</script>

<style lang="scss" scoped>
.file-table-wrap {
  flex: 1;
  overflow-y: auto;
  .file-name-cell {
    display: flex;
    align-items: center;
    gap: 8px;
    cursor: pointer;
    .file-icon { width: 24px; height: 24px; flex-shrink: 0; }
    .name-text { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    &:hover .name-text { color: #409eff; }
  }
  .action-btns {
    display: flex;
    align-items: center;
    gap: 6px;
    flex-wrap: nowrap;
  }
  .pagination {
    padding: 16px;
    display: flex;
    justify-content: flex-end;
  }
}
</style>
