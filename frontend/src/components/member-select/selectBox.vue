<template>
  <ul class="select-box">
    <template v-for="(elem, i) in list" :key="i">
      <template v-if="elem.type === 'department'">
        <li v-for="item in elem.data" :key="item.id" class="dept-item" @click="elem.next(item)">
          <span class="icon-dept">📁</span>
          <span class="dept-name">{{item.departmentName || item.deptName || item.name}}</span>
          <span class="dept-arrow">›</span>
        </li>
      </template>
      <template v-if="elem.type === 'employee'">
        <li v-for="item in elem.data" :key="item.id" class="check_box" :class="{disabled: elem.isDisabled ? elem.isDisabled(item) : false}">
          <el-checkbox 
            :model-value="elem.isActive(item)"
            @change="elem.change(item)"
            :disabled="elem.isDisabled ? elem.isDisabled(item) : false"
            :title="item.departmentNames || item.deptName"
          >
            {{item.employeeName || item.nickName || item.username || item.name}}
            <span v-if="item.exists && !elem.onlySystemUsers" class="exists-tag">已添加</span>
          </el-checkbox>
        </li>
      </template>
    </template>
  </ul>
</template>
<script setup>
defineProps({
  list: {
    type: Array,
    default: () => []
  }
})
</script>
<style lang="scss" scoped>
.select-box {
  height: 420px;
  overflow-y: auto;
  margin: 0;
  padding: 0;
  list-style: none;

  li {
    padding: 8px 10px;
    display: flex;
    align-items: center;

    &:hover {
      background: #f5f7fa;
    }

    .icon-dept {
      margin-right: 5px;
    }
    
    &.dept-item {
      cursor: pointer;
      
      .dept-name {
        flex: 1;
        color: #409eff;
      }
      
      .dept-arrow {
        color: #c0c4cc;
        font-size: 18px;
      }
      
      &:hover {
        background: #ecf5ff;
      }
    }
    
    &.disabled {
      opacity: 0.6;
    }
    
    .exists-tag {
      font-size: 12px;
      color: #909399;
      margin-left: 8px;
    }
  }
}
</style>
