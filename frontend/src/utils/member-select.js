import { createApp, h, ref } from 'vue'
import ElementPlus from 'element-plus'
import MemberSelectDialog from '@/components/member-select/dialog/employeesDialog.vue'
import 'element-plus/dist/index.css'

/**
 * 选择成员 API
 * 通过调用此函数打开成员选择弹窗，返回选中的成员列表
 * 
 * @param {Object} options - 配置选项
 * @param {boolean} options.multiple - 是否多选，默认 true
 * @param {boolean} options.onlySystemUsers - 是否只显示系统用户，默认 true
 * @returns {Promise<Array>} - 选中的成员列表
 * 
 * @example
 * // 多选模式
 * const members = await selectMembers({ multiple: true })
 * console.log(members) // [{ id, username, realName, email, phone, deptName }, ...]
 * 
 * // 单选模式
 * const [member] = await selectMembers({ multiple: false })
 * console.log(member) // { id, username, realName, email, phone, deptName }
 */
export function selectMembers(options = {}) {
  const {
    multiple = true,
    onlySystemUsers = true
  } = options

  return new Promise((resolve, reject) => {
    // 创建挂载容器
    const container = document.createElement('div')
    document.body.appendChild(container)

    // 控制弹窗可见性
    const visible = ref(true)

    // 清理函数
    const cleanup = () => {
      app.unmount()
      document.body.removeChild(container)
    }

    // 处理确认
    const handleChange = (selectedList) => {
      // 转换数据格式
      const members = selectedList.map(item => ({
        id: item.id,
        username: item.username || item.employeeName,
        realName: item.employeeName || item.realName,
        email: item.email || '',
        phone: item.phone || '',
        deptName: item.departmentNames || item.deptName || ''
      }))
      cleanup()
      resolve(members)
    }

    // 处理关闭（取消）
    const handleClose = () => {
      cleanup()
      resolve([]) // 取消时返回空数组
    }

    // 创建 Vue 应用
    const app = createApp({
      setup() {
        return () => h(MemberSelectDialog, {
          visible: visible.value,
          'onUpdate:visible': (val) => {
            visible.value = val
            if (!val) {
              handleClose()
            }
          },
          singleSelect: !multiple,
          onlySystemUsers: onlySystemUsers,
          onChange: handleChange // Vue 3 h函数中事件名用 onXxx 格式
        })
      }
    })

    // 使用 Element Plus
    app.use(ElementPlus)
    app.mount(container)
  })
}

/**
 * 选择单个成员 API（单选模式的快捷方式）
 * 
 * @param {Object} options - 配置选项
 * @param {boolean} options.onlySystemUsers - 是否只显示系统用户，默认 true
 * @returns {Promise<Object|null>} - 选中的成员，取消返回 null
 * 
 * @example
 * const member = await selectMember()
 * if (member) {
 *   console.log(member.realName)
 * }
 */
export async function selectMember(options = {}) {
  const members = await selectMembers({ ...options, multiple: false })
  return members.length > 0 ? members[0] : null
}

export default {
  selectMembers,
  selectMember
}
