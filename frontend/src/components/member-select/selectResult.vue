<template>
  <div class="select-result l">
    <p class="clear">已选（{{total}}）
        <a @click="emits('del')">清空</a>
    </p>
    <ul>
        <template v-for="({type, data, cancel}) in list" :key="type">
          <template v-if="type === 'department'">
            <li v-for="item in data" :key="item.id">
                <span class="icon">📁</span>
                <span>{{item.departmentName || item.deptName || item.name}}</span>
                <span class="close-btn" @click="cancel(item)">×</span>
            </li>
          </template>
          <template v-if="type === 'employee'">
            <li v-for="item in data" :key="item.id">
                <span>{{item.employeeName || item.nickName || item.username || item.name}}</span>
                <span class="close-btn" @click="cancel(item)">×</span>
            </li>
          </template>
        </template>
    </ul>
  </div>
</template>
<script setup>
defineProps({
  total: {
    type: Number,
    default: 0
  },
  list: {
    type: Array,
    default: () => []
  }
})
let emits = defineEmits(['del'])
</script>

<style lang="scss" scoped>
.select-result {
  width: 276px;
  height: 100%;
  font-size: 12px;

  ul {
    height: 460px;
    overflow-y: auto;
    margin: 0;
    padding: 0;
    list-style: none;

    li {
      margin: 11px 26px 13px 19px;
      line-height: 17px;
      display: flex;
      align-items: center;

      span {
        vertical-align: middle;
      }

      .icon {
        margin-right: 5px;
      }

      .close-btn {
        margin-left: auto;
        cursor: pointer;
        color: #999;
        font-size: 16px;
        &:hover {
          color: #f56c6c;
        }
      }
    }
  }

  p {
    padding-left: 19px;
    padding-right: 20px;
    line-height: 37px;
    border-bottom: 1px solid #f2f2f2;
    margin: 0;

    a {
      float: right;
      color: #3296fa;
      cursor: pointer;
    }
  }
}
</style>
