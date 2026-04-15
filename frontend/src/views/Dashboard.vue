<template>
  <div class="dashboard">
    <!-- 顶部欢迎区 -->
    <div class="welcome-section">
      <div class="welcome-left">
        <el-avatar :size="52" :src="userAvatar" class="welcome-avatar">
          <el-icon :size="24"><User /></el-icon>
        </el-avatar>
        <div class="welcome-text">
          <h2 class="welcome-title">{{ greeting }}，{{ userName }}</h2>
          <p class="welcome-desc">{{ welcomeDesc }}</p>
        </div>
      </div>
      <div class="welcome-right">
        <div class="welcome-date">
          <span class="date-day">{{ todayDate }}</span>
          <span class="date-weekday">{{ weekday }}</span>
        </div>
      </div>
    </div>

    <!-- 统计卡片 -->
    <div class="stat-grid">
      <div v-for="item in statCards" :key="item.key" class="stat-card" @click="item.path && $router.push(item.path)">
        <div class="stat-card-icon" :style="{ background: item.bg }">
          <el-icon :size="22"><component :is="item.icon" /></el-icon>
        </div>
        <div class="stat-card-body">
          <div class="stat-card-value">{{ item.value }}</div>
          <div class="stat-card-label">{{ item.label }}</div>
        </div>
      </div>
    </div>

    <!-- 快捷操作 -->
    <div class="action-bar">
      <div v-for="item in quickActions" :key="item.path" class="action-item" @click="$router.push(item.path)">
        <div class="action-icon" :style="{ color: item.color, background: item.bg }">
          <el-icon :size="18"><component :is="item.icon" /></el-icon>
        </div>
        <span class="action-label">{{ item.title }}</span>
      </div>
    </div>

    <div class="main-grid">
      <!-- 左侧：最近文件 -->
      <div class="main-left">
        <div class="panel">
          <div class="panel-header">
            <span class="panel-title">最近文件</span>
            <el-button type="primary" link size="small" @click="$router.push('/files/my')">查看全部</el-button>
          </div>
          <div class="panel-body">
            <div v-if="loading" class="panel-loading">
              <el-icon class="is-loading" :size="20"><Loading /></el-icon>
              <span>加载中...</span>
            </div>
            <div v-else-if="recentFiles.length === 0" class="panel-empty">
              <el-icon :size="36" color="#d9d9d9"><Document /></el-icon>
              <p>暂无最近文件</p>
              <el-button size="small" type="primary" @click="$router.push('/files/my')">去上传</el-button>
            </div>
            <div v-else class="file-list">
              <div v-for="(file, idx) in recentFiles" :key="file.id" class="file-row" :style="{ animationDelay: idx * 30 + 'ms' }" @click="goFile(file)">
                <div class="file-icon-wrap" :style="{ background: extBg(file.fileExt) }">
                  <span class="file-icon-text">{{ (file.fileExt || '?').toUpperCase().slice(0, 4) }}</span>
                </div>
                <div class="file-info">
                  <div class="file-name">{{ file.fileName }}</div>
                  <div class="file-meta">{{ file.fileSizeStr }} · {{ formatTime(file.createdAt) }}</div>
                </div>
                <el-button size="small" link class="file-action" @click.stop="downloadFile(file)">
                  <el-icon><Download /></el-icon>
                </el-button>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧 -->
      <div class="main-right">
        <!-- 存储概况 -->
        <div class="panel">
          <div class="panel-header"><span class="panel-title">存储概况</span></div>
          <div class="panel-body storage-panel">
            <div class="storage-visual">
              <div class="storage-ring">
                <svg viewBox="0 0 100 100">
                  <circle cx="50" cy="50" r="42" fill="none" stroke="#f0f0f0" stroke-width="8" />
                  <circle cx="50" cy="50" r="42" fill="none" stroke="#1890ff" stroke-width="8"
                    stroke-linecap="round" :stroke-dasharray="ringDash" stroke-dashoffset="0"
                    transform="rotate(-90 50 50)" style="transition:stroke-dasharray 0.8s ease" />
                </svg>
                <div class="storage-ring-text">
                  <div class="ring-value">{{ stats.usedSizeStr }}</div>
                  <div class="ring-label">已使用</div>
                </div>
              </div>
            </div>
            <div class="type-dist">
              <div v-for="(t, idx) in typeDist" :key="t.label" class="type-row">
                <span class="type-dot" :style="{ background: typeColors[idx % typeColors.length] }"></span>
                <span class="type-label">{{ t.label }}</span>
                <span class="type-count">{{ t.count }} 个</span>
                <span class="type-size">{{ t.sizeStr }}</span>
              </div>
              <div v-if="typeDist.length === 0" class="type-empty">暂无文件数据</div>
            </div>
          </div>
        </div>

        <!-- 我的收藏 -->
        <div class="panel">
          <div class="panel-header">
            <span class="panel-title">我的收藏</span>
            <el-button type="primary" link size="small" @click="$router.push('/files/favorites')">全部</el-button>
          </div>
          <div class="panel-body">
            <div v-if="favorites.length === 0" class="panel-empty compact">
              <el-icon :size="28" color="#d9d9d9"><Star /></el-icon>
              <p>暂无收藏</p>
            </div>
            <div v-else class="fav-list">
              <div v-for="f in favorites.slice(0, 5)" :key="f.id" class="fav-row" @click="goFile(f)">
                <div class="fav-icon" :style="{ background: extBg(f.fileExt) }">
                  {{ (f.fileExt || '?').toUpperCase().slice(0, 3) }}
                </div>
                <span class="fav-name">{{ f.fileName }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/utils/store'
import request from '@/utils/request'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)

const OA_URL = 'https://oa.ahzhongheng.com'
const userName = computed(() => userStore.user?.realName || userStore.user?.username || '用户')

// OA系统头像（实时从OA获取）
const oaAvatar = ref('')
const userAvatar = computed(() => {
  // 优先使用从OA实时获取的头像
  if (oaAvatar.value) {
    return oaAvatar.value.startsWith('http') ? oaAvatar.value : OA_URL + oaAvatar.value
  }
  // 回退到登录时保存的头像
  const avatar = userStore.user?.avatar
  if (!avatar) return ''
  return avatar.startsWith('http') ? avatar : OA_URL + avatar
})

// 从OA系统获取最新用户信息
const fetchOaUserInfo = async () => {
  try {
    const cookies = document.cookie.split(';').map(c => c.trim())
    const ssoTokenCookie = cookies.find(c => c.startsWith('sso_token='))
    if (!ssoTokenCookie) return
    const ssoToken = ssoTokenCookie.split('=')[1]
    const response = await fetch('/api/sso/oa-user-info?token=' + encodeURIComponent(ssoToken))
    if (response.ok) {
      const result = await response.json()
      if (result.code === 200 && result.data?.valid && result.data?.avatar) {
        oaAvatar.value = result.data.avatar
      }
    }
  } catch (e) { console.log('获取OA用户信息失败', e) }
}
const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '夜深了'
  if (h < 9) return '早上好'
  if (h < 12) return '上午好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})
const welcomeDesc = computed(() => {
  const total = stats.value.totalFiles || 0
  if (total === 0) return '开始上传你的第一个文件吧'
  return `你已管理 ${total} 个文件，占用 ${stats.value.usedSizeStr || '0 B'} 存储空间`
})
const todayDate = computed(() => {
  const d = new Date()
  return `${d.getMonth() + 1}月${d.getDate()}日`
})
const weekday = computed(() => ['周日','周一','周二','周三','周四','周五','周六'][new Date().getDay()])

const stats = ref({
  totalFiles: 0, totalFolders: 0, sharedFiles: 0, totalDownloads: 0,
  favoriteCount: 0, trashCount: 0,
  usedSizeStr: '0 B', totalSizeStr: '∞', usedBytes: 0, totalBytes: 0,
  typeDist: []
})
const recentFiles = ref([])
const favorites = ref([])
const typeDist = computed(() => stats.value.typeDist || [])

const typeColors = ['#1890ff', '#52c41a', '#faad14', '#ff4d4f', '#36cfc9', '#9254de']

const ringDash = computed(() => {
  const circumference = 2 * Math.PI * 42
  const totalFiles = stats.value.totalFiles || 0
  const pct = totalFiles > 0 ? Math.min(1, (stats.value.usedBytes || 0) / Math.max(stats.value.usedBytes || 1, 1)) : 0
  const filled = pct > 0 ? Math.max(circumference * 0.05, circumference * pct) : 0
  return `${filled} ${circumference}`
})

const statCards = computed(() => [
  { key: 'files', label: '我的文件', value: stats.value.totalFiles, icon: 'Document', bg: '#e6f7ff', path: '/files/my' },
  { key: 'folders', label: '文件夹', value: stats.value.totalFolders, icon: 'FolderOpened', bg: '#f6ffed', path: '/files/my' },
  { key: 'shares', label: '我的分享', value: stats.value.sharedFiles, icon: 'Share', bg: '#fff7e6', path: null },
  { key: 'downloads', label: '被下载', value: stats.value.totalDownloads, icon: 'Download', bg: '#fff1f0', path: null },
  { key: 'favorites', label: '收藏', value: stats.value.favoriteCount, icon: 'Star', bg: '#f9f0ff', path: '/files/favorites' },
  { key: 'trash', label: '回收站', value: stats.value.trashCount, icon: 'Delete', bg: '#f5f5f5', path: '/files/trash' },
])

const quickActions = [
  { title: '我的文件', path: '/files/my', icon: 'Folder', color: '#1890ff', bg: '#e6f7ff' },
  { title: '共享给我', path: '/files/shared', icon: 'Share', color: '#fa8c16', bg: '#fff7e6' },
  { title: '部门文件', path: '/files/dept', icon: 'OfficeBuilding', color: '#52c41a', bg: '#f6ffed' },
  { title: '公司文件', path: '/files/company', icon: 'Files', color: '#1890ff', bg: '#e6f7ff' },
  { title: '最近访问', path: '/files/recent', icon: 'Clock', color: '#faad14', bg: '#fffbe6' },
  { title: '回收站', path: '/files/trash', icon: 'Delete', color: '#ff4d4f', bg: '#fff1f0' },
]

onMounted(async () => {
  loading.value = true
  // 获取OA头像
  fetchOaUserInfo()
  const [statsRes, recentRes, favRes] = await Promise.allSettled([
    request.get('/stats/dashboard'),
    request.get('/files/recent?limit=8'),
    request.get('/files/favorites'),
  ])
  if (statsRes.status === 'fulfilled' && statsRes.value.code === 200) Object.assign(stats.value, statsRes.value.data)
  if (recentRes.status === 'fulfilled' && recentRes.value.code === 200) recentFiles.value = recentRes.value.data
  if (favRes.status === 'fulfilled' && favRes.value.code === 200) favorites.value = favRes.value.data
  loading.value = false
})

function goFile(file) { router.push({ path: '/files/my', query: { fileId: file.id } }) }
function downloadFile(file) {
  const token = localStorage.getItem('token')
  fetch(`/api/files/${file.id}/download`, { headers: { Authorization: token ? `Bearer ${token}` : '' } })
    .then(r => r.blob()).then(b => {
      const a = document.createElement('a'); a.href = URL.createObjectURL(b); a.download = file.fileName; a.click(); URL.revokeObjectURL(a.href)
    })
}
function extBg(ext) {
  const m = { pdf: '#fff1f0', doc: '#e6f7ff', docx: '#e6f7ff', xls: '#f6ffed', xlsx: '#f6ffed', ppt: '#fff7e6', pptx: '#fff7e6',
    jpg: '#f9f0ff', jpeg: '#f9f0ff', png: '#f9f0ff', gif: '#f9f0ff', zip: '#f5f5f5', rar: '#f5f5f5' }
  return m[ext?.toLowerCase()] || '#f5f5f5'
}
function formatTime(t) {
  if (!t) return ''
  const d = new Date(t)
  if (isNaN(d.getTime())) return t
  const now = new Date()
  const diff = now.getTime() - d.getTime()
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  if (diff < 172800000) return '昨天'
  return `${d.getMonth()+1}月${d.getDate()}日`
}
</script>

<style lang="scss" scoped>
.dashboard {
  padding: 0;
}

/* 欢迎区 */
.welcome-section {
  display: flex; justify-content: space-between; align-items: center;
  padding: 24px 28px; margin-bottom: 20px;
  background: #fff; border-radius: 12px; border: 1px solid #f0f0f0;
  .welcome-left { display: flex; align-items: center; gap: 16px; }
  .welcome-avatar { flex-shrink: 0; border: 2px solid #e6f7ff; }
  .welcome-title { font-size: 22px; font-weight: 600; color: #1a1a1a; margin: 0 0 6px 0; }
  .welcome-desc { font-size: 13px; color: #999; margin: 0; }
  .welcome-date { text-align: right;
    .date-day { display: block; font-size: 20px; font-weight: 600; color: #1a1a1a; }
    .date-weekday { font-size: 13px; color: #999; }
  }
}

/* 统计卡片 */
.stat-grid {
  display: grid; grid-template-columns: repeat(6, 1fr); gap: 12px; margin-bottom: 20px;
  .stat-card {
    display: flex; align-items: center; gap: 12px;
    padding: 16px; background: #fff; border-radius: 10px; border: 1px solid #f0f0f0;
    cursor: pointer; transition: all 0.2s;
    &:hover { border-color: #d9d9d9; transform: translateY(-2px); box-shadow: 0 4px 12px rgba(0,0,0,0.06); }
    &:active { transform: scale(0.98); }
    .stat-card-icon {
      width: 40px; height: 40px; border-radius: 10px;
      display: flex; align-items: center; justify-content: center;
      flex-shrink: 0;
      .el-icon { color: #1890ff; }
    }
    .stat-card-body {
      .stat-card-value { font-size: 22px; font-weight: 700; color: #1a1a1a; line-height: 1.2; }
      .stat-card-label { font-size: 12px; color: #999; margin-top: 2px; }
    }
  }
}

/* 快捷操作 */
.action-bar {
  display: flex; gap: 12px; margin-bottom: 20px; padding: 16px 20px;
  background: #fff; border-radius: 10px; border: 1px solid #f0f0f0;
  .action-item {
    display: flex; align-items: center; gap: 8px;
    padding: 8px 16px; border-radius: 8px; cursor: pointer; transition: all 0.15s;
    &:hover { background: #fafafa; transform: translateY(-1px); }
    &:active { transform: scale(0.98); }
    .action-icon {
      width: 32px; height: 32px; border-radius: 8px;
      display: flex; align-items: center; justify-content: center;
    }
    .action-label { font-size: 13px; color: #666; white-space: nowrap; }
  }
}

/* 主区域网格 */
.main-grid {
  display: grid; grid-template-columns: 1fr 360px; gap: 16px;
  .main-left, .main-right { display: flex; flex-direction: column; gap: 16px; }
}

/* 面板通用 */
.panel {
  background: #fff; border-radius: 10px; border: 1px solid #f0f0f0; overflow: hidden;
  .panel-header {
    display: flex; justify-content: space-between; align-items: center;
    padding: 14px 20px; border-bottom: 1px solid #f5f5f5;
    .panel-title { font-size: 15px; font-weight: 600; color: #1a1a1a; }
  }
  .panel-body { padding: 16px 20px; }
  .panel-loading { display: flex; align-items: center; justify-content: center; gap: 8px; padding: 40px 0; color: #999; font-size: 13px; }
  .panel-empty { display: flex; flex-direction: column; align-items: center; gap: 8px; padding: 36px 0; color: #d9d9d9;
    p { margin: 0; font-size: 13px; color: #999; }
    &.compact { padding: 20px 0; }
  }
}

/* 文件列表 */
.file-list {
  .file-row {
    display: flex; align-items: center; gap: 12px;
    padding: 10px 4px; border-radius: 8px; cursor: pointer; transition: background 0.15s;
    animation: fadeSlideIn 0.25s ease both;
    &:hover { background: #fafafa; .file-action { opacity: 1; } }
    .file-icon-wrap {
      width: 40px; height: 40px; border-radius: 8px;
      display: flex; align-items: center; justify-content: center; flex-shrink: 0;
      .file-icon-text { font-size: 10px; font-weight: 700; color: #666; letter-spacing: -0.5px; }
    }
    .file-info { flex: 1; min-width: 0;
      .file-name { font-size: 14px; color: #1a1a1a; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
      .file-meta { font-size: 12px; color: #999; margin-top: 2px; }
    }
    .file-action { opacity: 0; transition: opacity 0.15s; color: #999;
      &:hover { color: #1890ff; }
    }
  }
}

/* 存储面板 */
.storage-panel {
  display: flex; flex-direction: column; align-items: center; gap: 16px;
  .storage-visual { width: 120px; height: 120px; position: relative;
    .storage-ring { width: 100%; height: 100%; }
    .storage-ring-text { position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%); text-align: center;
      .ring-value { font-size: 16px; font-weight: 700; color: #1a1a1a; }
      .ring-label { font-size: 11px; color: #999; }
    }
  }
  .type-dist { width: 100%;
    .type-row { display: flex; align-items: center; padding: 4px 0; gap: 8px;
      .type-dot { width: 8px; height: 8px; border-radius: 2px; flex-shrink: 0; }
      .type-label { flex: 1; font-size: 13px; color: #666; }
      .type-count { font-size: 12px; color: #999; }
      .type-size { font-size: 12px; color: #999; min-width: 60px; text-align: right; }
    }
    .type-empty { text-align: center; padding: 12px 0; font-size: 13px; color: #d9d9d9; }
  }
}

/* 收藏列表 */
.fav-list {
  .fav-row {
    display: flex; align-items: center; gap: 10px; padding: 8px 4px; border-radius: 6px;
    cursor: pointer; transition: background 0.15s;
    &:hover { background: #fafafa; .fav-name { color: #1890ff; } }
    .fav-icon {
      width: 32px; height: 32px; border-radius: 6px; flex-shrink: 0;
      display: flex; align-items: center; justify-content: center;
      font-size: 9px; font-weight: 700; color: #666;
    }
    .fav-name { flex: 1; font-size: 13px; color: #1a1a1a; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  }
}

@keyframes fadeSlideIn {
  from { opacity: 0; transform: translateY(8px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
