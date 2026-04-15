import request from '@/utils/request'

/**
 * 获取部门列表（带子部门和员工）
 * 适配OA开放API
 */
export async function getDepartments(data) {
  const parentId = data?.parentId || 0
  
  try {
    // 获取部门树
    const deptRes = await request.get('/system/user/oa/depts/tree')
    const allDepts = flattenDeptTree(deptRes.data || [])
    
    // 构建部门层级路径（面包屑）
    const titleDepartments = []
    if (parentId > 0) {
      let currentId = parentId
      const pathDepts = []
      while (currentId > 0) {
        const dept = allDepts.find(d => d.id === currentId)
        if (dept) {
          pathDepts.unshift({
            id: dept.id,
            departmentName: dept.deptName
          })
          currentId = dept.parentId
        } else {
          break
        }
      }
      titleDepartments.push(...pathDepts)
    }
    
    // 获取当前层级的子部门
    const childDepartments = allDepts
      .filter(d => (d.parentId || 0) === parentId)
      .map(item => ({
        id: item.id,
        departmentName: item.deptName,
        parentId: item.parentId
      }))
    
    // 只有进入具体部门后才获取员工
    let employees = []
    if (parentId > 0) {
      try {
        const userRes = await request.get(`/system/user/oa/depts/${parentId}/users`)
        const users = userRes.data || []
        employees = users.map(item => ({
          id: item.id,
          username: item.username,
          employeeName: item.realName || item.username,
          departmentNames: item.deptName || '',
          email: item.email || '',
          phone: item.phone || '',
          exists: item.exists || false
        }))
      } catch (e) {
        console.error('获取员工失败:', e)
      }
    }
    
    return {
      data: {
        titleDepartments,
        childDepartments,
        employees
      }
    }
  } catch (e) {
    console.error('获取部门失败:', e)
    return {
      data: {
        titleDepartments: [],
        childDepartments: [],
        employees: []
      }
    }
  }
}

/**
 * 获取用户列表（搜索）
 */
export async function getEmployees(data) {
  try {
    const res = await request.get('/system/user/oa/users')
    let users = res.data || []
    
    // 前端搜索过滤
    if (data?.searchName) {
      const keyword = data.searchName.toLowerCase()
      users = users.filter(u => 
        (u.realName && u.realName.toLowerCase().includes(keyword)) ||
        (u.username && u.username.toLowerCase().includes(keyword))
      )
    }
    
    const list = users.map(item => ({
      id: item.id,
      username: item.username,
      employeeName: item.realName || item.username,
      departmentNames: item.deptName || '',
      email: item.email || '',
      phone: item.phone || '',
      exists: item.exists || false
    }))
    return { data: { list } }
  } catch (e) {
    console.error('搜索员工失败:', e)
    return { data: { list: [] } }
  }
}

// 递归展平部门树
function flattenDeptTree(tree, result = []) {
  for (const dept of tree) {
    result.push({
      id: dept.id,
      deptName: dept.deptName,
      parentId: dept.parentId || 0
    })
    if (dept.children && dept.children.length > 0) {
      flattenDeptTree(dept.children, result)
    }
  }
  return result
}
