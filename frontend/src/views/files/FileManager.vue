<template>
  <div class="file-manager">
    <template v-if="showSidebar">
      <div class="sidebar" :style="{ width: sidebarWidth + 'px' }">
        <div class="sidebar-header">
          <span class="sidebar-title">文件目录</span>
          <el-tooltip content="新建文件夹">
            <el-icon class="add-btn" @click="showCreateFolder(0)"><FolderAdd /></el-icon>
          </el-tooltip>
        </div>
        <el-tree
          ref="treeRef"
          :data="folderTree"
          :props="{ label: 'name', children: 'children' }"
          node-key="id"
          highlight-current
          :expand-on-click-node="false"
          @node-click="onFolderClick"
        >
          <template #default="{ data }">
            <span class="folder-node">
              <el-icon><Folder /></el-icon>
              <span class="node-label">{{ data.name }}</span>
              <span class="node-actions">
                <el-icon @click.stop="showCreateFolder(data.id)" title="新建子文件夹"><Plus /></el-icon>
                <el-icon @click.stop="startRenameFolder(data)" title="重命名"><Edit /></el-icon>
                <el-icon @click.stop="startMoveFolder(data)" title="移动"><Rank /></el-icon>
                <el-icon @click.stop="deleteFolder(data)" title="删除"><Delete /></el-icon>
                <el-icon @click.stop="openFolderPermission(data)" title="权限管理"><Setting /></el-icon>
              </span>
            </span>
          </template>
        </el-tree>
        <!-- 存储空间 -->
        <div class="storage-info" v-if="storageData">
          <div class="storage-label">存储空间</div>
          <el-progress :percentage="storageData.percentage" :stroke-width="6" :color="storageData.percentage > 80 ? '#f56c6c' : '#409eff'" />
          <div class="storage-text">{{ storageData.usedStr }} / {{ storageData.quotaStr }}</div>
        </div>
      </div>
      <div class="resize-bar" @mousedown="startResize"></div>
    </template>

    <div class="main-area">
      <div class="toolbar">
        <div class="toolbar-left">
          <template v-if="viewMode === 'my'">
            <el-breadcrumb separator="/">
              <el-breadcrumb-item @click="navigateTo(null)"><span class="breadcrumb-link">全部文件</span></el-breadcrumb-item>
              <el-breadcrumb-item v-for="crumb in breadcrumbs" :key="crumb.id" @click="navigateTo(crumb)"><span class="breadcrumb-link">{{ crumb.name }}</span></el-breadcrumb-item>
            </el-breadcrumb>
          </template>
          <template v-else-if="viewMode === 'shared' && sharedFolderBreadcrumbs.length > 0">
            <el-breadcrumb separator="/">
              <el-breadcrumb-item @click="backToSharedRoot"><span class="breadcrumb-link">共享给我的文件</span></el-breadcrumb-item>
              <el-breadcrumb-item v-for="crumb in sharedFolderBreadcrumbs" :key="crumb.id"><span class="breadcrumb-link">{{ crumb.name }}</span></el-breadcrumb-item>
            </el-breadcrumb>
          </template>
          <template v-else>
            <span class="page-title">{{ pageTitle }}</span>
          </template>
        </div>
        <div class="toolbar-right">
          <el-input v-model="searchKeyword" placeholder="搜索文件名" clearable style="width: 180px; margin-right: 8px" @keyup.enter="loadFiles" @clear="loadFiles">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-select v-model="filterExt" placeholder="文件类型" clearable style="width: 110px; margin-right: 8px" @change="loadFiles">
            <el-option label="PDF" value="pdf" />
            <el-option label="Word" value="docx" />
            <el-option label="Excel" value="xlsx" />
            <el-option label="图片" value="jpg" />
            <el-option label="压缩包" value="zip" />
          </el-select>
          <el-popover placement="bottom" :width="360" trigger="click">
            <template #reference>
              <el-button :type="hasAdvancedFilter ? 'primary' : ''" plain>
                <el-icon><Filter /></el-icon> 筛选
              </el-button>
            </template>
            <div class="adv-filter">
              <div class="adv-row"><span>上传人</span><el-input v-model="filterUploaderName" placeholder="上传人姓名" clearable size="small" /></div>
              <div class="adv-row"><span>开始日期</span><el-date-picker v-model="filterStartDate" type="date" placeholder="开始日期" value-format="YYYY-MM-DD" size="small" style="width:100%" /></div>
              <div class="adv-row"><span>结束日期</span><el-date-picker v-model="filterEndDate" type="date" placeholder="结束日期" value-format="YYYY-MM-DD" size="small" style="width:100%" /></div>
              <div class="adv-row" style="justify-content:flex-end;gap:8px">
                <el-button size="small" @click="clearAdvancedFilter">重置</el-button>
                <el-button size="small" type="primary" @click="loadFiles">搜索</el-button>
              </div>
            </div>
          </el-popover>
          <!-- 标签筛选 -->
          <el-select v-model="filterTagId" placeholder="标签筛选" clearable style="width: 120px" @change="loadFiles">
            <el-option v-for="tag in allTags" :key="tag.id" :label="tag.name" :value="tag.id">
              <span :style="{ display: 'inline-block', width: '10px', height: '10px', borderRadius: '2px', background: tag.color || '#409eff', marginRight: '6px' }"></span>
              {{ tag.name }}
            </el-option>
          </el-select>
          <template v-if="viewMode === 'my'">
            <el-button type="primary" @click="triggerUpload" :disabled="!canUpload">
              <el-icon><Upload /></el-icon> 上传文件
            </el-button>
            <el-button type="success" @click="triggerFolderUpload" :disabled="!canUpload">
              <el-icon><FolderAdd /></el-icon> 上传文件夹
            </el-button>
            <el-button @click="showCreateFolder(currentFolderId)">
              <el-icon><FolderAdd /></el-icon> 新建文件夹
            </el-button>
            <el-button type="warning" @click="syncMyFiles" :loading="syncing">
              <el-icon><Refresh /></el-icon> 同步
            </el-button>
          </template>
          <!-- 共享文件夹内：上传按钮 -->
          <template v-if="viewMode === 'shared' && sharedFolderBreadcrumbs.length > 0 && currentSharedFolderCanUpload">
            <el-button type="primary" @click="triggerSharedUpload">
              <el-icon><Upload /></el-icon> 上传文件到此文件夹
            </el-button>
          </template>
          <input ref="fileInput" type="file" multiple style="display:none" @change="handleFileSelect" />
          <input ref="folderInput" type="file" multiple webkitdirectory directory style="display:none" @change="handleFolderSelect" />
          <input ref="sharedFileInput" type="file" multiple style="display:none" @change="handleSharedFileSelect" />
        </div>
      </div>

      <!-- 批量操作栏 -->
      <div class="batch-bar" v-if="selectedRows.length > 0">
        <span>已选 {{ selectedRows.length }} 项</span>
        <template v-if="viewMode === 'trash'">
          <el-button size="small" type="danger" @click="batchPermanentDelete">批量彻底删除</el-button>
        </template>
        <template v-else-if="viewMode === 'shared'">
          <el-button size="small" @click="batchMoveDialog">批量保存到我的文件</el-button>
          <el-button size="small" @click="batchDownload">批量下载</el-button>
          <el-button size="small" type="warning" @click="batchDismiss">批量从列表移除</el-button>
        </template>
        <template v-else>
          <el-button size="small" type="danger" @click="batchDelete" v-if="selectedRows.some(r => r.isOwner)">批量删除</el-button>
          <el-button size="small" @click="batchMoveDialog">批量移动</el-button>
          <el-button size="small" @click="batchDownload">批量下载</el-button>
        </template>
      </div>

      <div class="file-list">
        <el-table v-loading="loading" :data="displayList" row-key="rowKey" style="width: 100%" @selection-change="onSelectionChange">
          <el-table-column type="selection" width="40" />
          <el-table-column label="文件名" min-width="260">
            <template #default="{ row }">
              <div class="file-name-cell" @dblclick="row.isFolder ? openFolderRow(row) : previewFile(row)">
                <el-icon v-if="row.isFolder" style="font-size:20px;color:#f0c040;margin-right:8px"><Folder /></el-icon>
                <img v-else :src="getFileIcon(row.fileExt)" class="file-icon" />
                <span class="name-text">{{ row.isFolder ? row.name : row.fileName }}</span>
                <el-tag v-if="row.isFavorite" size="small" type="warning" effect="plain" style="margin-left:6px">已收藏</el-tag>
                <el-tag v-if="!row.isFolder && !row.isOwner && viewMode !== 'shared'" size="small" type="info" effect="plain" style="margin-left:6px">共享</el-tag>
                <template v-if="!row.isFolder && row.tagIds">
                  <el-tag v-for="tid in parseTagIds(row.tagIds)" :key="tid" size="small" :color="getTagColor(tid)" effect="dark" style="margin-left:4px;border:none;color:#fff">{{ getTagName(tid) }}</el-tag>
                </template>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="大小" width="100" prop="fileSizeStr" />
          <el-table-column label="类型" width="80">
            <template #default="{ row }">
              <el-tag v-if="row.isFolder" size="small" type="warning" effect="plain">文件夹</el-tag>
              <el-tag v-else size="small" effect="plain">{{ row.fileExt?.toUpperCase() || '-' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="上传者" width="110" prop="uploaderName" />
          <el-table-column label="时间" width="160">
            <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="版本" width="70" align="center">
            <template #default="{ row }">
              <el-tag v-if="!row.isFolder" size="small">v{{ row.version }}</el-tag>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="320" fixed="right">
            <template #default="{ row }">
              <div class="action-btns">
              <template v-if="viewMode === 'trash'">
                <el-button size="small" type="primary" @click="restoreItem(row)">恢复</el-button>
                <el-button size="small" type="danger" @click="permanentDeleteItem(row)">彻底删除</el-button>
              </template>
              <template v-else-if="row.isFolder">
                <el-button size="small" type="primary" @click="openFolderRow(row)">打开</el-button>
                <el-button v-if="row.isOwner" size="small" @click="startRenameFolder(row)">重命名</el-button>
                <el-dropdown trigger="click" @command="(cmd) => handleFolderCommand(cmd, row)">
                  <el-button size="small">更多<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="favorite">{{ row.isFavorite ? '取消收藏' : '收藏' }}</el-dropdown-item>
                      <el-dropdown-item command="move" v-if="row.isOwner">移动</el-dropdown-item>
                      <el-dropdown-item command="permission" v-if="row.canGrant">权限管理</el-dropdown-item>
                      <el-dropdown-item command="copyfolder" v-if="!row.isOwner">复制到我的文件</el-dropdown-item>
                      <el-dropdown-item command="delete" v-if="row.isOwner" divided>移至回收站</el-dropdown-item>
                      <el-dropdown-item command="dismiss" v-if="!row.isOwner" divided>
                        <span style="color:#e6a23c">从共享列表移除</span>
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </template>
              <template v-else>
                <el-button v-if="row.canView" size="small" @click="previewFile(row)">预览</el-button>
                <el-button v-if="row.canDownload" size="small" @click="downloadFile(row)">下载</el-button>
                <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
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
                      <el-dropdown-item command="savecopy" v-if="!row.isOwner && row.canView">保存到我的文件</el-dropdown-item>
                      <el-dropdown-item command="delete" v-if="row.isOwner" divided>移至回收站</el-dropdown-item>
                      <el-dropdown-item command="dismiss" v-if="!row.isOwner" divided>
                        <span style="color:#e6a23c">从共享列表移除</span>
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </template>
              </div>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination">
          <el-pagination v-model:current-page="page" v-model:page-size="pageSize" :total="total" :page-sizes="[20, 50, 100]" layout="total, sizes, prev, pager, next" @change="loadFiles" />
        </div>
      </div>
    </div>

    <el-dialog v-model="previewVisible" :title="previewFile_?.fileName" width="80%" destroy-on-close>
      <div class="preview-container">
        <iframe v-if="previewUrl" :src="previewUrl" style="width:100%;height:70vh;border:none;" />
        <div v-else class="preview-loading"><el-icon class="is-loading"><Loading /></el-icon> 加载预览中...</div>
      </div>
    </el-dialog>

    <el-dialog v-model="createFolderVisible" title="新建文件夹" width="400px">
      <el-input v-model="newFolderName" placeholder="请输入文件夹名称" @keyup.enter="confirmCreateFolder" />
      <template #footer>
        <el-button @click="createFolderVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmCreateFolder">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="renameDialogVisible" :title="renameIsFolder ? '重命名文件夹' : '重命名文件'" width="400px">
      <el-input v-model="renameNewName" placeholder="请输入新名称" @keyup.enter="confirmRename" />
      <template #footer>
        <el-button @click="renameDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmRename">确定</el-button>
      </template>
    </el-dialog>

    <!-- 移动文件夹/文件对话框 -->
    <el-dialog v-model="moveDialogVisible" :title="moveDialogTitle" width="500px">
      <p style="margin-bottom:12px;color:#666">选择目标文件夹：</p>
      <el-tree
        :data="moveFolderTree"
        :props="{ label: 'name', children: 'children' }"
        node-key="id"
        highlight-current
        default-expand-all
        @node-click="onMoveTargetClick"
      >
        <template #default="{ data }">
          <span><el-icon><Folder /></el-icon> {{ data.name }}</span>
        </template>
      </el-tree>
      <div style="margin-top:12px">
        <el-button size="small" @click="moveTargetId = 0">移动到根目录</el-button>
        <span v-if="moveTargetId !== null" style="margin-left:12px;color:#409eff">
          目标：{{ moveTargetId === 0 ? '根目录' : moveTargetName }}
        </span>
      </div>
      <template #footer>
        <el-button @click="moveDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmMove">确定</el-button>
      </template>
    </el-dialog>

    <!-- 标签管理对话框 -->
    <el-dialog v-model="tagDialogVisible" title="标签管理" width="500px">
      <div class="tag-manager">
        <div class="tag-section-title">选择标签</div>
        <div class="tag-list">
          <div v-if="allTags.length === 0" class="tag-empty">暂无标签，请先创建</div>
          <el-check-tag v-for="tag in allTags" :key="tag.id" :checked="selectedTagIds.includes(tag.id)" @change="toggleTag(tag.id)" class="tag-item">
            <span class="tag-dot" :style="{ background: tag.color || '#409eff' }"></span>
            {{ tag.name }}
            <span class="tag-count">({{ tag.useCount || 0 }})</span>
          </el-check-tag>
        </div>
        <el-divider />
        <div class="tag-section-title">新建标签</div>
        <div class="tag-create">
          <el-input v-model="newTagName" placeholder="标签名称" size="small" style="width:160px" @keyup.enter="createTag" />
          <el-color-picker v-model="newTagColor" size="small" />
          <el-button size="small" type="primary" @click="createTag">添加</el-button>
        </div>
      </div>
      <template #footer>
        <el-button @click="tagDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveFileTags">保存标签</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="versionVisible" title="版本历史" width="700px">
      <el-table :data="versions" style="width:100%">
        <el-table-column label="版本" width="70" prop="version">
          <template #default="{ row }"><el-tag>v{{ row.version }}</el-tag></template>
        </el-table-column>
        <el-table-column label="文件名" prop="fileName" />
        <el-table-column label="大小" width="100" prop="fileSizeStr" />
        <el-table-column label="上传者" width="100" prop="uploaderName" />
        <el-table-column label="时间" width="160">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="说明" prop="remark" />
        <el-table-column label="操作" width="100" v-if="versionFileIsOwner">
          <template #default="{ row }">
            <el-button size="small" @click="rollbackVersion(row)">回滚</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <PermissionDrawer v-model="permissionDrawerVisible" :target-id="permissionTarget?.id" :target-type="permissionTargetType" :target-name="permissionTarget?.fileName" />
    <ShareDialog v-model="shareDialogVisible" :target-id="shareTarget?.id" :target-type="1" :target-name="shareTarget?.fileName" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Setting, Edit, Delete, Rank, Filter } from '@element-plus/icons-vue'
import { useUserStore } from '@/utils/store'
import PermissionDrawer from '@/components/files/PermissionDrawer.vue'
import ShareDialog from '@/components/files/ShareDialog.vue'
import request from '@/utils/request'

function formatTime(t) {
  if (!t) return ''
  return String(t).replace('T', ' ').replace(/\.\d+$/, '')
}

const route = useRoute()
const userStore = useUserStore()
const currentUserId = computed(() => userStore.user?.id)
const viewMode = computed(() => route.meta?.viewMode || 'my')
const showSidebar = computed(() => viewMode.value === 'my')

const pageTitle = computed(() => {
  const titles = { my: '全部文件', shared: '共享给我的文件', dept: '部门文件', company: '公司文件', recent: '最近访问', favorites: '我的收藏', trash: '回收站' }
  return titles[viewMode.value] || '文件列表'
})

const folderList = ref([])
const fileList = ref([])
const displayList = computed(() => {
  const kw = searchKeyword.value
  const ext = filterExt.value
  const allFolders = folderList.value.map(f => ({
    ...f,
    isFolder: true,
    isOwner: f.ownerId === currentUserId.value,
    rowKey: `folder_${f.id}`,
    fileSizeStr: `${f.fileCount || 0} 项`,
    uploaderName: f.ownerName,
    version: '-',
    children: undefined
  }))
  const folders = ext ? [] : (kw ? allFolders.filter(f => f.name && f.name.toLowerCase().includes(kw.toLowerCase())) : allFolders)
  const files = fileList.value.map(f => ({ ...f, isFolder: false, rowKey: `file_${f.id}` }))
  if (filterTagId.value) {
    const filtered = files.filter(f => f.tagIds && parseTagIds(f.tagIds).includes(filterTagId.value))
    return [...folders, ...filtered]
  }
  return [...folders, ...files]
})

const treeRef = ref()
const fileInput = ref()
const folderInput = ref()
const sharedFileInput = ref()
const loading = ref(false)
const sidebarWidth = ref(220)
const folderTree = ref([])
const currentFolderId = ref(null)
const breadcrumbs = ref([])
const page = ref(1)
const pageSize = ref(20)
const total = ref(0)
const searchKeyword = ref('')
const filterExt = ref('')
const filterUploaderName = ref('')
const filterStartDate = ref('')
const filterEndDate = ref('')
const filterTagId = ref(null)
const canUpload = ref(true)
const syncing = ref(false)
const previewVisible = ref(false)
const previewUrl = ref('')
const previewFile_ = ref(null)
const createFolderVisible = ref(false)
const newFolderName = ref('')
const createFolderParentId = ref(0)
const versionVisible = ref(false)
const versions = ref([])
const versionFileId = ref(null)
const versionFileIsOwner = ref(false)
const permissionDrawerVisible = ref(false)
const permissionTarget = ref(null)
const permissionTargetType = ref(1)
const shareDialogVisible = ref(false)
const shareTarget = ref(null)
const sharedFolderBreadcrumbs = ref([])
const currentSharedFolderCanUpload = ref(false)
const renameDialogVisible = ref(false)
const renameNewName = ref('')
const renameTargetId = ref(null)
const renameIsFolder = ref(false)
const selectedRows = ref([])
const storageData = ref(null)

// 移动相关
const moveDialogVisible = ref(false)
const moveDialogTitle = ref('移动')
const moveFolderTree = ref([])
const moveTargetId = ref(null)
const moveTargetName = ref('')
const moveSourceId = ref(null)
const moveSourceIsFolder = ref(false)
const moveBatchIds = ref([])

// 标签相关
const tagDialogVisible = ref(false)
const allTags = ref([])
const selectedTagIds = ref([])
const tagFileId = ref(null)
const newTagName = ref('')
const newTagColor = ref('#409eff')

const hasAdvancedFilter = computed(() => !!(filterUploaderName.value || filterStartDate.value || filterEndDate.value))

function clearAdvancedFilter() {
  filterUploaderName.value = ''
  filterStartDate.value = ''
  filterEndDate.value = ''
  loadFiles()
}

onMounted(() => {
  if (viewMode.value === 'my') {
    loadFolderTree()
    loadStorageInfo()
  }
  loadFiles()
  loadAllTags()
})

watch(() => route.path, () => {
  currentFolderId.value = null
  breadcrumbs.value = []
  sharedFolderBreadcrumbs.value = []
  currentSharedFolderCanUpload.value = false
  page.value = 1
  searchKeyword.value = ''
  filterExt.value = ''
  filterTagId.value = null
  clearAdvancedFilter()
  if (viewMode.value === 'my') {
    loadFolderTree()
    loadStorageInfo()
  }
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

async function loadAllTags() {
  try {
    const res = await request.get('/tags')
    if (res.code === 200) allTags.value = res.data
  } catch (e) { /* ignore */ }
}

function extractDirectChildren(treeData, parentId) {
  if (!parentId || parentId === 0) {
    return (treeData || []).map(n => ({ ...n, children: undefined }))
  }
  for (const node of (treeData || [])) {
    if (node.id === parentId) {
      return (node.children || []).map(n => ({ ...n, children: undefined }))
    }
    if (node.children && node.children.length > 0) {
      const found = extractDirectChildren(node.children, parentId)
      if (found) return found
    }
  }
  return []
}

async function loadFiles() {
  loading.value = true
  try {
    const mode = viewMode.value

    if (mode === 'recent') {
      folderList.value = []
      const res = await request.get('/files/recent?limit=50')
      if (res.code === 200) { fileList.value = res.data; total.value = res.data.length }
      return
    }
    if (mode === 'favorites') {
      folderList.value = []
      const res = await request.get('/files/favorites')
      if (res.code === 200) { fileList.value = res.data; total.value = res.data.length }
      return
    }
    if (mode === 'trash') {
      const [folderRes, fileRes] = await Promise.all([
        request.get('/folders/trash'),
        request.get(`/files/list?viewMode=trash&page=${page.value}&size=${pageSize.value}`)
      ])
      folderList.value = folderRes.code === 200 ? folderRes.data : []
      if (fileRes.code === 200) {
        fileList.value = fileRes.data.records
        total.value = (folderList.value?.length || 0) + fileRes.data.total
      }
      return
    }

    if (mode === 'my') {
      const fid = currentFolderId.value || 0
      folderList.value = extractDirectChildren(folderTree.value, fid)
    } else if (mode === 'shared') {
      const folderUrl = currentFolderId.value ? `/files/shared-folders?parentId=${currentFolderId.value}` : '/files/shared-folders'
      const folderRes = await request.get(folderUrl)
      folderList.value = folderRes.code === 200 ? folderRes.data : []
    } else {
      folderList.value = []
    }

    const params = new URLSearchParams({ page: page.value, size: pageSize.value })
    if (currentFolderId.value != null) params.append('folderId', currentFolderId.value)
    if (searchKeyword.value) params.append('keyword', searchKeyword.value)
    if (filterExt.value) params.append('fileExt', filterExt.value)
    if (filterUploaderName.value) params.append('uploaderName', filterUploaderName.value)
    if (filterStartDate.value) params.append('startDate', filterStartDate.value)
    if (filterEndDate.value) params.append('endDate', filterEndDate.value)
    if (mode === 'shared') params.append('viewMode', 'shared')
    if (mode === 'dept') params.append('viewMode', 'dept')
    if (mode === 'company') params.append('viewMode', 'company')
    const res = await request.get('/files/list?' + params.toString())
    if (res.code === 200) {
      fileList.value = res.data.records
      total.value = (folderList.value?.length || 0) + res.data.total
    }
  } finally {
    loading.value = false
  }
}

function onSelectionChange(rows) {
  selectedRows.value = rows
}

function onFolderClick(data) {
  currentFolderId.value = data.id
  const path = findFolderPath(folderTree.value, data.id)
  breadcrumbs.value = path || [{ id: data.id, name: data.name }]
  page.value = 1
  loadFiles()
}

function findFolderPath(tree, targetId, path = []) {
  for (const node of tree) {
    const currentPath = [...path, { id: node.id, name: node.name }]
    if (node.id === targetId) return currentPath
    if (node.children && node.children.length > 0) {
      const found = findFolderPath(node.children, targetId, currentPath)
      if (found) return found
    }
  }
  return null
}

function navigateTo(crumb) {
  if (!crumb) {
    currentFolderId.value = null
    breadcrumbs.value = []
  } else {
    currentFolderId.value = crumb.id
    const idx = breadcrumbs.value.findIndex(b => b.id === crumb.id)
    if (idx >= 0) breadcrumbs.value = breadcrumbs.value.slice(0, idx + 1)
  }
  page.value = 1
  loadFiles()
}

function openFolderRow(folder) {
  if (viewMode.value === 'shared') {
    currentFolderId.value = folder.id
    sharedFolderBreadcrumbs.value.push({ id: folder.id, name: folder.name })
    currentSharedFolderCanUpload.value = !!folder.canUpload
    page.value = 1
    loadFiles()
    return
  }
  if (viewMode.value !== 'my') return
  currentFolderId.value = folder.id
  breadcrumbs.value.push({ id: folder.id, name: folder.name })
  page.value = 1
  loadFiles()
  if (treeRef.value) treeRef.value.setCurrentKey(folder.id)
}

function backToSharedRoot() {
  currentFolderId.value = null
  sharedFolderBreadcrumbs.value = []
  currentSharedFolderCanUpload.value = false
  page.value = 1
  loadFiles()
}

function triggerUpload() {
  fileInput.value.click()
}

function triggerSharedUpload() {
  sharedFileInput.value.click()
}

function triggerFolderUpload() {
  folderInput.value.click()
}

async function handleFolderSelect(e) {
  const files = Array.from(e.target.files)
  if (!files.length) return
  
  const folderCreatedMap = {}
  let successCount = 0
  let failCount = 0
  const baseParentId = currentFolderId.value || 0
  
  const sortedFiles = files.sort((a, b) => a.webkitRelativePath.localeCompare(b.webkitRelativePath))
  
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
        try {
          const findRes = await request.get(`/folders/find?parentId=${parentId}&name=${encodeURIComponent(folderName)}`)
          if (findRes.code === 200 && findRes.data?.id) {
            parentId = findRes.data.id
            folderCreatedMap[pathKey] = parentId
          } else {
            const res = await request.post('/folders', { name: folderName, parentId })
            if (res.code === 200) {
              parentId = res.data.id || res.data
              folderCreatedMap[pathKey] = parentId
            }
          }
        } catch (err) {
          console.error('创建文件夹失败:', folderName, err)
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
    } catch {
      failCount++
    }
  }
  
  e.target.value = ''
  if (successCount > 0) ElMessage.success(`文件夹上传完成：${successCount} 个文件成功${failCount > 0 ? '，' + failCount + ' 个失败' : ''}`)
  else if (failCount > 0) ElMessage.error('文件夹上传失败')
  
  loadFiles()
  loadFolderTree()
  loadStorageInfo()
}

async function handleFileSelect(e) {
  const files = Array.from(e.target.files)
  if (!files.length) return
  for (const file of files) {
    const fd = new FormData()
    fd.append('file', file)
    if (currentFolderId.value) fd.append('folderId', currentFolderId.value)
    const res = await request.post('/files/upload', fd)
    if (res.code === 200) ElMessage.success(`${file.name} 上传成功`)
    else ElMessage.error(`${file.name} 上传失败: ${res.message}`)
  }
  e.target.value = ''
  loadFiles()
  loadFolderTree()
  loadStorageInfo()
}

async function handleSharedFileSelect(e) {
  const files = Array.from(e.target.files)
  if (!files.length) return
  const folderId = currentFolderId.value
  for (const file of files) {
    const fd = new FormData()
    fd.append('file', file)
    fd.append('folderId', folderId)
    const res = await request.post('/files/upload-to-shared-folder', fd)
    if (res.code === 200) ElMessage.success(`${file.name} 上传成功`)
    else ElMessage.error(`${file.name} 上传失败: ${res.message}`)
  }
  e.target.value = ''
  loadFiles()
}

async function previewFile(file) {
  previewFile_.value = file
  previewUrl.value = ''
  previewVisible.value = true
  const res = await request.get(`/files/${file.id}/preview-url`)
  if (res.code === 200) previewUrl.value = res.data
  else ElMessage.error(res.message)
}

async function downloadFile(file) {
  try {
    const token = localStorage.getItem('token')
    const res = await fetch(`/api/files/${file.id}/download`, { headers: { Authorization: token ? `Bearer ${token}` : '' } })
    if (!res.ok) return ElMessage.error('下载失败')
    const blob = await res.blob()
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = file.fileName || 'download'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
  } catch (e) {
    ElMessage.error('下载失败')
  }
}

function handleFolderCommand(cmd, row) {
  if (cmd === 'favorite') toggleFolderFavorite(row)
  if (cmd === 'move') startMoveFolder(row)
  if (cmd === 'permission') openFolderPermission(row)
  if (cmd === 'copyfolder') doCopySharedFolder(row)
  if (cmd === 'delete') deleteFolder(row)
  if (cmd === 'dismiss') dismissItem(row, true)
}

async function toggleFolderFavorite(row) {
  const res = await request.post(`/files/${row.id}/favorite?targetType=2`)
  if (res.code === 200) {
    ElMessage.success(res.message)
    row.isFavorite = res.data
  }
}

async function doCopySharedFolder(row) {
  try {
    await ElMessageBox.confirm('确定要复制此文件夹到我的文件吗？将创建独立副本。', '复制文件夹', { type: 'info' })
  } catch { return }
  const res = await request.post('/folders/copy-shared', { sourceFolderId: row.id, targetFolderId: 0 })
  if (res.code === 200) {
    ElMessage.success('文件夹已复制到我的文件')
  } else {
    ElMessage.error(res.message || '复制失败')
  }
}

async function handleCommand(cmd, row) {
  if (cmd === 'rename') return startRenameFile(row)
  if (cmd === 'favorite') {
    const res = await request.post(`/files/${row.id}/favorite`)
    if (res.code === 200) {
      ElMessage.success(res.message)
      row.isFavorite = res.data
    }
    return
  }
  if (cmd === 'share') {
    shareTarget.value = row
    shareDialogVisible.value = true
    return
  }
  if (cmd === 'permission') {
    permissionTarget.value = row
    permissionTargetType.value = 1
    permissionDrawerVisible.value = true
    return
  }
  if (cmd === 'version') {
    versionFileId.value = row.id
    versionFileIsOwner.value = !!row.isOwner
    const res = await request.get(`/files/${row.id}/versions`)
    if (res.code === 200) {
      versions.value = res.data
      versionVisible.value = true
    }
    return
  }
  if (cmd === 'tags') {
    openTagDialog(row)
    return
  }
  if (cmd === 'move') {
    startMoveFile(row)
    return
  }
  if (cmd === 'savecopy') {
    startSaveCopy(row)
    return
  }
  if (cmd === 'dismiss') {
    dismissItem(row, false)
    return
  }
  if (cmd === 'delete') {
    await ElMessageBox.confirm(`确定将 "${row.fileName}" 移至回收站？`, '提示', { type: 'warning' })
    const res = await request.delete(`/files/${row.id}`)
    if (res.code === 200) {
      ElMessage.success('已移至回收站')
      loadFiles()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  }
}

// ====== 从共享列表移除 ======
async function dismissItem(row, isFolder) {
  const label = isFolder ? row.name : row.fileName
  await ElMessageBox.confirm(`确定将 "${label}" 从共享列表中移除？\n（仅隐藏显示，不影响原文件，原拥有者不受影响）`, '提示', { type: 'warning' })
  const res = await request.post('/files/shared/dismiss', {
    targetType: isFolder ? 2 : 1,
    targetId: row.id
  })
  if (res.code === 200) {
    ElMessage.success('已从共享列表移除')
    loadFiles()
  } else {
    ElMessage.error(res.message || '操作失败')
  }
}

async function batchDismiss() {
  const items = selectedRows.value.map(r => ({
    targetType: r.isFolder ? 2 : 1,
    targetId: r.id
  }))
  if (items.length === 0) return ElMessage.warning('请选择要移除的项目')
  await ElMessageBox.confirm(`确定将选中的 ${items.length} 项从共享列表中移除？`, '提示', { type: 'warning' })
  const res = await request.post('/files/shared/batch-dismiss', { items })
  if (res.code === 200) {
    ElMessage.success('已从共享列表移除')
    loadFiles()
  } else {
    ElMessage.error(res.message || '操作失败')
  }
}

// Save shared file copy to my files
async function startSaveCopy(file) {
  moveSourceId.value = file.id
  moveSourceIsFolder.value = false
  moveBatchIds.value = []
  moveDialogTitle.value = `保存 "${file.fileName}" 到我的文件`
  moveTargetId.value = null
  moveTargetName.value = ''
  await loadMoveFolderTree()
  moveDialogVisible.value = true
}

function startRenameFile(file) {
  renameTargetId.value = file.id
  renameNewName.value = file.fileName
  renameIsFolder.value = false
  renameDialogVisible.value = true
}

function startRenameFolder(folder) {
  renameTargetId.value = folder.id
  renameNewName.value = folder.name
  renameIsFolder.value = true
  renameDialogVisible.value = true
}

async function confirmRename() {
  if (!renameNewName.value.trim()) return ElMessage.warning('名称不能为空')
  const res = renameIsFolder.value
    ? await request.put(`/folders/${renameTargetId.value}/rename`, { name: renameNewName.value.trim() })
    : await request.put(`/files/${renameTargetId.value}/rename`, { fileName: renameNewName.value.trim() })
  if (res.code === 200) {
    ElMessage.success('重命名成功')
    renameDialogVisible.value = false
    if (renameIsFolder.value) loadFolderTree()
    loadFiles()
  } else {
    ElMessage.error(res.message || '重命名失败')
  }
}

async function deleteFolder(folder) {
  await ElMessageBox.confirm(`确定将文件夹 "${folder.name}" 移至回收站？`, '提示', { type: 'warning' })
  const res = await request.delete(`/folders/${folder.id}`)
  if (res.code === 200) {
    ElMessage.success('文件夹已移至回收站')
    loadFolderTree()
    loadFiles()
  } else {
    ElMessage.error(res.message || '删除失败')
  }
}

async function rollbackVersion(ver) {
  await ElMessageBox.confirm(`确定回滚至版本 v${ver.version}？`, '提示', { type: 'warning' })
  const res = await request.post(`/files/${versionFileId.value}/rollback/${ver.version}`)
  if (res.code === 200) {
    ElMessage.success('回滚成功')
    versionVisible.value = false
    loadFiles()
  }
}

async function restoreItem(row) {
  const url = row.isFolder ? `/folders/${row.id}/restore` : `/files/${row.id}/restore`
  const res = await request.post(url)
  if (res.code === 200) {
    ElMessage.success(row.isFolder ? '文件夹已恢复' : '文件已恢复')
    loadFolderTree()
    loadFiles()
  } else {
    ElMessage.error(res.message || '恢复失败')
  }
}

async function permanentDeleteItem(row) {
  const label = row.isFolder ? row.name : row.fileName
  await ElMessageBox.confirm(`确定彻底删除 "${label}"？此操作不可恢复！`, '警告', { type: 'warning' })
  const url = row.isFolder ? `/folders/${row.id}/permanent` : `/files/${row.id}/permanent`
  const res = await request.delete(url)
  if (res.code === 200) {
    ElMessage.success('已彻底删除')
    loadFolderTree()
    loadFiles()
  } else {
    ElMessage.error(res.message || '删除失败')
  }
}

function openFolderPermission(folder) {
  permissionTarget.value = { id: folder.id, fileName: folder.name }
  permissionTargetType.value = 2
  permissionDrawerVisible.value = true
}

async function syncMyFiles() {
  syncing.value = true
  try {
    const res = await request.post('/minio-sync/sync-my-files')
    if (res.code === 200) {
      const d = res.data
      ElMessage.success(`同步完成：成功 ${d.successCount} 个，跳过 ${d.skipCount} 个，失败 ${d.failCount} 个`)
      loadFolderTree()
      loadFiles()
    } else {
      ElMessage.error(res.message || '同步失败')
    }
  } catch (e) {
    ElMessage.error('同步失败')
  } finally {
    syncing.value = false
  }
}

function showCreateFolder(parentId) {
  createFolderParentId.value = parentId || 0
  newFolderName.value = ''
  createFolderVisible.value = true
}

async function confirmCreateFolder() {
  if (!newFolderName.value.trim()) return ElMessage.warning('请输入文件夹名称')
  const res = await request.post('/folders', { name: newFolderName.value.trim(), parentId: createFolderParentId.value })
  if (res.code === 200) {
    ElMessage.success('创建成功')
    createFolderVisible.value = false
    await loadFolderTree()
    loadFiles()
  } else {
    ElMessage.error(res.message || '创建失败')
  }
}

// ====== 移动文件夹 ======
async function startMoveFolder(folder) {
  moveSourceId.value = folder.id
  moveSourceIsFolder.value = true
  moveBatchIds.value = []
  moveDialogTitle.value = `移动文件夹 "${folder.name}"`
  moveTargetId.value = null
  moveTargetName.value = ''
  await loadMoveFolderTree()
  moveDialogVisible.value = true
}

async function startMoveFile(file) {
  moveSourceId.value = file.id
  moveSourceIsFolder.value = false
  moveBatchIds.value = []
  moveDialogTitle.value = `移动文件 "${file.fileName}"`
  moveTargetId.value = null
  moveTargetName.value = ''
  await loadMoveFolderTree()
  moveDialogVisible.value = true
}

async function batchMoveDialog() {
  const fileRows = selectedRows.value.filter(r => !r.isFolder)
  if (fileRows.length === 0) return ElMessage.warning('请选择要操作的文件')
  moveBatchIds.value = fileRows.map(r => r.id)
  moveSourceId.value = null
  moveSourceIsFolder.value = false
  moveDialogTitle.value = viewMode.value === 'shared' ? `批量保存 ${fileRows.length} 个文件到我的文件` : `批量移动 ${fileRows.length} 个文件`
  moveTargetId.value = null
  moveTargetName.value = ''
  await loadMoveFolderTree()
  moveDialogVisible.value = true
}

async function loadMoveFolderTree() {
  const res = await request.get('/folders/tree?parentId=0')
  if (res.code === 200) moveFolderTree.value = res.data
}

function onMoveTargetClick(data) {
  moveTargetId.value = data.id
  moveTargetName.value = data.name
}

async function confirmMove() {
  if (moveTargetId.value === null) return ElMessage.warning('请选择目标文件夹')

  if (moveBatchIds.value.length > 0) {
    const res = await request.post('/files/batch/move', { ids: moveBatchIds.value, targetFolderId: moveTargetId.value })
    if (res.code === 200) {
      ElMessage.success(res.message || '操作完成')
      moveDialogVisible.value = false
      loadFiles()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
    return
  }

  if (moveSourceIsFolder.value) {
    const res = await request.put(`/folders/${moveSourceId.value}/move`, { parentId: moveTargetId.value })
    if (res.code === 200) {
      ElMessage.success('文件夹已移动')
      moveDialogVisible.value = false
      await loadFolderTree()
      loadFiles()
    } else {
      ElMessage.error(res.message || '移动失败')
    }
    return
  }

  const res = await request.post('/files/batch/move', { ids: [moveSourceId.value], targetFolderId: moveTargetId.value })
  if (res.code === 200) {
    ElMessage.success('操作完成')
    moveDialogVisible.value = false
    loadFiles()
  } else {
    ElMessage.error(res.message || '操作失败')
  }
}

// ====== 批量操作 ======
async function batchDelete() {
  const ownedFileRows = selectedRows.value.filter(r => !r.isFolder && r.isOwner)
  if (ownedFileRows.length === 0) return ElMessage.warning('没有可删除的文件（只能删除自己的文件）')
  await ElMessageBox.confirm(`确定将选中的 ${ownedFileRows.length} 个文件移至回收站？`, '提示', { type: 'warning' })
  const res = await request.post('/files/batch/delete', { ids: ownedFileRows.map(r => r.id) })
  if (res.code === 200) {
    ElMessage.success(res.message || '批量删除完成')
    loadFiles()
  } else {
    ElMessage.error(res.message || '批量删除失败')
  }
}

async function batchPermanentDelete() {
  const fileRows = selectedRows.value.filter(r => !r.isFolder)
  if (fileRows.length === 0) return ElMessage.warning('请选择要删除的文件')
  await ElMessageBox.confirm(`确定彻底删除选中的 ${fileRows.length} 个文件？此操作不可恢复！`, '警告', { type: 'warning' })
  const res = await request.post('/files/batch/permanent-delete', { ids: fileRows.map(r => r.id) })
  if (res.code === 200) {
    ElMessage.success(res.message || '批量彻底删除完成')
    loadFiles()
    loadStorageInfo()
  } else {
    ElMessage.error(res.message || '批量删除失败')
  }
}

async function batchDownload() {
  const fileRows = selectedRows.value.filter(r => !r.isFolder)
  if (fileRows.length === 0) return ElMessage.warning('请选择要下载的文件')
  try {
    const token = localStorage.getItem('token')
    const res = await fetch('/api/files/batch/download', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: token ? `Bearer ${token}` : '' },
      body: JSON.stringify({ ids: fileRows.map(r => r.id) })
    })
    if (!res.ok) return ElMessage.error('批量下载失败')
    const blob = await res.blob()
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = '批量下载.zip'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
  } catch (e) {
    ElMessage.error('批量下载失败')
  }
}

// ====== 标签 ======
function parseTagIds(tagIds) {
  if (!tagIds) return []
  return tagIds.split(',').map(Number).filter(n => n > 0)
}

function getTagName(tagId) {
  const tag = allTags.value.find(t => t.id === tagId)
  return tag ? tag.name : ''
}

function getTagColor(tagId) {
  const tag = allTags.value.find(t => t.id === tagId)
  return tag?.color || '#409eff'
}

function openTagDialog(row) {
  tagFileId.value = row.id
  selectedTagIds.value = parseTagIds(row.tagIds)
  tagDialogVisible.value = true
}

function toggleTag(tagId) {
  const idx = selectedTagIds.value.indexOf(tagId)
  if (idx >= 0) selectedTagIds.value.splice(idx, 1)
  else selectedTagIds.value.push(tagId)
}

async function createTag() {
  if (!newTagName.value.trim()) return ElMessage.warning('请输入标签名')
  const res = await request.post('/tags', { name: newTagName.value.trim(), color: newTagColor.value })
  if (res.code === 200) {
    allTags.value.push(res.data)
    newTagName.value = ''
    ElMessage.success('标签创建成功')
  } else {
    ElMessage.error(res.message || '创建失败')
  }
}

async function saveFileTags() {
  const tagIdsStr = selectedTagIds.value.join(',')
  const res = await request.put(`/files/${tagFileId.value}/tags`, { tagIds: tagIdsStr })
  if (res.code === 200) {
    ElMessage.success('标签已更新')
    tagDialogVisible.value = false
    loadFiles()
  } else {
    ElMessage.error(res.message || '保存失败')
  }
}


let startX = 0
let startWidth = 0
function startResize(e) {
  startX = e.clientX
  startWidth = sidebarWidth.value
  document.addEventListener('mousemove', onResize)
  document.addEventListener('mouseup', stopResize)
}
function onResize(e) {
  sidebarWidth.value = Math.max(160, Math.min(400, startWidth + (e.clientX - startX)))
}
function stopResize() {
  document.removeEventListener('mousemove', onResize)
  document.removeEventListener('mouseup', stopResize)
}
</script>

<style lang="scss" scoped>
.action-btns {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: nowrap;
}
.file-manager {
  display: flex;
  height: calc(100vh - 120px);
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}
.sidebar {
  background: #fafafa;
  border-right: 1px solid #e8e8e8;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  flex-shrink: 0;
  .sidebar-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 14px 16px;
    border-bottom: 1px solid #e8e8e8;
    font-weight: 600;
    font-size: 14px;
    color: #333;
    .add-btn {
      cursor: pointer;
      color: #409eff;
      font-size: 18px;
      &:hover { color: #337ecc; }
    }
  }
  .el-tree {
    flex: 1;
    overflow-y: auto;
    padding: 8px 0;
    background: transparent;
  }
  .folder-node {
    display: flex;
    align-items: center;
    gap: 6px;
    flex: 1;
    font-size: 13px;
    overflow: hidden;
    .node-label { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .node-actions { display: none; color: #409eff; gap: 2px; }
    &:hover .node-actions { display: flex; }
  }
  .storage-info {
    padding: 12px 16px;
    border-top: 1px solid #e8e8e8;
    .storage-label { font-size: 12px; color: #999; margin-bottom: 6px; }
    .storage-text { font-size: 11px; color: #666; margin-top: 4px; text-align: right; }
  }
}
.resize-bar {
  width: 4px;
  background: transparent;
  cursor: col-resize;
  flex-shrink: 0;
  &:hover { background: #e0e0e0; }
}
.main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  .toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 16px;
    border-bottom: 1px solid #e8e8e8;
    flex-shrink: 0;
    .toolbar-left {
      display: flex;
      align-items: center;
      .page-title { font-size: 16px; font-weight: 600; color: #333; }
      .breadcrumb-link { cursor: pointer; &:hover { color: #409eff; } }
    }
    .toolbar-right { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
  }
  .batch-bar {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 8px 16px;
    background: #ecf5ff;
    border-bottom: 1px solid #d9ecff;
    font-size: 13px;
    color: #409eff;
  }
  .file-list {
    flex: 1;
    overflow-y: auto;
    padding: 0;
    .file-name-cell {
      display: flex;
      align-items: center;
      gap: 8px;
      cursor: pointer;
      .file-icon { width: 24px; height: 24px; flex-shrink: 0; }
      .name-text { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
      &:hover .name-text { color: #409eff; }
    }
    .pagination {
      padding: 16px;
      display: flex;
      justify-content: flex-end;
    }
  }
}
.preview-container {
  min-height: 400px;
  display: flex;
  align-items: center;
  justify-content: center;
  .preview-loading {
    display: flex;
    align-items: center;
    gap: 8px;
    color: #999;
    font-size: 16px;
  }
}
.adv-filter {
  .adv-row {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 12px;
    span { width: 70px; font-size: 13px; color: #666; flex-shrink: 0; }
    .el-input, .el-date-picker { flex: 1; }
  }
}
.tag-manager {
  .tag-section-title {
    font-size: 13px;
    color: #666;
    margin-bottom: 10px;
    font-weight: 500;
  }
  .tag-list {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    min-height: 40px;
    .tag-empty { color: #999; font-size: 13px; }
    .tag-item {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      .tag-dot { width: 10px; height: 10px; border-radius: 2px; flex-shrink: 0; }
      .tag-count { font-size: 11px; color: #999; }
    }
  }
  .tag-create {
    display: flex;
    align-items: center;
    gap: 8px;
  }
}
</style>
