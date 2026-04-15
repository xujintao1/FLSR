<template>
  <el-container class="layout-container">
    <!-- 侧边栏 -->
    <el-aside :width="isCollapse ? '64px' : '220px'" class="sidebar">
      <div class="logo">
        <span v-show="!isCollapse">文件共享管理系统</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :collapse-transition="false"
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409EFF"
        router
      >
        <template v-for="menu in menus" :key="menu.id">
          <!-- 有子菜单 -->
          <el-sub-menu v-if="menu.children && menu.children.length" :index="menu.path">
            <template #title>
              <el-icon><component :is="menu.icon" /></el-icon>
              <span>{{ menu.menuName }}</span>
            </template>
            <template v-for="child in menu.children" :key="child.id">
              <!-- 三级菜单 -->
              <el-sub-menu v-if="child.children && child.children.length" :index="child.path">
                <template #title>
                  <el-icon><component :is="child.icon" /></el-icon>
                  <span>{{ child.menuName }}</span>
                </template>
                <el-menu-item v-for="grandChild in child.children" :key="grandChild.id" :index="grandChild.path">
                  <el-icon><component :is="grandChild.icon" /></el-icon>
                  <span>{{ grandChild.menuName }}</span>
                </el-menu-item>
              </el-sub-menu>
              <!-- 二级菜单 -->
              <el-menu-item v-else :index="child.path">
                <el-icon><component :is="child.icon" /></el-icon>
                <span>{{ child.menuName }}</span>
              </el-menu-item>
            </template>
          </el-sub-menu>
          <!-- 无子菜单 -->
          <el-menu-item v-else :index="menu.path">
            <el-icon><component :is="menu.icon" /></el-icon>
            <span>{{ menu.menuName }}</span>
          </el-menu-item>
        </template>
      </el-menu>
    </el-aside>

    <el-container>
      <!-- 顶部导航 -->
      <el-header class="header" height="auto">
        <div class="header-bar">
          <div class="header-left">
            <el-icon class="collapse-btn" @click="isCollapse = !isCollapse">
              <Fold v-if="!isCollapse" />
              <Expand v-else />
            </el-icon>
            <el-breadcrumb separator="/">
              <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
              <el-breadcrumb-item v-if="$route.meta.module && $route.path !== '/dashboard'">{{ $route.meta.module }}</el-breadcrumb-item>
              <el-breadcrumb-item v-if="$route.meta.title && $route.path !== '/dashboard' && $route.meta.title !== $route.meta.module">{{ $route.meta.title }}</el-breadcrumb-item>
            </el-breadcrumb>
          </div>
          <div class="header-right">
            <el-tooltip content="刷新当前页" placement="bottom">
              <div class="header-action" @click="handleRefresh"><el-icon><Refresh /></el-icon></div>
            </el-tooltip>
            <el-tooltip :content="isFullscreen ? '退出全屏' : '全屏'" placement="bottom">
              <div class="header-action" @click="toggleFullscreen">
                <el-icon><FullScreen v-if="!isFullscreen" /><ScaleToOriginal v-else /></el-icon>
              </div>
            </el-tooltip>
            <el-dropdown @command="handleCommand">
              <span class="user-info">
                <el-avatar :size="32" :src="userAvatar" icon="User" />
                <span class="username">{{ user.realName || user.username }}</span>
                <el-icon><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">个人信息</el-dropdown-item>
                  <el-dropdown-item command="password">修改密码</el-dropdown-item>
                  <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
        <TabsView />
      </el-header>

      <!-- 主内容区 -->
      <el-main class="main">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { Refresh, FullScreen, ScaleToOriginal } from '@element-plus/icons-vue'
import { useUserStore } from '@/utils/store'
import TabsView from '@/components/TabsView.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// OA系统地址
const OA_URL = 'https://oa.ahzhongheng.com'

const isCollapse = ref(false)
const menus = ref([])
const user = computed(() => userStore.user)
const activeMenu = computed(() => route.path)

// OA系统头像（实时从OA获取）
const oaAvatar = ref('')
const userAvatar = computed(() => {
  // 优先使用从OA实时获取的头像
  if (oaAvatar.value) {
    return oaAvatar.value.startsWith('http') 
      ? oaAvatar.value 
      : OA_URL + oaAvatar.value
  }
  // 回退到登录时保存的头像
  const avatar = user.value?.avatar
  if (!avatar) return ''
  return avatar.startsWith('http') ? avatar : OA_URL + avatar
})

// 从OA系统获取最新用户信息（通过HR后端代理，避免跨域问题）
const fetchOaUserInfo = async () => {
  try {
    // 从Cookie获取sso_token
    const cookies = document.cookie.split(';').map(c => c.trim())
    const ssoTokenCookie = cookies.find(c => c.startsWith('sso_token='))
    if (!ssoTokenCookie) return
    
    const ssoToken = ssoTokenCookie.split('=')[1]
    
    // 通过HR后端代理调用OA接口
    const response = await fetch('/api/sso/oa-user-info?token=' + encodeURIComponent(ssoToken))
    
    if (response.ok) {
      const result = await response.json()
      if (result.code === 200 && result.data?.valid && result.data?.avatar) {
        oaAvatar.value = result.data.avatar
      }
    }
  } catch (e) {
    console.log('获取OA用户信息失败', e)
  }
}

onMounted(async () => {
  document.addEventListener('fullscreenchange', onFullscreenChange)
  try {
    menus.value = await userStore.getMenus()
    fetchOaUserInfo()
  } catch (e) {
    console.error(e)
  }
})

const isFullscreen = ref(false)

const handleRefresh = () => {
  const { path } = route
  router.replace('/redirect' + path)
}

const toggleFullscreen = () => {
  if (!document.fullscreenElement) {
    document.documentElement.requestFullscreen()
  } else {
    document.exitFullscreen()
  }
}

const onFullscreenChange = () => {
  isFullscreen.value = !!document.fullscreenElement
}

onUnmounted(() => {
  document.removeEventListener('fullscreenchange', onFullscreenChange)
})

const handleCommand = (command) => {
  switch (command) {
    case 'profile':
      // 跳转到OA系统的个人中心
      window.open(OA_URL + '/profile', '_blank')
      break
    case 'password':
      // 跳转到OA系统的个人中心（包含修改密码功能）
      window.open(OA_URL + '/profile', '_blank')
      break
    case 'logout':
      ElMessageBox.confirm('确定要退出登录吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        userStore.logout()
        // 清除OA的sso_token Cookie
        const domain = window.location.hostname.includes('.')
          ? '.' + window.location.hostname.split('.').slice(-2).join('.')
          : window.location.hostname
        document.cookie = `sso_token=; domain=${domain}; path=/; max-age=0`
        router.push('/login')
      })
      break
  }
}
</script>

<style lang="scss" scoped>
.layout-container {
  height: 100vh;
}

.sidebar {
  background-color: #304156;
  transition: width 0.3s;
  overflow-x: hidden;
  overflow-y: auto;
  
  .logo {
    height: 60px;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 0 15px;
    background-color: #263445;
    
    span {
      font-size: 16px;
      font-weight: bold;
      color: #fff;
      white-space: nowrap;
    }
  }
  
  .el-menu {
    border-right: none;
  }
}

.header {
  background: #fff;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  padding: 0;
  
  .header-bar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    height: 50px;
    padding: 0 20px;
  }
  
  .header-left {
    display: flex;
    align-items: center;
    
    .collapse-btn {
      font-size: 20px;
      cursor: pointer;
      margin-right: 15px;
      
      &:hover {
        color: #409EFF;
      }
    }
  }
  
  .header-right {
    display: flex;
    align-items: center;
    gap: 6px;
    
    .header-action {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 36px;
      height: 36px;
      cursor: pointer;
      color: #555;
      border-radius: 6px;
      transition: all 0.2s;
      
      .el-icon {
        font-size: 20px;
      }
      
      &:hover {
        color: #409EFF;
        background: #f0f5ff;
      }
    }
    
    .user-info {
      display: flex;
      align-items: center;
      cursor: pointer;
      margin-left: 8px;
      
      .username {
        margin: 0 8px;
        font-size: 14px;
      }
    }
  }
}

.main {
  background: #f5f7fa;
  padding: 20px;
  overflow-y: auto;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
