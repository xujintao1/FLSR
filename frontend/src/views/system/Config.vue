<template>
  <div class="page-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>OA流程配置</span>
          <el-button type="primary" @click="saveConfigs" :loading="saving">
            保存配置
          </el-button>
        </div>
      </template>

      <!-- OA对接配置 -->
      <el-divider content-position="left">OA系统对接配置</el-divider>
      <el-form label-width="180px" :model="configs" style="max-width: 800px;">
        <el-form-item label="OA API地址">
          <el-input v-model="configs.oa_api_url" placeholder="https://oa.ahzhongheng.com/api" />
        </el-form-item>
        <el-form-item label="API Key">
          <el-input v-model="configs.oa_api_key" placeholder="从OA系统获取" />
        </el-form-item>
        <el-form-item label="API Secret">
          <el-input v-model="configs.oa_api_secret" type="password" show-password placeholder="从OA系统获取" />
        </el-form-item>
        <el-form-item label="回调地址">
          <el-input v-model="configs.oa_callback_url" placeholder="审批完成后的回调地址" />
        </el-form-item>
        <el-form-item label="启用API认证">
          <el-switch v-model="configs.oa_auth_enabled" />
        </el-form-item>
      </el-form>

      <!-- 文件共享流程配置 -->
      <el-divider content-position="left">文件共享流程配置</el-divider>
      <el-form label-width="180px" :model="configs" style="max-width: 800px;">
        <el-form-item label="文件审批流程">
          <el-input v-model="configs.file_approval_workflow" placeholder="FILE_APPROVAL">
            <template #prepend>流程标识</template>
          </el-input>
        </el-form-item>
        <el-form-item label="启用OA审批">
          <el-switch v-model="configs.workflow_enabled" />
          <span style="margin-left: 10px; color: #909399;">关闭后将跳过OA审批</span>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const configs = ref({
  oa_api_url: '',
  oa_api_key: '',
  oa_api_secret: '',
  oa_callback_url: '',
  oa_auth_enabled: true,
  file_approval_workflow: '',
  workflow_enabled: true
})
const saving = ref(false)

const loadConfigs = async () => {
  try {
    const res = await request.get('/system/config')
    const grouped = res.data || {}
    
    // 将分组配置转换为扁平对象
    Object.values(grouped).forEach(list => {
      list.forEach(item => {
        const key = item.configKey
        let value = item.configValue
        
        // 布尔值转换
        if (item.valueType === 'boolean' || value === 'true' || value === 'false') {
          value = value === 'true'
        }
        
        configs.value[key] = value
      })
    })
  } catch (error) {
    console.error('加载配置失败', error)
  }
}

const saveConfigs = async () => {
  saving.value = true
  try {
    const updates = [
      { group: 'oa_integration', key: 'oa_api_url', value: configs.value.oa_api_url || '' },
      { group: 'oa_integration', key: 'oa_api_key', value: configs.value.oa_api_key || '' },
      { group: 'oa_integration', key: 'oa_api_secret', value: configs.value.oa_api_secret || '' },
      { group: 'oa_integration', key: 'oa_callback_url', value: configs.value.oa_callback_url || '' },
      { group: 'oa_integration', key: 'oa_auth_enabled', value: String(configs.value.oa_auth_enabled) },
      { group: 'workflow', key: 'file_approval_workflow', value: configs.value.file_approval_workflow || '' },
      { group: 'workflow', key: 'workflow_enabled', value: String(configs.value.workflow_enabled) }
    ]
    
    await request.put('/system/config/batch', updates)
    ElMessage.success('配置保存成功')
  } catch (error) {
    ElMessage.error('保存失败: ' + (error.message || '未知错误'))
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadConfigs()
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

</style>
