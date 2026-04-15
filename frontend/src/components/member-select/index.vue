<template>
  <employeesDialog 
    v-model:visible="dialogVisible" 
    :only-system-users="onlySystemUsers"
    :single-select="singleSelect"
    @change="handleChange"
  />
</template>

<script setup>
import { ref } from 'vue'
import employeesDialog from './dialog/employeesDialog.vue'

const props = defineProps({
  // 只显示已添加到系统用户管理中的人员
  onlySystemUsers: {
    type: Boolean,
    default: false
  },
  // 单选模式
  singleSelect: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['confirm'])
const dialogVisible = ref(false)

const open = () => {
  dialogVisible.value = true
}

const handleChange = (selectedList) => {
  // 转换数据格式
  const members = selectedList.map(item => ({
    id: item.id,
    username: item.username || item.employeeName,
    realName: item.employeeName || item.realName,
    email: item.email || '',
    phone: item.phone || '',
    deptName: item.departmentNames || item.deptName || ''
  }))
  emit('confirm', members)
}

defineExpose({ open })
</script>
