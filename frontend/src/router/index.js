import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/apply',
    name: 'ApplicationForm',
    component: () => import('@/views/ApplicationForm.vue'),
    meta: { title: '应聘登记表', public: true }
  },
  {
    path: '/share/:token',
    name: 'ShareAccess',
    component: () => import('@/views/files/ShareAccess.vue'),
    meta: { title: '文件分享', public: true }
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'redirect/:path(.*)',
        name: 'Redirect',
        component: () => import('@/views/Redirect.vue'),
        meta: { title: '重定向', hidden: true }
      },
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '首页' }
      },
      // 文件共享系统 —— 每个页面独立组件
      {
        path: 'files/my',
        name: 'MyFiles',
        component: () => import('@/views/files/MyFiles.vue'),
        meta: { title: '我的文件', module: '文件管理' }
      },
      {
        path: 'files/shared',
        name: 'SharedFiles',
        component: () => import('@/views/files/SharedFiles.vue'),
        meta: { title: '共享给我', module: '文件管理' }
      },
      {
        path: 'files/dept',
        name: 'DeptFiles',
        component: () => import('@/views/files/DeptFiles.vue'),
        meta: { title: '部门文件', module: '文件管理' }
      },
      {
        path: 'files/company',
        name: 'CompanyFiles',
        component: () => import('@/views/files/CompanyFiles.vue'),
        meta: { title: '公司文件', module: '文件管理' }
      },
      {
        path: 'files/recent',
        name: 'RecentFiles',
        component: () => import('@/views/files/RecentFiles.vue'),
        meta: { title: '最近访问', module: '文件管理' }
      },
      {
        path: 'files/favorites',
        name: 'FavoriteFiles',
        component: () => import('@/views/files/FavoriteFiles.vue'),
        meta: { title: '我的收藏', module: '文件管理' }
      },
      {
        path: 'files/trash',
        name: 'TrashFiles',
        component: () => import('@/views/files/TrashFiles.vue'),
        meta: { title: '回收站', module: '文件管理' }
      },
      // 流程管理
      {
        path: 'hr/workflow',
        name: 'Workflow',
        component: () => import('@/views/hr/Workflow.vue'),
        meta: { title: '流程管理', module: '流程管理' }
      },
      {
        path: 'hr/workflow/detail',
        name: 'WorkflowDetail',
        component: () => import('@/views/hr/WorkflowDetail.vue'),
        meta: { title: '流程详情', module: '流程管理' }
      },
      {
        path: 'hr/workflow/view',
        name: 'WorkflowView',
        component: () => import('@/views/hr/WorkflowView.vue'),
        meta: { title: '流程查看', module: '流程管理' }
      },
      {
        path: 'hr/workflow/onboard',
        name: 'OnboardList',
        component: () => import('@/views/hr/workflow/OnboardList.vue'),
        meta: { title: '入职管理', module: '流程管理' }
      },
      {
        path: 'hr/workflow/regular',
        name: 'RegularList',
        component: () => import('@/views/hr/workflow/RegularList.vue'),
        meta: { title: '转正管理', module: '流程管理' }
      },
      {
        path: 'hr/workflow/renew',
        name: 'RenewList',
        component: () => import('@/views/hr/workflow/RenewList.vue'),
        meta: { title: '续签管理', module: '流程管理' }
      },
      {
        path: 'hr/workflow/transfer',
        name: 'TransferList',
        component: () => import('@/views/hr/workflow/TransferList.vue'),
        meta: { title: '调转管理', module: '流程管理' }
      },
      {
        path: 'hr/workflow/resign',
        name: 'ResignList',
        component: () => import('@/views/hr/workflow/ResignList.vue'),
        meta: { title: '离职管理', module: '流程管理' }
      },
      {
        path: 'hr/regular/detail',
        name: 'RegularDetail',
        component: () => import('@/views/hr/RegularDetail.vue'),
        meta: { title: '转正申请', module: '流程管理' }
      },
      {
        path: 'hr/resign/detail',
        name: 'ResignDetail',
        component: () => import('@/views/hr/ResignDetail.vue'),
        meta: { title: '离职申请', module: '流程管理' }
      },
      {
        path: 'hr/renew/detail',
        name: 'RenewDetail',
        component: () => import('@/views/hr/RenewDetail.vue'),
        meta: { title: '续签申请', module: '流程管理' }
      },
      // 系统管理
      {
        path: 'system/user',
        name: 'User',
        component: () => import('@/views/system/User.vue'),
        meta: { title: '用户管理', module: '系统管理' }
      },
      {
        path: 'system/role',
        name: 'Role',
        component: () => import('@/views/system/Role.vue'),
        meta: { title: '角色管理', module: '系统管理' }
      },
      {
        path: 'system/dept',
        name: 'Dept',
        component: () => import('@/views/system/Dept.vue'),
        meta: { title: '部门管理', module: '系统管理' }
      },
      {
        path: 'system/menu',
        name: 'Menu',
        component: () => import('@/views/system/Menu.vue'),
        meta: { title: '菜单管理', module: '系统管理' }
      },
      {
        path: 'system/position',
        name: 'Position',
        component: () => import('@/views/system/Position.vue'),
        meta: { title: '岗位管理', module: '系统管理' }
      },
      {
        path: 'system/config',
        name: 'Config',
        component: () => import('@/views/system/Config.vue'),
        meta: { title: 'OA流程配置', module: '系统管理' }
      },
      {
        path: 'system/audit',
        name: 'AuditLog',
        component: () => import('@/views/system/AuditLog.vue'),
        meta: { title: '审计日志', module: '系统管理' }
      },
      {
        path: 'system/workflow',
        name: 'SysWorkflow',
        component: () => import('@/views/system/Workflow.vue'),
        meta: { title: '流程设计', module: '系统管理' }
      },
      {
        path: 'system/workflow/design',
        name: 'WorkflowDesign',
        component: () => import('@/views/system/WorkflowDesign.vue'),
        meta: { title: '流程设计器', module: '系统管理' }
      },
      {
        path: 'system/workflow/instance',
        name: 'WorkflowInstance',
        component: () => import('@/views/system/WorkflowInstance.vue'),
        meta: { title: '流程实例', module: '系统管理' }
      },
      {
        path: 'system/workflow/todo',
        name: 'WorkflowTodo',
        component: () => import('@/views/system/WorkflowTodo.vue'),
        meta: { title: '我的待办', module: '系统管理' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 当前会话是否已验证过token（导出以便登录成功后设置）
export let tokenVerified = false
export function setTokenVerified(value) {
  tokenVerified = value
}

// 验证token是否有效
async function verifyToken(token) {
  if (tokenVerified) return true
  
  try {
    const response = await fetch('/api/auth/current', {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    if (response.ok) {
      const data = await response.json()
      if (data.code === 200) {
        tokenVerified = true
        return true
      }
    }
    // Token无效，清除本地存储
    console.warn('[Token验证] Token已失效，清除本地存储')
    localStorage.removeItem('token')
    localStorage.removeItem('sso_token')
    localStorage.removeItem('user')
    localStorage.removeItem('permissions')
    return false
  } catch (e) {
    console.error('[Token验证失败]', e)
    return false
  }
}

// 获取Cookie值
function getCookie(name) {
  const value = `; ${document.cookie}`
  const parts = value.split(`; ${name}=`)
  if (parts.length === 2) return parts.pop().split(';').shift()
  return null
}

// 尝试自动SSO登录（参考财务系统实现）
async function tryAutoLogin() {
  console.log('[SSO] 开始尝试自动登录...')
  console.log('[SSO] 当前Cookie:', document.cookie)
  
  // 1. 检查URL参数中的sso_token
  const urlParams = new URLSearchParams(window.location.search)
  let token = urlParams.get('sso_token')
  console.log('[SSO] URL参数token:', token)
  
  // 2. 如果URL没有，尝试从Cookie获取
  if (!token) {
    token = getCookie('sso_token')
    console.log('[SSO] Cookie中的token:', token)
  }
  
  if (!token) {
    console.log('[SSO] 未找到sso_token，跳过自动登录')
    return false
  }
  
  try {
    console.log('[SSO] 正在调用auto-login接口...')
    // 动态导入避免循环依赖
    const { useUserStore } = await import('@/utils/store')
    const userStore = useUserStore()
    await userStore.ssoAutoLogin(token)
    console.log('[SSO] 自动登录成功!')
    
    // 清除URL中的token参数
    if (urlParams.has('sso_token')) {
      urlParams.delete('sso_token')
      const newUrl = window.location.pathname + (urlParams.toString() ? '?' + urlParams.toString() : '')
      window.history.replaceState({}, '', newUrl)
    }
    
    return true
  } catch (e) {
    console.error('[SSO] 自动登录失败:', e)
  }
  return false
}

// 路由守卫
router.beforeEach(async (to, from, next) => {
  document.title = to.meta.title ? `${to.meta.title} - 文件共享管理系统` : '文件共享管理系统'
  
  // 检查是否需要登录
  let token = localStorage.getItem('token')
  const isPublic = to.meta.public === true
  
  // 如果没有token，重置验证标志（用于登出后重新登录的场景）
  if (!token) {
    tokenVerified = false
  }
  
  // 如果有token，先验证有效性（仅首次验证）
  if (token && !tokenVerified) {
    const isValid = await verifyToken(token)
    if (!isValid) {
      token = null // token无效，当作没有token处理
    }
  }
  
  // 如果没有本地Token，尝试自动SSO登录
  if (!token && !isPublic && to.path !== '/login') {
    const autoLoginSuccess = await tryAutoLogin()
    if (autoLoginSuccess) {
      token = localStorage.getItem('token')
      tokenVerified = true // SSO登录成功，标记已验证
    }
  }
  
  if (!isPublic && to.path !== '/login' && !token) {
    // 未登录且访问非公开页面，跳转到登录页
    next({ path: '/login', query: { redirect: to.fullPath } })
  } else if (to.path === '/login' && token) {
    // 已登录访问登录页，跳转到首页
    next({ path: '/' })
  } else {
    next()
  }
})

export default router
