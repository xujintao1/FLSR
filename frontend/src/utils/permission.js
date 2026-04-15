/**
 * 权限控制工具
 */

import { useUserStore } from './store'

/**
 * 检查是否有权限
 * @param {string|string[]} permission 权限标识
 * @returns {boolean}
 */
export function hasPermission(permission) {
  const userStore = useUserStore()
  const permissions = userStore.permissions

  if (!permissions || permissions.length === 0) {
    return false
  }

  // 超级管理员拥有所有权限
  if (permissions.includes('*:*:*')) {
    return true
  }

  if (Array.isArray(permission)) {
    return permission.some(p => permissions.includes(p))
  }
  
  return permissions.includes(permission)
}

/**
 * 检查是否有任一权限
 * @param {string[]} permissionList 权限标识列表
 * @returns {boolean}
 */
export function hasAnyPermission(permissionList) {
  return permissionList.some(p => hasPermission(p))
}

/**
 * 检查是否有所有权限
 * @param {string[]} permissionList 权限标识列表
 * @returns {boolean}
 */
export function hasAllPermission(permissionList) {
  return permissionList.every(p => hasPermission(p))
}

/**
 * 权限指令
 * 使用方式: v-permission="'system:user:add'" 或 v-permission="['system:user:add', 'system:user:edit']"
 */
export const permissionDirective = {
  mounted(el, binding) {
    const { value } = binding
    if (value) {
      const hasPerm = hasPermission(value)
      if (!hasPerm) {
        el.parentNode && el.parentNode.removeChild(el)
      }
    }
  }
}

/**
 * 角色指令
 * 使用方式: v-role="'admin'" 或 v-role="['admin', 'hr']"
 */
export const roleDirective = {
  mounted(el, binding) {
    const { value } = binding
    const userStore = useUserStore()
    const roleId = userStore.user?.roleId

    if (value) {
      let hasRole = false
      if (Array.isArray(value)) {
        hasRole = value.includes(roleId)
      } else {
        hasRole = roleId === value
      }
      
      if (!hasRole) {
        el.parentNode && el.parentNode.removeChild(el)
      }
    }
  }
}
