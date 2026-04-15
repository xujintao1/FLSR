import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import request from '@/utils/request'

export const useOaOrganizationStore = defineStore('oaOrganization', () => {
  const treeData = ref([])
  const nodeMap = ref(new Map())
  const loading = ref(false)
  const loaded = ref(false)
  const loadedAt = ref(0)
  
  // 缓存有效期：5分钟
  const CACHE_DURATION = 5 * 60 * 1000

  // 构建树形数据
  const buildTreeData = (depts, users) => {
    nodeMap.value.clear()
    
    // 用户按部门分组
    const usersByDept = {}
    users.forEach(u => {
      const deptId = u.deptId || 0
      if (!usersByDept[deptId]) usersByDept[deptId] = []
      usersByDept[deptId].push(u)
    })

    // 递归构建部门树
    const buildDeptTree = (deptList, parentId = 0) => {
      const result = []
      const children = deptList.filter(d => (d.parentId || 0) === parentId)
      
      for (const dept of children) {
        const nodeKey = `dept_${dept.id}`
        const deptNode = {
          nodeKey,
          id: dept.id,
          label: dept.deptName,
          isDept: true,
          children: [],
          userCount: 0
        }
        
        // 添加子部门
        deptNode.children = buildDeptTree(deptList, dept.id)
        
        // 添加用户
        const deptUsers = usersByDept[dept.id] || []
        for (const user of deptUsers) {
          const userNodeKey = `user_${user.id}`
          const userNode = {
            nodeKey: userNodeKey,
            id: user.id,
            label: user.realName,
            username: user.username || user.employeeNo || '',
            isDept: false,
            deptName: dept.deptName,
            position: user.position || ''
          }
          deptNode.children.push(userNode)
          nodeMap.value.set(userNodeKey, userNode)
        }
        
        deptNode.userCount = deptUsers.length
        nodeMap.value.set(nodeKey, deptNode)
        result.push(deptNode)
      }
      return result
    }
    
    return buildDeptTree(depts)
  }

  // 扁平化部门树
  const flattenDepts = (tree, result = []) => {
    for (const node of tree) {
      result.push({ id: node.id, deptName: node.deptName, parentId: node.parentId || 0 })
      if (node.children) flattenDepts(node.children, result)
    }
    return result
  }

  // 加载数据（带缓存）
  const loadOrganization = async (force = false) => {
    // 检查缓存是否有效
    if (!force && loaded.value && (Date.now() - loadedAt.value) < CACHE_DURATION) {
      return
    }
    
    if (loading.value) return
    loading.value = true
    
    try {
      const [deptRes, userRes] = await Promise.all([
        request.get('/system/user/oa/depts/tree'),
        request.get('/system/user/oa/users')
      ])
      
      const depts = flattenDepts(deptRes.data || [])
      const users = userRes.data || []
      
      treeData.value = buildTreeData(depts, users)
      loaded.value = true
      loadedAt.value = Date.now()
      
      console.log('[OA组织架构] 数据加载完成，部门数:', depts.length, '用户数:', users.length)
    } catch (e) {
      console.error('[OA组织架构] 加载失败:', e)
    } finally {
      loading.value = false
    }
  }

  // 刷新数据
  const refresh = () => loadOrganization(true)

  // 根据 nodeKey 获取节点
  const getNode = (nodeKey) => nodeMap.value.get(nodeKey)

  // 获取所有用户
  const allUsers = computed(() => {
    const users = []
    nodeMap.value.forEach((node) => {
      if (!node.isDept) users.push(node)
    })
    return users
  })

  return {
    treeData,
    nodeMap,
    loaded,
    loading,
    loadOrganization,
    refresh,
    getNode,
    allUsers
  }
})
