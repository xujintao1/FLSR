<template>
  <router-view />
</template>

<script setup>
import { onMounted } from 'vue'
import { useOaOrganizationStore } from '@/store/oaOrganization'

// 预加载OA组织架构数据（后台静默加载）
onMounted(() => {
  const token = localStorage.getItem('token')
  if (token) {
    const orgStore = useOaOrganizationStore()
    orgStore.loadOrganization()
  }
})
</script>

<style>
html, body, #app {
  height: 100%;
  margin: 0;
  padding: 0;
}
</style>
