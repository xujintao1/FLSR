<template>
  <el-dialog title="选择部门" v-model="visibleDialog" :width="600" append-to-body class="dept_select_dialog">
    <div class="dept_body">
      <div class="dept_tree">
        <input type="text" placeholder="搜索部门" v-model="searchVal" @input="onSearch">
        <p class="ellipsis tree_nav" v-if="!searchVal">
          <span @click="loadDepts(0)" class="ellipsis">全部</span>
          <span v-for="(item, index) in titleDepartments" class="ellipsis" 
            :key="index" @click="loadDepts(item.id)">{{ item.departmentName || item.deptName }}</span>   
        </p>
        <ul class="dept-list">
          <li v-for="item in filteredDepts" :key="item.id" class="dept-item" @click.stop>
            <el-checkbox 
              :model-value="isSelected(item)"
              @change="toggleSelect(item)"
            >
              <span class="dept-icon">📁</span>
              <span class="dept-name">{{ item.departmentName || item.deptName }}</span>
            </el-checkbox>
            <span class="dept-arrow" @click="loadDepts(item.id)" v-if="hasChildren(item)">›</span>
          </li>
          <li v-if="filteredDepts.length === 0" class="empty-tip">暂无数据</li>
        </ul>
      </div>
      <div class="dept_result">
        <div class="result-header">
          <span>已选部门</span>
          <span class="clear-btn" @click="clearAll" v-if="selectedDepts.length">清空</span>
        </div>
        <ul class="result-list">
          <li v-for="item in selectedDepts" :key="item.id">
            <span class="dept-icon">📁</span>
            <span class="dept-name">{{ item.departmentName || item.deptName }}</span>
            <span class="close-btn" @click="removeSelect(item)">×</span>
          </li>
        </ul>
        <div class="result-footer">共 {{ selectedDepts.length }} 个部门</div>
      </div>
    </div>
    <template #footer>
      <el-button @click="closeDialog">取 消</el-button>
      <el-button type="primary" @click="saveDialog">确 定</el-button>
    </template>     
  </el-dialog>
</template>

<script setup>
import { computed, watch, ref } from 'vue'
import { getDepartments, flattenDeptTree, getDeptTree } from '../api'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  singleSelect: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:visible', 'change'])

const visibleDialog = computed({
  get() { return props.visible },
  set() { closeDialog() }
})

const searchVal = ref('')
const titleDepartments = ref([])
const childDepartments = ref([])
const allDepts = ref([])
const selectedDepts = ref([])
const currentParentId = ref(0)

const filteredDepts = computed(() => {
  if (!searchVal.value) {
    return childDepartments.value
  }
  const keyword = searchVal.value.toLowerCase()
  return allDepts.value.filter(d => 
    (d.deptName && d.deptName.toLowerCase().includes(keyword)) ||
    (d.departmentName && d.departmentName.toLowerCase().includes(keyword))
  )
})

const hasChildren = (dept) => {
  return allDepts.value.some(d => d.parentId === dept.id)
}

const isSelected = (item) => {
  return selectedDepts.value.some(d => d.id === item.id)
}

const toggleSelect = (item) => {
  if (props.singleSelect) {
    selectedDepts.value = [item]
  } else {
    const idx = selectedDepts.value.findIndex(d => d.id === item.id)
    if (idx > -1) {
      selectedDepts.value.splice(idx, 1)
    } else {
      selectedDepts.value.push(item)
    }
  }
}

const removeSelect = (item) => {
  const idx = selectedDepts.value.findIndex(d => d.id === item.id)
  if (idx > -1) {
    selectedDepts.value.splice(idx, 1)
  }
}

const clearAll = () => {
  selectedDepts.value = []
}

const loadDepts = async (parentId = 0) => {
  currentParentId.value = parentId
  const result = await getDepartments(parentId)
  titleDepartments.value = result.titleDepartments
  childDepartments.value = result.childDepartments
  allDepts.value = result.allDepts
}

const onSearch = () => {
  // 搜索时已通过 computed 自动过滤
}

watch(() => props.visible, async (val) => {
  if (val) {
    searchVal.value = ''
    selectedDepts.value = []
    await loadDepts(0)
  }
}, { immediate: true })

const closeDialog = () => {
  emit('update:visible', false)
}

const saveDialog = () => {
  emit('change', [...selectedDepts.value])
  closeDialog()
}
</script>

<style lang="scss">
.dept_select_dialog {
  .dept_body {
    border: 1px solid #f5f5f5;
    height: 460px;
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
  
  .dept_tree {
    padding: 10px 12px 0 8px;
    width: 280px;
    height: 100%;
    border-right: 1px solid #f5f5f5;
    box-sizing: border-box;
    
    input {
      padding-left: 30px;
      width: 100%;
      height: 30px;
      font-size: 12px;
      border-radius: 2px;
      border: 1px solid #d5dadf;
      background: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='14' height='14' viewBox='0 0 24 24' fill='none' stroke='%23999' stroke-width='2'%3E%3Ccircle cx='11' cy='11' r='8'/%3E%3Cpath d='m21 21-4.35-4.35'/%3E%3C/svg%3E") no-repeat 10px center;
      background-size: 14px 14px;
      margin-bottom: 10px;
      box-sizing: border-box;
      
      &:focus {
        outline: none;
        border-color: #409eff;
      }
    }
  }
  
  .dept-list {
    height: 380px;
    overflow-y: auto;
    margin: 0;
    padding: 0;
    list-style: none;
    
    .dept-item {
      padding: 8px 10px;
      display: flex;
      align-items: center;
      cursor: pointer;
      
      &:hover {
        background: #f5f7fa;
      }
      
      .el-checkbox {
        flex: 1;
      }
      
      .dept-icon {
        margin-right: 5px;
      }
      
      .dept-name {
        color: #333;
      }
      
      .dept-arrow {
        color: #409eff;
        font-size: 18px;
        padding: 0 8px;
        cursor: pointer;
        
        &:hover {
          color: #66b1ff;
        }
      }
    }
    
    .empty-tip {
      padding: 20px;
      text-align: center;
      color: #999;
    }
  }
  
  .dept_result {
    flex: 1;
    display: flex;
    flex-direction: column;
    
    .result-header {
      padding: 10px 15px;
      border-bottom: 1px solid #f5f5f5;
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 14px;
      
      .clear-btn {
        color: #409eff;
        cursor: pointer;
        font-size: 12px;
        
        &:hover {
          color: #66b1ff;
        }
      }
    }
    
    .result-list {
      flex: 1;
      overflow-y: auto;
      margin: 0;
      padding: 0;
      list-style: none;
      
      li {
        padding: 8px 15px;
        display: flex;
        align-items: center;
        
        .dept-icon {
          margin-right: 5px;
        }
        
        .dept-name {
          flex: 1;
          color: #333;
        }
        
        .close-btn {
          color: #999;
          cursor: pointer;
          font-size: 16px;
          
          &:hover {
            color: #f56c6c;
          }
        }
      }
    }
    
    .result-footer {
      padding: 10px 15px;
      border-top: 1px solid #f5f5f5;
      font-size: 12px;
      color: #999;
      text-align: center;
    }
  }
  
  .ellipsis {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}
</style>
