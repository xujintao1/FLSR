<template>
   <el-dialog title="选择成员" v-model="visibleDialog" :width="600" append-to-body class="promoter_person">
      <div class="person_body clear">
          <div class="person_tree l">
              <input type="text" placeholder="搜索成员" v-model="searchVal" @input="getDebounceData($event)">
              <p class="ellipsis tree_nav" v-if="!searchVal">
                  <span @click="getDepartmentList(0)" class="ellipsis">全部</span>
                  <span v-for="(item,index) in departments.titleDepartments" class="ellipsis" 
                  :key="index+'a'" @click="getDepartmentList(item.id)">{{item.departmentName || item.deptName || item.name}}</span>   
              </p>
              <!-- 全选按钮 -->
              <div class="select-all-bar" v-if="currentEmployees.length > 0">
                <el-checkbox v-model="isAllSelected" :indeterminate="isIndeterminate" @change="toggleSelectAll">全选当前页 ({{currentEmployees.length}}人)</el-checkbox>
              </div>
              <selectBox :list="list"/>
          </div>
          <selectResult :total="total" @del="delList" :list="resList"/>
      </div>
      <template #footer>
          <el-button @click="closeDialog">取 消</el-button>
          <el-button type="primary" @click="saveDialog">确 定</el-button>
      </template>     
  </el-dialog>
</template>

<script setup>
import selectBox from '../selectBox.vue';
import selectResult from '../selectResult.vue';
import { computed, watch, ref } from 'vue';
import { departments, getDebounceData, getDepartmentList, searchVal } from './common'
import $func from '../utils.js'

let props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  data:{
    type: Array,
    default: ()=> []
  },
  isDepartment: {
    type: Boolean,
    default: false
  },
  // 只显示已添加到系统用户管理中的人员
  onlySystemUsers: {
    type: Boolean,
    default: false
  },
  // 单选模式
  singleSelect: {
    type: Boolean,
    default: false
  }
});
let emits = defineEmits(['update:visible', 'change'])
let visibleDialog = computed({
  get(){
    return props.visible
  },
  set(){
    closeDialog()
  }
});
let checkedDepartmentList = ref([])
let checkedEmployessList = ref([])

// 点击部门名称进入该部门（不再支持部门复选框，使用“全选当前页”替代）
const toggleDeptEmployees = (dept) => {
  // 直接进入该部门，用户可以用“全选当前页”来选择该部门的员工
  getDepartmentList(dept.id)
}

let list = computed(()=> {
  // 获取所有员工（不再过滤）
  let employees = departments.value.employees || []
  
  return [{
    isDepartment: props.isDepartment,
    type: 'department', 
    data: departments.value.childDepartments, 
    isActive: (item)=> $func.toggleClass(checkedDepartmentList.value, item),
    change: (item)=> toggleDeptEmployees(item),
    next: (item)=> getDepartmentList(item.id)
  },{
    type: 'employee', 
    data: employees,
    onlySystemUsers: props.onlySystemUsers,
    isActive: (item)=> $func.toggleClass(checkedEmployessList.value, item),
    isDisabled: (item)=> {
      // 不禁用任何用户，允许选择所有 OA 用户
      return false
    },
    change: (item)=> {
      // 允许选择任何用户
      if (props.singleSelect) {
        // 单选模式
        checkedEmployessList.value = [item]
      } else {
        $func.toChecked(checkedEmployessList.value, item)
      }
    },
  }]
})
let resList = computed(()=>{
  let data = [{
    type: 'employee', 
    data: checkedEmployessList.value, 
    cancel: (item)=> $func.removeEle(checkedEmployessList.value, item)
  }]
  if(props.isDepartment){
    data.unshift({
      type: 'department',
      data: checkedDepartmentList.value,
      cancel: (item)=> $func.removeEle(checkedDepartmentList.value, item)
    })
  }
  return data
})
watch(()=> props.visible, (val)=>{
  if(val){
    getDepartmentList();
    searchVal.value = "";
    checkedEmployessList.value = [];
    checkedDepartmentList.value = [];
  }
}, { immediate: true })

const closeDialog = ()=> {
  emits('update:visible', false)
}

// 只统计员工数量（不统计部门）
let total = computed(()=> checkedEmployessList.value.length)

// 当前页面的员工列表（过滤后）
let currentEmployees = computed(() => {
  let employees = departments.value.employees || []
  if (props.onlySystemUsers) {
    employees = employees.filter(emp => emp.exists === true || emp.exists === 'true')
  }
  return employees
})

// 是否全选
let isAllSelected = computed({
  get() {
    if (currentEmployees.value.length === 0) return false
    return currentEmployees.value.every(emp => 
      checkedEmployessList.value.some(selected => selected.id === emp.id)
    )
  },
  set() {}
})

// 是否半选
let isIndeterminate = computed(() => {
  if (currentEmployees.value.length === 0) return false
  const selectedCount = currentEmployees.value.filter(emp => 
    checkedEmployessList.value.some(selected => selected.id === emp.id)
  ).length
  return selectedCount > 0 && selectedCount < currentEmployees.value.length
})

// 全选/取消全选
const toggleSelectAll = (checked) => {
  if (checked) {
    // 添加当前页所有员工
    currentEmployees.value.forEach(emp => {
      if (!checkedEmployessList.value.some(selected => selected.id === emp.id)) {
        checkedEmployessList.value.push(emp)
      }
    })
  } else {
    // 移除当前页所有员工
    currentEmployees.value.forEach(emp => {
      const idx = checkedEmployessList.value.findIndex(selected => selected.id === emp.id)
      if (idx > -1) {
        checkedEmployessList.value.splice(idx, 1)
      }
    })
  }
}

let saveDialog = ()=> {
  // 返回选中的员工列表
  emits('change', [...checkedEmployessList.value])
  closeDialog()
}
const delList = ()=> {
  checkedDepartmentList.value = [];
  checkedEmployessList.value = []
}
</script>
<style lang="scss">
.promoter_person {
  .person_body {
    border: 1px solid #f5f5f5;
    height: 500px;
    display: flex;
  }
  .tree_nav span {
    display: inline-block;
    padding-right: 10px;
    margin-right: 5px;
    color: #38adff;
    font-size: 12px;
    cursor: pointer;
  }
  .tree_nav span::after {
    content: '>';
    margin-left: 5px;
    color: #999;
  }
  .tree_nav span:last-of-type::after {
    content: '';
  }
  .person_tree {
    padding: 10px 12px 0 8px;
    width: 280px;
    height: 100%;
    border-right: 1px solid #f5f5f5;
  }
  .person_tree input {
    padding-left: 30px;
    width: 100%;
    height: 30px;
    font-size: 12px;
    border-radius: 2px;
    border: 1px solid #d5dadf;
    background: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='14' height='14' viewBox='0 0 24 24' fill='none' stroke='%23999' stroke-width='2'%3E%3Ccircle cx='11' cy='11' r='8'/%3E%3Cpath d='m21 21-4.35-4.35'/%3E%3C/svg%3E") no-repeat 10px center;
    background-size: 14px 14px;
    margin-bottom: 14px;
    box-sizing: border-box;
  }
  .person_tree input:focus {
    outline: none;
    border-color: #409eff;
  }
  .select-all-bar {
    padding: 8px 0;
    border-bottom: 1px solid #f5f5f5;
    margin-bottom: 5px;
  }
  .clear {
    overflow: hidden;
  }
  .l {
    float: left;
  }
  .ellipsis {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}
</style>
