<template>
  <el-dialog
    v-model="visible"
    :title="`分享 - ${targetName}`"
    width="520px"
    destroy-on-close
  >
    <div class="share-dialog">
      <el-tabs v-model="activeTab">
        <!-- 创建分享 -->
        <el-tab-pane label="创建分享链接" name="create">
          <el-form :model="form" label-width="90px">
            <el-form-item label="访问权限">
              <el-checkbox v-model="form.allowView" :true-label="1" :false-label="0" disabled>预览</el-checkbox>
              <el-checkbox v-model="form.allowDownload" :true-label="1" :false-label="0">下载</el-checkbox>
              <el-checkbox v-model="form.allowUpload" :true-label="1" :false-label="0" v-if="targetType === 2">上传</el-checkbox>
            </el-form-item>
            <el-form-item label="访问密码">
              <el-input v-model="form.password" placeholder="留空则无需密码" show-password style="width:240px" />
            </el-form-item>
            <el-form-item label="有效期">
              <el-date-picker v-model="form.expireAt" type="datetime"
                placeholder="不填则永久有效" style="width:240px" />
            </el-form-item>
            <el-form-item label="访问次数">
              <el-input-number v-model="form.maxAccess" :min="1" placeholder="不限"
                controls-position="right" style="width:120px" />
              <span style="margin-left:8px;color:#999;font-size:12px">次（不填则不限次数）</span>
            </el-form-item>
          </el-form>
          <div style="text-align:right;margin-top:8px">
            <el-button type="primary" @click="createShare" :loading="creating">生成分享链接</el-button>
          </div>

          <!-- 生成结果 -->
          <div v-if="shareResult" class="share-result">
            <el-divider />
            <div class="result-title">分享链接已生成</div>
            <div class="link-box">
              <span class="link-text">{{ shareLink }}</span>
              <el-button size="small" @click="copyLink">复制链接</el-button>
            </div>
            <div v-if="shareResult.password" class="password-box">
              访问密码：<el-tag>{{ form.password }}</el-tag>
              <el-button size="small" @click="copyPassword" style="margin-left:8px">复制密码</el-button>
            </div>
          </div>
        </el-tab-pane>

        <!-- 我的分享记录 -->
        <el-tab-pane label="我的分享记录" name="history">
          <el-table :data="myShares" v-loading="historyLoading" style="width:100%">
            <el-table-column label="分享目标" prop="targetName" show-overflow-tooltip />
            <el-table-column label="权限" width="120">
              <template #default="{ row }">
                <el-tag v-if="row.allowDownload" size="small" type="success">可下载</el-tag>
                <el-tag v-else size="small" type="info">仅预览</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="访问" width="70" align="center">
              <template #default="{ row }">{{ row.accessCount }}次</template>
            </el-table-column>
            <el-table-column label="状态" width="80">
              <template #default="{ row }">
                <el-tag v-if="row.expired" size="small" type="danger">已过期</el-tag>
                <el-tag v-else-if="row.status === 2" size="small" type="info">已撤销</el-tag>
                <el-tag v-else size="small" type="success">有效</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <el-button size="small" @click="copyShareLink(row.token)">复制</el-button>
                <el-button size="small" type="danger" link @click="revokeShare(row.id)">撤销</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const props = defineProps({
  modelValue: Boolean,
  targetId: Number,
  targetType: { type: Number, default: 1 },
  targetName: String,
})
const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: v => emit('update:modelValue', v),
})

const activeTab = ref('create')
const creating = ref(false)
const historyLoading = ref(false)
const myShares = ref([])
const shareResult = ref(null)

const form = ref({
  allowView: 1,
  allowDownload: 0,
  allowUpload: 0,
  password: '',
  expireAt: null,
  maxAccess: null,
})

const shareLink = computed(() => {
  if (!shareResult.value) return ''
  return `${window.location.origin}/share/${shareResult.value.token}`
})

watch(() => props.modelValue, val => {
  if (val) {
    shareResult.value = null
    form.value = { allowView: 1, allowDownload: 0, allowUpload: 0, password: '', expireAt: null, maxAccess: null }
    loadMyShares()
  }
})

watch(activeTab, val => {
  if (val === 'history') loadMyShares()
})

async function loadMyShares() {
  historyLoading.value = true
  const res = await request.get('/shares/my')
  if (res.code === 200) myShares.value = res.data
  historyLoading.value = false
}

async function createShare() {
  creating.value = true
  const payload = {
    targetType: props.targetType,
    targetId: props.targetId,
    targetName: props.targetName,
    shareType: 2,
    allowView: form.value.allowView,
    allowDownload: form.value.allowDownload,
    allowUpload: form.value.allowUpload,
    password: form.value.password || null,
    expireAt: form.value.expireAt,
    maxAccess: form.value.maxAccess || null,
  }
  const res = await request.post('/shares', payload)
  creating.value = false
  if (res.code === 200) {
    shareResult.value = res.data
    ElMessage.success('分享链接已生成')
  } else {
    ElMessage.error(res.message)
  }
}

function copyLink() {
  navigator.clipboard.writeText(shareLink.value)
  ElMessage.success('链接已复制到剪贴板')
}

function copyPassword() {
  navigator.clipboard.writeText(form.value.password)
  ElMessage.success('密码已复制到剪贴板')
}

function copyShareLink(token) {
  const link = `${window.location.origin}/share/${token}`
  navigator.clipboard.writeText(link)
  ElMessage.success('链接已复制')
}

async function revokeShare(id) {
  const res = await request.delete(`/shares/${id}`)
  if (res.code === 200) {
    ElMessage.success('已撤销')
    loadMyShares()
  }
}
</script>

<style lang="scss" scoped>
.share-dialog {
  .share-result {
    .result-title { font-weight: 600; margin-bottom: 12px; color: #333; }
    .link-box {
      display: flex;
      align-items: center;
      gap: 10px;
      background: #f5f7fa;
      border-radius: 6px;
      padding: 10px 14px;
      margin-bottom: 10px;
      .link-text { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 13px; color: #409eff; }
    }
    .password-box {
      display: flex;
      align-items: center;
      font-size: 13px;
      color: #666;
    }
  }
}
</style>
