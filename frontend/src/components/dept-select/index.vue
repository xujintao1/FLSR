<template>
  <deptDialog 
    v-model:visible="dialogVisible" 
    :single-select="singleSelect"
    @change="handleChange"
  />
</template>

<script setup>
import { ref } from 'vue'
import deptDialog from './dialog/deptDialog.vue'

const props = defineProps({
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
  const depts = selectedList.map(item => ({
    id: item.id,
    deptName: item.deptName || item.departmentName || item.name,
    parentId: item.parentId
  }))
  emit('confirm', depts)
}

defineExpose({ open })
</script>
