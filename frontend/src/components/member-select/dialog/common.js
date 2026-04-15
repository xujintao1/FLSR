import { getDepartments, getEmployees } from '../api.js'
import $func from '../utils.js'
import { ref } from 'vue'

export let searchVal = ref('')
export let departments = ref({
  titleDepartments: [],
  childDepartments: [],
  employees: [],
})

export let getDepartmentList = async (parentId = 0) => {
  try {
    let res = await getDepartments({ parentId })
    let data = res.data || {}
    departments.value = {
      titleDepartments: data.titleDepartments || [],
      childDepartments: data.childDepartments || [],
      employees: data.employees || []
    }
  } catch (e) {
    console.error('获取部门列表失败:', e)
    departments.value = {
      titleDepartments: [],
      childDepartments: [],
      employees: []
    }
  }
}

export let getDebounceData = (event) => {
  $func.debounce(async () => {
    if (event.target.value) {
      let data = {
        searchName: event.target.value,
        pageNum: 1,
        pageSize: 30
      }
      departments.value.childDepartments = [];
      try {
        let res = await getEmployees(data)
        departments.value.employees = res.data?.list || []
      } catch (e) {
        console.error('搜索员工失败:', e)
        departments.value.employees = []
      }
    } else {
      await getDepartmentList();
    }
  })()
}
