<template>
  <div class="approval-flow-preview">
    <el-card shadow="never" v-if="loading || nodes.length > 0">
      <template #header>
        <div class="card-header">
          <span>审批流程预览</span>
          <el-tag v-if="processName" type="info" size="small">{{ processName }}</el-tag>
        </div>
      </template>
      
      <el-skeleton :loading="loading" animated :rows="3">
        <template #default>
          <div class="flow-steps" v-if="nodes.length > 0">
            <el-steps :active="0" finish-status="wait" align-center>
              <el-step 
                v-for="(node, index) in nodes" 
                :key="index"
                :title="node.nodeName"
                :description="getNodeDescription(node)"
              >
                <template #icon>
                  <el-icon :class="getNodeIconClass(node.type)">
                    <component :is="getNodeIcon(node.type)" />
                  </el-icon>
                </template>
              </el-step>
            </el-steps>
            
            <!-- 审批人详情 -->
            <div class="approvers-detail" v-if="showDetail">
              <el-divider content-position="left">审批节点详情</el-divider>
              <div v-for="(node, index) in nodes" :key="index" class="node-detail">
                <div class="node-header">
                  <el-tag :type="getNodeTagType(node.type)" size="small">
                    {{ getNodeTypeName(node.type) }}
                  </el-tag>
                  <span class="node-name">{{ node.nodeName }}</span>
                  <span v-if="node.matchedCondition" class="matched-condition">
                    (匹配条件: {{ node.matchedCondition }})
                  </span>
                </div>
                <div class="node-approvers" v-if="node.approvers && node.approvers.length">
                  <span class="label">审批人：</span>
                  <el-tag 
                    v-for="(approver, i) in node.approvers" 
                    :key="i"
                    size="small"
                    class="approver-tag"
                  >
                    {{ approver.name }}
                  </el-tag>
                </div>
              </div>
            </div>
          </div>
          
          <el-empty v-else description="暂无审批流程信息" :image-size="60" />
        </template>
      </el-skeleton>
    </el-card>
  </div>
</template>

<script setup>
import { ref, watch, computed } from 'vue'
import { User, Check, Bell, Share } from '@element-plus/icons-vue'
import request from '@/utils/request'

const props = defineProps({
  processKey: {
    type: String,
    default: ''
  },
  formData: {
    type: Object,
    default: () => ({})
  },
  showDetail: {
    type: Boolean,
    default: true
  },
  autoLoad: {
    type: Boolean,
    default: true
  }
})

const loading = ref(false)
const nodes = ref([])
const processName = ref('')

// 获取审批流程预览
const fetchPreview = async () => {
  if (!props.processKey) return
  
  loading.value = true
  try {
    // 如果有表单数据，使用匹配接口；否则使用预览接口
    let response
    if (Object.keys(props.formData).length > 0) {
      response = await request({
        url: `/api/oa/match/${props.processKey}`,
        method: 'post',
        data: props.formData
      })
    } else {
      response = await request({
        url: `/api/oa/preview/${props.processKey}`,
        method: 'get'
      })
    }
    
    if (response.code === 200 && response.data) {
      nodes.value = response.data.nodes || []
      processName.value = response.data.processName || ''
    }
  } catch (error) {
    console.error('获取审批流程预览失败:', error)
  } finally {
    loading.value = false
  }
}

// 监听 processKey 变化
watch(() => props.processKey, (newVal) => {
  if (newVal && props.autoLoad) {
    fetchPreview()
  }
}, { immediate: true })

// 监听 formData 变化（用于条件分支匹配）
watch(() => props.formData, () => {
  if (props.processKey && props.autoLoad) {
    fetchPreview()
  }
}, { deep: true })

// 获取节点图标
const getNodeIcon = (type) => {
  switch (type) {
    case 0: return User      // 发起人
    case 1: return Check     // 审核人
    case 2: return Bell      // 抄送人
    default: return Share
  }
}

// 获取节点图标样式
const getNodeIconClass = (type) => {
  switch (type) {
    case 0: return 'icon-starter'
    case 1: return 'icon-approver'
    case 2: return 'icon-cc'
    default: return ''
  }
}

// 获取节点类型名称
const getNodeTypeName = (type) => {
  switch (type) {
    case 0: return '发起人'
    case 1: return '审核人'
    case 2: return '抄送人'
    default: return '其他'
  }
}

// 获取节点标签类型
const getNodeTagType = (type) => {
  switch (type) {
    case 0: return 'info'
    case 1: return 'primary'
    case 2: return 'warning'
    default: return 'default'
  }
}

// 获取节点描述
const getNodeDescription = (node) => {
  if (node.approvers && node.approvers.length > 0) {
    return node.approvers.map(a => a.name).join(', ')
  }
  return ''
}

// 暴露刷新方法
defineExpose({
  refresh: fetchPreview
})
</script>

<style scoped>
.approval-flow-preview {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 10px;
}

.flow-steps {
  padding: 20px 0;
}

.icon-starter {
  color: #909399;
}

.icon-approver {
  color: #409EFF;
}

.icon-cc {
  color: #E6A23C;
}

.approvers-detail {
  margin-top: 20px;
}

.node-detail {
  padding: 10px;
  margin-bottom: 10px;
  background: #f5f7fa;
  border-radius: 4px;
}

.node-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.node-name {
  font-weight: 500;
}

.matched-condition {
  color: #67C23A;
  font-size: 12px;
}

.node-approvers {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.node-approvers .label {
  color: #909399;
  font-size: 13px;
}

.approver-tag {
  margin-right: 4px;
}
</style>
