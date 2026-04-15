import { defineStore } from 'pinia'
import request from './request'
import { setTokenVerified } from '@/router'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    user: JSON.parse(localStorage.getItem('user') || '{}'),
    permissions: JSON.parse(localStorage.getItem('permissions') || '[]'),
    menus: []
  }),
  getters: {
    // 是否是超级管理员
    isAdmin: (state) => state.permissions.includes('*:*:*') || state.user?.roleId === 1,
    // 检查是否有权限
    hasPermission: (state) => (permission) => {
      if (state.permissions.includes('*:*:*')) return true
      if (Array.isArray(permission)) {
        return permission.some(p => state.permissions.includes(p))
      }
      return state.permissions.includes(permission)
    }
  },
  actions: {
    async login(loginForm) {
      const res = await request.post('/auth/login', loginForm)
      this.token = res.data.token
      this.user = res.data.user
      this.permissions = Array.from(res.data.permissions || [])
      localStorage.setItem('token', res.data.token)
      localStorage.setItem('user', JSON.stringify(res.data.user))
      localStorage.setItem('permissions', JSON.stringify(this.permissions))
      // 登录成功，设置token已验证标志
      setTokenVerified(true)
      return res
    },
    async getMenus() {
      const res = await request.get('/auth/menus')
      this.menus = res.data
      return res.data
    },
    async getPermissions() {
      const res = await request.get('/auth/permissions')
      this.permissions = Array.from(res.data || [])
      localStorage.setItem('permissions', JSON.stringify(this.permissions))
      return this.permissions
    },
    async getUserInfo() {
      const res = await request.get('/auth/info')
      this.user = res.data.user
      this.permissions = Array.from(res.data.permissions || [])
      localStorage.setItem('user', JSON.stringify(res.data.user))
      localStorage.setItem('permissions', JSON.stringify(this.permissions))
      return res.data
    },
    logout() {
      this.token = ''
      this.user = {}
      this.permissions = []
      this.menus = []
      localStorage.removeItem('token')
      localStorage.removeItem('sso_token')
      localStorage.removeItem('user')
      localStorage.removeItem('permissions')
    },
    // SSO登录
    async ssoLogin(username, password) {
      const res = await request.post('/sso/login', { username, password })
      if (res.data?.success) {
        this.token = res.data.token
        this.user = {
          id: res.data.userId,
          username: res.data.username,
          realName: res.data.realName,
          roleId: res.data.roleId,
          avatar: res.data.avatar,
          deptId: res.data.deptId,
          deptName: res.data.deptName
        }
        this.permissions = Array.from(res.data.permissions || [])
        localStorage.setItem('token', res.data.token)
        localStorage.setItem('sso_token', res.data.token)
        localStorage.setItem('user', JSON.stringify(this.user))
        localStorage.setItem('permissions', JSON.stringify(this.permissions))
        // 登录成功，设置token已验证标志
        setTokenVerified(true)
        return res
      } else {
        throw new Error(res.message || '登录失败')
      }
    },
    // SSO自动登录
    async ssoAutoLogin(token) {
      const res = await request.post('/sso/auto-login', { token })
      if (res.data?.success) {
        this.token = res.data.token
        this.user = {
          id: res.data.userId,
          username: res.data.username,
          realName: res.data.realName,
          roleId: res.data.roleId,
          avatar: res.data.avatar,
          deptId: res.data.deptId,
          deptName: res.data.deptName
        }
        this.permissions = Array.from(res.data.permissions || [])
        localStorage.setItem('token', res.data.token)
        localStorage.setItem('user', JSON.stringify(this.user))
        localStorage.setItem('permissions', JSON.stringify(this.permissions))
        return res
      } else {
        throw new Error(res.message || '自动登录失败')
      }
    }
  }
})
