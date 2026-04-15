<template>
  <div class="import-oa-files">
    <!-- 连接状态和统计 -->
    <el-row :gutter="20" class="stats-row">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <el-icon :size="40" :color="connectionStatus.connected ? '#67c23a' : '#f56c6c'">
              <Connection />
            </el-icon>
            <div class="stat-info">
              <div class="stat-label">MinIO状态</div>
              <div class="stat-value" :style="{ color: connectionStatus.connected ? '#67c23a' : '#f56c6c' }">
                {{ connectionStatus.connected ? '已连接' : '未连接' }}
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <el-icon :size="40" color="#409eff"><Files /></el-icon>
            <div class="stat-info">
              <div class="stat-label">OA文件总数</div>
              <div class="stat-value">{{ minioStats.totalFiles || 0 }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <el-icon :size="40" color="#e6a23c"><FolderOpened /></el-icon>
            <div class="stat-info">
              <div class="stat-label">目录数</div>
              <div class="stat-value">{{ minioStats.directoryCount || 0 }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <el-icon :size="40" color="#909399"><Coin /></el-icon>
            <div class="stat-info">
              <div class="stat-label">总大小</div>
              <div class="stat-value">{{ minioStats.totalSizeStr || '0 B' }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 操作区 -->
    <el-card class="action-card">
      <template #header>
        <div class="card-header">
          <span>同步OA文件到本地系统</span>
          <div class="header-actions">
            <el-button @click="loadStats" :loading="loadingStats">
              <el-icon><Refresh /></el-icon> 刷新统计
            </el-button>
            <el-button type="warning" @click="rebuildFolders" :loading="rebuilding">
              <el-icon><FolderOpened /></el-icon> 重建文件夹结构
            </el-button>
          </div>
        </div>
      </template>

      <!-- 路径导航 -->
      <div class="path-nav">
        <el-breadcrumb separator="/">
          <el-breadcrumb-item @click="navigateTo('')" class="clickable">
            <el-icon><HomeFilled /></el-icon> 根目录 ({{ minioConfig.bucket }})
          </el-breadcrumb-item>
          <el-breadcrumb-item 
            v-for="(part, idx) in pathParts" 
            :key="idx"
            @click="navigateTo(pathParts.slice(0, idx + 1).join('/') + '/')"
            class="clickable">
            {{ part }}
          </el-breadcrumb-item>
        </el-breadcrumb>
      </div>

      <!-- 文件列表 -->
      <el-table 
        :data="fileList" 
        v-loading="loading" 
        @row-dblclick="handleRowDblClick" 
        @selection-change="handleSelectionChange"
        stripe
        ref="tableRef">
        <el-table-column type="selection" width="50" :selectable="canSelect" />
        <el-table-column label="名称" min-width="300">
          <template #default="{ row }">
            <div class="file-name" @click="row.isDir && enterFolder(row)">
              <el-icon v-if="row.isDir" class="folder-icon"><Folder /></el-icon>
              <el-icon v-else class="file-icon"><Document /></el-icon>
              <span>{{ row.displayName || getDisplayName(row.name) }}</span>
              <el-tag v-if="row.imported" type="success" size="small" class="imported-tag">已导入</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="80">
          <template #default="{ row }">
            <el-tag :type="row.isDir ? 'warning' : 'info'" size="small">
              {{ row.isDir ? '目录' : '文件' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="大小" width="120">
          <template #default="{ row }">
            {{ row.isDir ? '-' : formatSize(row.size) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button 
              v-if="row.isDir" 
              type="primary" 
              size="small"
              @click="enterFolder(row)">
              进入
            </el-button>
            <span v-else-if="row.imported" class="text-success">✓ 已同步</span>
          </template>
        </el-table-column>
      </el-table>

      <!-- 批量操作栏 -->
      <div class="batch-actions" v-if="selectedItems.length > 0">
        <div class="selection-info">
          <span>已选择：</span>
          <el-tag type="warning" v-if="selectedDirs.length > 0">{{ selectedDirs.length }} 个目录</el-tag>
          <el-tag type="info" v-if="selectedFiles.length > 0" style="margin-left: 8px;">{{ selectedFiles.length }} 个文件</el-tag>
        </div>
        <div class="action-buttons">
          <el-button type="primary" @click="syncSelected" :loading="syncing">
            <el-icon><Download /></el-icon> 同步选中项
          </el-button>
          <el-button @click="clearSelection">清空选择</el-button>
        </div>
      </div>
    </el-card>

    <!-- 同步结果对话框 -->
    <el-dialog v-model="resultDialogVisible" title="同步结果" width="520px" :close-on-click-modal="false">
      <div class="sync-result-content">
        <div class="result-icon" :class="syncResult.failCount > 0 ? 'warning' : 'success'">
          <el-icon :size="48"><SuccessFilled v-if="syncResult.failCount === 0" /><WarningFilled v-else /></el-icon>
        </div>
        <div class="result-title">{{ syncResult.message }}</div>
        <div class="sync-stats-grid">
          <div class="stat-item success">
            <span class="stat-value">{{ syncResult.successCount }}</span>
            <span class="stat-label">成功</span>
          </div>
          <div class="stat-item info">
            <span class="stat-value">{{ syncResult.skipCount }}</span>
            <span class="stat-label">跳过</span>
          </div>
          <div class="stat-item danger" v-if="syncResult.failCount > 0">
            <span class="stat-value">{{ syncResult.failCount }}</span>
            <span class="stat-label">失败</span>
          </div>
          <div class="stat-item warning" v-if="syncResult.folderCount > 0">
            <span class="stat-value">{{ syncResult.folderCount }}</span>
            <span class="stat-label">文件夹</span>
          </div>
        </div>
        <div v-if="syncResult.importedFiles && syncResult.importedFiles.length > 0" class="file-list-section">
          <div class="section-header">已导入文件 ({{ syncResult.importedFiles.length }})</div>
          <el-scrollbar max-height="180px">
            <div class="file-list-grid">
              <div v-for="f in syncResult.importedFiles" :key="f" class="file-item-card">
                <el-icon class="file-icon-small"><Document /></el-icon>
                <span class="file-name-text">{{ f }}</span>
              </div>
            </div>
          </el-scrollbar>
        </div>
        <el-button type="primary" size="large" @click="resultDialogVisible = false; loadFiles()" style="margin-top: 20px;">
          完成
        </el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Folder, Document, Refresh, HomeFilled, Download, Files, FolderOpened, Coin, Connection, SuccessFilled, WarningFilled } from '@element-plus/icons-vue'
import request from '@/utils/request'

const loading = ref(false)
const loadingStats = ref(false)
const syncing = ref(false)
const rebuilding = ref(false)
const fileList = ref([])
const currentPrefix = ref('')
const resultDialogVisible = ref(false)
const tableRef = ref(null)
const selectedItems = ref([])

const connectionStatus = ref({ connected: false })
const minioStats = ref({})
const minioConfig = ref({ bucket: 'zhongheng' })

const syncResult = ref({
  message: '',
  successCount: 0,
  skipCount: 0,
  failCount: 0,
  folderCount: 0,
  importedFiles: []
})

const selectedDirs = computed(() => selectedItems.value.filter(f => f.isDir))
const selectedFiles = computed(() => selectedItems.value.filter(f => !f.isDir && !f.imported))

const pathParts = computed(() => {
  if (!currentPrefix.value) return []
  return currentPrefix.value.split('/').filter(p => p)
})

onMounted(() => {
  checkConnection()
  loadStats()
  loadFiles()
})

function canSelect(row) {
  return row.isDir || !row.imported
}

function handleSelectionChange(selection) {
  selectedItems.value = selection
}

function clearSelection() {
  tableRef.value?.clearSelection()
  selectedItems.value = []
}

async function checkConnection() {
  try {
    const res = await request.get('/minio-sync/status')
    if (res.code === 200) {
      connectionStatus.value = res.data
      minioConfig.value.bucket = res.data.bucket
    }
  } catch (e) {
    connectionStatus.value = { connected: false, error: e.message }
  }
}

async function loadStats() {
  loadingStats.value = true
  try {
    const res = await request.get('/minio-sync/stats')
    if (res.code === 200) {
      minioStats.value = res.data
    }
  } catch (e) {
    console.error('加载统计失败', e)
  } finally {
    loadingStats.value = false
  }
}

async function loadFiles() {
  loading.value = true
  try {
    const res = await request.get('/minio-sync/browse', {
      params: { prefix: currentPrefix.value, limit: 500 }
    })
    if (res.code === 200) {
      fileList.value = (res.data || []).map(f => ({ ...f, selected: false }))
    }
  } catch (e) {
    ElMessage.error('加载文件列表失败')
  } finally {
    loading.value = false
  }
}

function navigateTo(prefix) {
  currentPrefix.value = prefix
  clearSelection()
  loadFiles()
}

function enterFolder(row) {
  currentPrefix.value = row.name
  clearSelection()
  loadFiles()
}

function handleRowDblClick(row) {
  if (row.isDir) {
    enterFolder(row)
  }
}

function getDisplayName(fullPath) {
  const parts = fullPath.split('/')
  return parts.filter(p => p).pop() || fullPath
}

function formatSize(bytes) {
  if (!bytes || bytes === 0) return '-'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  if (bytes < 1024 * 1024 * 1024) return (bytes / 1024 / 1024).toFixed(1) + ' MB'
  return (bytes / 1024 / 1024 / 1024).toFixed(2) + ' GB'
}

async function rebuildFolders() {
  rebuilding.value = true
  try {
    const res = await request.post('/minio-sync/rebuild-folders')
    if (res.code === 200) {
      ElMessage.success(res.message || '文件夹结构重建完成')
      loadFiles()
    } else {
      ElMessage.error(res.message || '重建失败')
    }
  } catch (e) {
    ElMessage.error('重建失败: ' + (e.message || '未知错误'))
  } finally {
    rebuilding.value = false
  }
}

async function syncSelected() {
  if (selectedItems.value.length === 0) {
    ElMessage.warning('请先选择要同步的文件或目录')
    return
  }

  syncing.value = true
  let totalSuccess = 0
  let totalSkip = 0
  let totalFail = 0
  let totalFolders = 0
  let allImported = []

  try {
    // 先处理目录
    for (const dir of selectedDirs.value) {
      const res = await request.post('/minio-sync/sync', {
        prefix: dir.name,
        recursive: true,
        createFolders: true
      })
      if (res.code === 200 && res.data) {
        totalSuccess += res.data.successCount || 0
        totalSkip += res.data.skipCount || 0
        totalFail += res.data.failCount || 0
        totalFolders += res.data.folderCount || 0
        if (res.data.importedFiles) {
          allImported = allImported.concat(res.data.importedFiles)
        }
      }
    }

    // 再处理单个文件（也走 sync 接口，确保自动创建文件夹）
    for (const file of selectedFiles.value) {
      try {
        const res = await request.post('/minio-sync/sync', {
          prefix: file.name,
          recursive: false,
          createFolders: true
        })
        if (res.code === 200 && res.data) {
          totalSuccess += res.data.successCount || 0
          totalSkip += res.data.skipCount || 0
          totalFail += res.data.failCount || 0
          totalFolders += res.data.folderCount || 0
          if (res.data.importedFiles) {
            allImported = allImported.concat(res.data.importedFiles)
          }
          if ((res.data.successCount || 0) > 0) file.imported = true
        } else {
          totalFail++
        }
      } catch (e) {
        totalFail++
      }
    }

    syncResult.value = {
      message: `同步完成：成功 ${totalSuccess} 个，跳过 ${totalSkip} 个，失败 ${totalFail} 个`,
      successCount: totalSuccess,
      skipCount: totalSkip,
      failCount: totalFail,
      folderCount: totalFolders,
      importedFiles: allImported
    }
    resultDialogVisible.value = true
    loadStats()
    clearSelection()

  } catch (e) {
    ElMessage.error('同步失败: ' + (e.message || '未知错误'))
  } finally {
    syncing.value = false
  }
}
</script>

<style scoped>
.import-oa-files {
  padding: 20px;
}

.stats-row {
  margin-bottom: 20px;
}

.stat-card {
  height: 100px;
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 16px;
}

.stat-info {
  flex: 1;
}

.stat-label {
  font-size: 14px;
  color: #909399;
}

.stat-value {
  font-size: 24px;
  font-weight: bold;
  color: #303133;
}

.action-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.path-nav {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  padding: 12px 16px;
  background: #f5f7fa;
  border-radius: 4px;
}

.clickable {
  cursor: pointer;
}

.clickable:hover {
  color: #409eff;
}

.file-name {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.folder-icon {
  color: #e6a23c;
  font-size: 20px;
}

.file-icon {
  color: #909399;
  font-size: 20px;
}

.imported-tag {
  margin-left: 8px;
}

.batch-actions {
  margin-top: 16px;
  padding: 12px 16px;
  background: #ecf5ff;
  border-radius: 4px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.selection-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.action-buttons {
  display: flex;
  gap: 10px;
}

.text-success {
  color: #67c23a;
}

.sync-result-content {
  text-align: center;
  padding: 10px 0;
}

.result-icon {
  margin-bottom: 16px;
}

.result-icon.success {
  color: #67c23a;
}

.result-icon.warning {
  color: #e6a23c;
}

.result-title {
  font-size: 18px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 20px;
}

.sync-stats-grid {
  display: flex;
  justify-content: center;
  gap: 24px;
  margin-bottom: 20px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 12px 20px;
  border-radius: 8px;
  min-width: 80px;
}

.stat-item.success {
  background: #f0f9eb;
  color: #67c23a;
}

.stat-item.info {
  background: #f4f4f5;
  color: #909399;
}

.stat-item.danger {
  background: #fef0f0;
  color: #f56c6c;
}

.stat-item.warning {
  background: #fdf6ec;
  color: #e6a23c;
}

.stat-value {
  font-size: 24px;
  font-weight: 600;
}

.stat-label {
  font-size: 12px;
  margin-top: 4px;
}

.file-list-section {
  text-align: left;
  background: #fafafa;
  border-radius: 8px;
  padding: 12px;
}

.section-header {
  font-size: 14px;
  font-weight: 500;
  color: #606266;
  margin-bottom: 10px;
}

.file-list-grid {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.file-item-card {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  background: #fff;
  border-radius: 4px;
  font-size: 13px;
  color: #606266;
}

.file-icon-small {
  color: #67c23a;
  flex-shrink: 0;
}

.file-name-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
