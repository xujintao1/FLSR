import { ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/utils/store'
import request from '@/utils/request'

export function useFileManager() {
  const userStore = useUserStore()
  const currentUserId = computed(() => userStore.user?.id)

  // ====== 通用状态 ======
  const loading = ref(false)
  const fileList = ref([])
  const folderList = ref([])
  const page = ref(1)
  const pageSize = ref(20)
  const total = ref(0)
  const searchKeyword = ref('')
  const filterExt = ref('')
  const filterUploaderName = ref('')
  const filterStartDate = ref('')
  const filterEndDate = ref('')
  const filterTagId = ref(null)
  const selectedRows = ref([])
  const allTags = ref([])

  // ====== 预览 ======
  const previewVisible = ref(false)
  const previewUrl = ref('')
  const previewFile_ = ref(null)
  const previewType = ref('') // image | pdf | office | video | audio | text | unsupported

  // ====== 重命名 ======
  const renameDialogVisible = ref(false)
  const renameNewName = ref('')
  const renameTargetId = ref(null)
  const renameIsFolder = ref(false)

  // ====== 移动 ======
  const moveDialogVisible = ref(false)
  const moveDialogTitle = ref('移动')
  const moveFolderTree = ref([])
  const moveTargetId = ref(null)
  const moveTargetName = ref('')
  const moveSourceId = ref(null)
  const moveSourceIsFolder = ref(false)
  const moveBatchIds = ref([])

  // ====== 标签 ======
  const tagDialogVisible = ref(false)
  const selectedTagIds = ref([])
  const tagFileId = ref(null)
  const newTagName = ref('')
  const newTagColor = ref('#409eff')

  // ====== 版本 ======
  const versionVisible = ref(false)
  const versions = ref([])
  const versionFileId = ref(null)
  const versionFileIsOwner = ref(false)

  // ====== 权限/分享 ======
  const permissionDrawerVisible = ref(false)
  const permissionTarget = ref(null)
  const permissionTargetType = ref(1)
  const shareDialogVisible = ref(false)
  const shareTarget = ref(null)

  // ====== 新建文件夹 ======
  const createFolderVisible = ref(false)
  const newFolderName = ref('')
  const createFolderParentId = ref(0)

  const hasAdvancedFilter = computed(() => !!(filterUploaderName.value || filterStartDate.value || filterEndDate.value))

  function clearAdvancedFilter() {
    filterUploaderName.value = ''
    filterStartDate.value = ''
    filterEndDate.value = ''
  }

  function resetFilters() {
    page.value = 1
    searchKeyword.value = ''
    filterExt.value = ''
    filterTagId.value = null
    clearAdvancedFilter()
  }

  async function loadAllTags() {
    try {
      const res = await request.get('/tags')
      if (res.code === 200) allTags.value = res.data
    } catch (e) { /* ignore */ }
  }

  function onSelectionChange(rows) {
    selectedRows.value = rows
  }

  // ====== 文件图标 ======
  const _iconSvg = (color, label) => `data:image/svg+xml,${encodeURIComponent(`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32"><rect x="4" y="2" width="24" height="28" rx="3" fill="${color}"/><text x="16" y="20" text-anchor="middle" font-size="7" font-weight="bold" fill="#fff" font-family="Arial,sans-serif">${label}</text></svg>`)}`
  const _icons = {
    pdf: _iconSvg('#E53935','PDF'), doc: _iconSvg('#1565C0','DOC'), docx: _iconSvg('#1565C0','DOC'),
    xls: _iconSvg('#2E7D32','XLS'), xlsx: _iconSvg('#2E7D32','XLS'),
    ppt: _iconSvg('#D84315','PPT'), pptx: _iconSvg('#D84315','PPT'),
    jpg: _iconSvg('#7B1FA2','IMG'), jpeg: _iconSvg('#7B1FA2','IMG'), png: _iconSvg('#7B1FA2','IMG'), gif: _iconSvg('#7B1FA2','IMG'),
    zip: _iconSvg('#F9A825','ZIP'), rar: _iconSvg('#F9A825','ZIP'), '7z': _iconSvg('#F9A825','ZIP'),
    _default: _iconSvg('#78909C','FILE')
  }
  function getFileIcon(ext) {
    return _icons[ext?.toLowerCase()] || _icons._default
  }

  // ====== 标签工具 ======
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

  // ====== 预览 ======
  function getPreviewType(ext) {
    if (!ext) return 'unsupported'
    const e = ext.toLowerCase()
    if (['jpg','jpeg','png','gif','bmp','webp','svg','ico'].includes(e)) return 'image'
    if (e === 'pdf') return 'pdf'
    if (['xls','xlsx'].includes(e)) return 'excel'
    if (['doc','docx'].includes(e)) return 'docx'
    if (['ppt','pptx'].includes(e)) return 'office'
    if (['mp4','webm','ogg','mov'].includes(e)) return 'video'
    if (['mp3','wav','ogg','flac','aac'].includes(e)) return 'audio'
    if (['txt','md','json','xml','csv','log','yml','yaml','ini','conf','sh','bat','js','ts','java','py','go','html','css','sql'].includes(e)) return 'text'
    return 'unsupported'
  }
  async function previewFile(file) {
    previewFile_.value = file
    previewUrl.value = ''
    previewType.value = getPreviewType(file.fileExt)
    previewVisible.value = true
    const res = await request.get(`/files/${file.id}/preview-url`)
    if (res.code === 200) {
      previewUrl.value = res.data
    } else {
      ElMessage.error(res.message)
    }
  }

  // ====== 下载 ======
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

  // ====== 收藏 ======
  async function toggleFavorite(row, isFolder = false) {
    const targetType = isFolder ? 2 : 1
    const res = await request.post(`/files/${row.id}/favorite?targetType=${targetType}`)
    if (res.code === 200) {
      ElMessage.success(res.message)
      row.isFavorite = res.data
    }
  }

  // ====== 重命名 ======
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
  async function confirmRename(onSuccess) {
    if (!renameNewName.value.trim()) return ElMessage.warning('名称不能为空')
    const res = renameIsFolder.value
      ? await request.put(`/folders/${renameTargetId.value}/rename`, { name: renameNewName.value.trim() })
      : await request.put(`/files/${renameTargetId.value}/rename`, { fileName: renameNewName.value.trim() })
    if (res.code === 200) {
      ElMessage.success('重命名成功')
      renameDialogVisible.value = false
      if (onSuccess) onSuccess()
    } else {
      ElMessage.error(res.message || '重命名失败')
    }
  }

  // ====== 删除文件夹 ======
  async function deleteFolder(folder, onSuccess) {
    await ElMessageBox.confirm(`确定将文件夹 "${folder.name}" 移至回收站？`, '提示', { type: 'warning' })
    const res = await request.delete(`/folders/${folder.id}`)
    if (res.code === 200) {
      ElMessage.success('文件夹已移至回收站')
      if (onSuccess) onSuccess()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  }

  // ====== 删除文件 ======
  async function deleteFile(file, onSuccess) {
    await ElMessageBox.confirm(`确定将 "${file.fileName}" 移至回收站？`, '提示', { type: 'warning' })
    const res = await request.delete(`/files/${file.id}`)
    if (res.code === 200) {
      ElMessage.success('已移至回收站')
      if (onSuccess) onSuccess()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  }

  // ====== 移动 ======
  async function loadMoveFolderTree() {
    const res = await request.get('/folders/tree?parentId=0')
    if (res.code === 200) moveFolderTree.value = res.data
  }
  function onMoveTargetClick(data) {
    moveTargetId.value = data.id
    moveTargetName.value = data.name
  }
  function startMoveFolder(folder) {
    moveSourceId.value = folder.id
    moveSourceIsFolder.value = true
    moveBatchIds.value = []
    moveDialogTitle.value = `移动文件夹 "${folder.name}"`
    moveTargetId.value = null
    moveTargetName.value = ''
    loadMoveFolderTree()
    moveDialogVisible.value = true
  }
  function startMoveFile(file) {
    moveSourceId.value = file.id
    moveSourceIsFolder.value = false
    moveBatchIds.value = []
    moveDialogTitle.value = `移动文件 "${file.fileName}"`
    moveTargetId.value = null
    moveTargetName.value = ''
    loadMoveFolderTree()
    moveDialogVisible.value = true
  }
  function startSaveCopy(file) {
    moveSourceId.value = file.id
    moveSourceIsFolder.value = false
    moveBatchIds.value = []
    moveDialogTitle.value = `保存 "${file.fileName}" 到我的文件`
    moveTargetId.value = null
    moveTargetName.value = ''
    loadMoveFolderTree()
    moveDialogVisible.value = true
  }
  function startBatchMove(rows, title) {
    const fileRows = rows.filter(r => !r.isFolder)
    if (fileRows.length === 0) return ElMessage.warning('请选择要操作的文件')
    moveBatchIds.value = fileRows.map(r => r.id)
    moveSourceId.value = null
    moveSourceIsFolder.value = false
    moveDialogTitle.value = title || `批量移动 ${fileRows.length} 个文件`
    moveTargetId.value = null
    moveTargetName.value = ''
    loadMoveFolderTree()
    moveDialogVisible.value = true
  }
  async function confirmMove(onSuccess) {
    if (moveTargetId.value === null) return ElMessage.warning('请选择目标文件夹')
    if (moveBatchIds.value.length > 0) {
      const res = await request.post('/files/batch/move', { ids: moveBatchIds.value, targetFolderId: moveTargetId.value })
      if (res.code === 200) {
        ElMessage.success(res.message || '操作完成')
        moveDialogVisible.value = false
        if (onSuccess) onSuccess()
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
        if (onSuccess) onSuccess()
      } else {
        ElMessage.error(res.message || '移动失败')
      }
      return
    }
    const res = await request.post('/files/batch/move', { ids: [moveSourceId.value], targetFolderId: moveTargetId.value })
    if (res.code === 200) {
      ElMessage.success('操作完成')
      moveDialogVisible.value = false
      if (onSuccess) onSuccess()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  }

  // ====== 版本 ======
  async function showVersions(file) {
    versionFileId.value = file.id
    versionFileIsOwner.value = !!file.isOwner
    const res = await request.get(`/files/${file.id}/versions`)
    if (res.code === 200) {
      versions.value = res.data
      versionVisible.value = true
    }
  }
  async function rollbackVersion(ver, onSuccess) {
    await ElMessageBox.confirm(`确定回滚至版本 v${ver.version}？`, '提示', { type: 'warning' })
    const res = await request.post(`/files/${versionFileId.value}/rollback/${ver.version}`)
    if (res.code === 200) {
      ElMessage.success('回滚成功')
      versionVisible.value = false
      if (onSuccess) onSuccess()
    }
  }

  // ====== 标签 ======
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
  async function saveFileTags(onSuccess) {
    const tagIdsStr = selectedTagIds.value.join(',')
    const res = await request.put(`/files/${tagFileId.value}/tags`, { tagIds: tagIdsStr })
    if (res.code === 200) {
      ElMessage.success('标签已更新')
      tagDialogVisible.value = false
      if (onSuccess) onSuccess()
    } else {
      ElMessage.error(res.message || '保存失败')
    }
  }

  // ====== 权限/分享 ======
  function openPermission(target, type) {
    permissionTarget.value = { id: target.id, fileName: target.isFolder ? target.name : target.fileName }
    permissionTargetType.value = type
    permissionDrawerVisible.value = true
  }
  function openShare(file) {
    shareTarget.value = file
    shareDialogVisible.value = true
  }

  // ====== 新建文件夹 ======
  function showCreateFolder(parentId) {
    createFolderParentId.value = parentId || 0
    newFolderName.value = ''
    createFolderVisible.value = true
  }
  async function confirmCreateFolder(onSuccess) {
    if (!newFolderName.value.trim()) return ElMessage.warning('请输入文件夹名称')
    const res = await request.post('/folders', { name: newFolderName.value.trim(), parentId: createFolderParentId.value })
    if (res.code === 200) {
      ElMessage.success('创建成功')
      createFolderVisible.value = false
      if (onSuccess) onSuccess()
    } else {
      ElMessage.error(res.message || '创建失败')
    }
  }

  // ====== 批量删除 ======
  async function batchDelete(rows, onSuccess) {
    const ownedFileRows = rows.filter(r => !r.isFolder && r.isOwner)
    if (ownedFileRows.length === 0) return ElMessage.warning('没有可删除的文件（只能删除自己的文件）')
    await ElMessageBox.confirm(`确定将选中的 ${ownedFileRows.length} 个文件移至回收站？`, '提示', { type: 'warning' })
    const res = await request.post('/files/batch/delete', { ids: ownedFileRows.map(r => r.id) })
    if (res.code === 200) {
      ElMessage.success(res.message || '批量删除完成')
      if (onSuccess) onSuccess()
    } else {
      ElMessage.error(res.message || '批量删除失败')
    }
  }

  // ====== 批量彻底删除 ======
  async function batchPermanentDelete(rows, onSuccess) {
    const fileRows = rows.filter(r => !r.isFolder)
    if (fileRows.length === 0) return ElMessage.warning('请选择要删除的文件')
    await ElMessageBox.confirm(`确定彻底删除选中的 ${fileRows.length} 个文件？此操作不可恢复！`, '警告', { type: 'warning' })
    const res = await request.post('/files/batch/permanent-delete', { ids: fileRows.map(r => r.id) })
    if (res.code === 200) {
      ElMessage.success(res.message || '批量彻底删除完成')
      if (onSuccess) onSuccess()
    } else {
      ElMessage.error(res.message || '批量删除失败')
    }
  }

  // ====== 批量下载 ======
  async function batchDownload(rows) {
    const fileRows = rows.filter(r => !r.isFolder)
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

  // ====== 回收站操作 ======
  async function restoreItem(row, onSuccess) {
    const url = row.isFolder ? `/folders/${row.id}/restore` : `/files/${row.id}/restore`
    const res = await request.post(url)
    if (res.code === 200) {
      ElMessage.success(row.isFolder ? '文件夹已恢复' : '文件已恢复')
      if (onSuccess) onSuccess()
    } else {
      ElMessage.error(res.message || '恢复失败')
    }
  }
  async function permanentDeleteItem(row, onSuccess) {
    const label = row.isFolder ? row.name : row.fileName
    await ElMessageBox.confirm(`确定彻底删除 "${label}"？此操作不可恢复！`, '警告', { type: 'warning' })
    const url = row.isFolder ? `/folders/${row.id}/permanent` : `/files/${row.id}/permanent`
    const res = await request.delete(url)
    if (res.code === 200) {
      ElMessage.success('已彻底删除')
      if (onSuccess) onSuccess()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  }

  // ====== 共享列表移除 ======
  async function dismissItem(row, isFolder, onSuccess) {
    const label = isFolder ? row.name : row.fileName
    await ElMessageBox.confirm(`确定将 "${label}" 从共享列表中移除？\n（仅隐藏显示，不影响原文件）`, '提示', { type: 'warning' })
    const res = await request.post('/files/shared/dismiss', { targetType: isFolder ? 2 : 1, targetId: row.id })
    if (res.code === 200) {
      ElMessage.success('已从共享列表移除')
      if (onSuccess) onSuccess()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  }
  async function batchDismiss(rows, onSuccess) {
    const items = rows.map(r => ({ targetType: r.isFolder ? 2 : 1, targetId: r.id }))
    if (items.length === 0) return ElMessage.warning('请选择要移除的项目')
    await ElMessageBox.confirm(`确定将选中的 ${items.length} 项从共享列表中移除？`, '提示', { type: 'warning' })
    const res = await request.post('/files/shared/batch-dismiss', { items })
    if (res.code === 200) {
      ElMessage.success('已从共享列表移除')
      if (onSuccess) onSuccess()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  }

  // ====== 复制共享文件夹到我的文件 ======
  async function copySharedFolder(folder, targetFolderId, onSuccess) {
    const res = await request.post('/folders/copy-shared', { sourceFolderId: folder.id, targetFolderId: targetFolderId || 0 })
    if (res.code === 200) {
      ElMessage.success('文件夹已复制到我的文件')
      if (onSuccess) onSuccess()
    } else {
      ElMessage.error(res.message || '复制失败')
    }
  }

  return {
    // state
    currentUserId, loading, fileList, folderList, page, pageSize, total,
    searchKeyword, filterExt, filterUploaderName, filterStartDate, filterEndDate,
    filterTagId, selectedRows, allTags, hasAdvancedFilter,
    // preview
    previewVisible, previewUrl, previewFile_, previewType,
    // rename
    renameDialogVisible, renameNewName, renameTargetId, renameIsFolder,
    // move
    moveDialogVisible, moveDialogTitle, moveFolderTree, moveTargetId, moveTargetName,
    moveSourceId, moveSourceIsFolder, moveBatchIds,
    // tags
    tagDialogVisible, selectedTagIds, tagFileId, newTagName, newTagColor,
    // version
    versionVisible, versions, versionFileId, versionFileIsOwner,
    // permission/share
    permissionDrawerVisible, permissionTarget, permissionTargetType,
    shareDialogVisible, shareTarget,
    // create folder
    createFolderVisible, newFolderName, createFolderParentId,
    // methods
    clearAdvancedFilter, resetFilters, loadAllTags, onSelectionChange,
    getFileIcon, parseTagIds, getTagName, getTagColor,
    previewFile, downloadFile, toggleFavorite,
    startRenameFile, startRenameFolder, confirmRename,
    deleteFolder, deleteFile,
    loadMoveFolderTree, onMoveTargetClick, startMoveFolder, startMoveFile,
    startSaveCopy, startBatchMove, confirmMove,
    showVersions, rollbackVersion,
    openTagDialog, toggleTag, createTag, saveFileTags,
    openPermission, openShare,
    showCreateFolder, confirmCreateFolder,
    batchDelete, batchPermanentDelete, batchDownload,
    restoreItem, permanentDeleteItem,
    dismissItem, batchDismiss, copySharedFolder
  }
}
