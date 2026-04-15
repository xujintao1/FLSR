import request from '@/utils/request'

/**
 * 获取部门树
 */
export async function getDeptTree() {
  try {
    const res = await request.get('/system/user/oa/depts/tree')
    return res.data || []
  } catch (e) {
    console.error('获取部门树失败:', e)
    return []
  }
}

/**
 * 获取部门列表（扁平化）
 */
export async function getDeptList() {
  try {
    const res = await request.get('/system/dept/list')
    return res.data || []
  } catch (e) {
    console.error('获取部门列表失败:', e)
    return []
  }
}

/**
 * 递归展平部门树
 */
export function flattenDeptTree(tree, result = []) {
  for (const dept of tree) {
    result.push({
      id: dept.id,
      deptName: dept.deptName || dept.name || dept.departmentName,
      parentId: dept.parentId || 0
    })
    if (dept.children && dept.children.length > 0) {
      flattenDeptTree(dept.children, result)
    }
  }
  return result
}

/**
 * 获取子部门和当前层级路径
 */
export async function getDepartments(parentId = 0) {
  try {
    const tree = await getDeptTree()
    const allDepts = flattenDeptTree(tree)
    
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
        deptName: item.deptName,
        parentId: item.parentId
      }))
    
    return {
      titleDepartments,
      childDepartments,
      allDepts
    }
  } catch (e) {
    console.error('获取部门失败:', e)
    return {
      titleDepartments: [],
      childDepartments: [],
      allDepts: []
    }
  }
}
