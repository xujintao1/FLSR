<template>
  <div class="share-access-page">
    <div class="share-card">
      <div class="share-header">
        <el-icon class="share-icon"><Share /></el-icon>
        <h2>文件共享访问</h2>
      </div>

      <!-- 需要密码 -->
      <div v-if="needPassword && !accessGranted" class="password-section">
        <p class="hint">此分享链接需要访问密码</p>
        <div class="password-row">
          <el-input
            v-model="inputPassword"
            type="password"
            placeholder="请输入访问密码"
            show-password
            @keyup.enter="submitPassword"
          />
          <el-button type="primary" @click="submitPassword" :loading="verifying">验证密码</el-button>
        </div>
      </div>

      <!-- 加载中 -->
      <div v-else-if="loading" class="loading-section">
        <el-icon class="is-loading" style="font-size:32px;color:#409eff"><Loading /></el-icon>
        <p>正在验证分享链接...</p>
      </div>

      <!-- 错误信息 -->
      <div v-else-if="errorMsg" class="error-section">
        <el-icon style="font-size:48px;color:#f56c6c"><CircleClose /></el-icon>
        <p class="error-text">{{ errorMsg }}</p>
        <el-button @click="$router.push('/login')">返回登录</el-button>
      </div>

      <!-- 访问成功 -->
      <div v-else-if="shareInfo" class="content-section">
        <div class="file-info">
          <el-icon style="font-size:36px;color:#409eff"><Document /></el-icon>
          <div class="file-meta">
            <div class="file-name">{{ shareInfo.targetName }}</div>
            <div class="file-actions">
              <el-tag v-if="shareInfo.allowView" size="small">可预览</el-tag>
              <el-tag v-if="shareInfo.allowDownload" size="small" type="success">可下载</el-tag>
            </div>
          </div>
        </div>

        <div class="action-buttons">
          <el-button v-if="shareInfo.allowView" type="primary" @click="previewSharedFile">
            <el-icon><View /></el-icon> 预览文件
          </el-button>
          <el-button v-if="shareInfo.allowDownload" @click="downloadSharedFile">
            <el-icon><Download /></el-icon> 下载文件
          </el-button>
        </div>

        <div class="share-meta">
          <span>分享者：{{ shareInfo.sharerName }}</span>
          <span v-if="shareInfo.expireAt" style="margin-left:16px">
            有效期至：{{ shareInfo.expireAt?.substring(0, 10) }}
          </span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const route = useRoute()
const token = route.params.token

const loading = ref(false)
const verifying = ref(false)
const needPassword = ref(false)
const accessGranted = ref(false)
const inputPassword = ref('')
const shareInfo = ref(null)
const errorMsg = ref('')

onMounted(async () => {
  await tryAccess(null)
})

async function tryAccess(password) {
  loading.value = !password
  verifying.value = !!password
  try {
    const res = await request.post(`/shares/access/${token}`, { password })
    shareInfo.value = res.data
    accessGranted.value = true
  } catch (e) {
    const msg = e.message || ''
    if (msg.includes('密码')) {
      needPassword.value = true
      if (password) ElMessage.error(msg)
    } else {
      errorMsg.value = msg || '网络错误，请重试'
    }
  } finally {
    loading.value = false
    verifying.value = false
  }
}

async function submitPassword() {
  if (!inputPassword.value) return ElMessage.warning('请输入密码')
  await tryAccess(inputPassword.value)
}

async function previewSharedFile() {
  if (!shareInfo.value) return
  try {
    const res = await request.get(`/shares/preview/${token}`)
    if (res.data) {
      window.open(res.data, '_blank')
    } else {
      ElMessage.error(res.message || '获取预览地址失败')
    }
  } catch (e) {
    ElMessage.error('获取预览地址失败')
  }
}

async function downloadSharedFile() {
  if (!shareInfo.value) return
  try {
    const res = await request.get(`/shares/download/${token}`)
    if (res.data) {
      window.open(res.data, '_self')
    } else {
      ElMessage.error(res.message || '获取下载地址失败')
    }
  } catch (e) {
    ElMessage.error('获取下载地址失败')
  }
}
</script>

<style lang="scss" scoped>
.share-access-page {
  min-height: 100vh;
  background: #f0f2f5;
  display: flex;
  align-items: center;
  justify-content: center;

  .share-card {
    background: #fff;
    border-radius: 16px;
    padding: 48px 56px;
    max-width: 500px;
    width: 90%;
    text-align: center;
    box-shadow: 0 4px 24px rgba(0,0,0,0.08), 0 1px 4px rgba(0,0,0,0.04);

    .share-header {
      margin-bottom: 32px;
      .share-icon { font-size: 48px; color: #409eff; display: block; margin: 0 auto 12px; }
      h2 { margin: 0; color: #333; font-size: 22px; }
    }

    .password-section {
      .hint { color: #666; margin-bottom: 20px; }
      .password-row {
        display: flex;
        align-items: center;
        gap: 12px;
        justify-content: center;
        .el-input { flex: 1; max-width: 280px; }
      }
    }

    .loading-section {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 12px;
      color: #666;
    }

    .error-section {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 16px;
      .error-text { color: #f56c6c; font-size: 16px; }
    }

    .content-section {
      .file-info {
        display: flex;
        align-items: center;
        gap: 16px;
        background: #f5f7fa;
        border-radius: 10px;
        padding: 20px;
        margin-bottom: 24px;
        text-align: left;

        .file-meta {
          flex: 1;
          overflow: hidden;
          .file-name { font-size: 16px; font-weight: 600; color: #333; margin-bottom: 8px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
          .file-actions { display: flex; gap: 6px; flex-wrap: wrap; }
        }
      }

      .action-buttons {
        display: flex;
        justify-content: center;
        gap: 12px;
        margin-bottom: 20px;
      }

      .share-meta {
        font-size: 12px;
        color: #999;
      }
    }
  }
}
</style>
