<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <el-button @click="goBack" :icon="ArrowLeft">返回</el-button>
          <span class="title">续签申请</span>
          <div>
            <el-button type="primary" @click="handleSubmit" :loading="submitting">
              {{ form.id ? '保存' : '提交申请' }}
            </el-button>
          </div>
        </div>
      </template>

      <el-form :model="form" label-width="120px" :rules="rules" ref="formRef">
        <el-divider content-position="left">基本信息</el-divider>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="员工姓名">
              <el-input v-model="form.employeeName" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="所属部门">
              <el-input v-model="form.deptName" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="岗位名称">
              <el-input v-model="form.positionName" disabled />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="入职日期">
              <el-date-picker v-model="form.entryDate" type="date" disabled style="width: 100%" value-format="YYYY-MM-DD" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="合同到期日">
              <el-date-picker v-model="form.contractEndDate" type="date" disabled style="width: 100%" value-format="YYYY-MM-DD" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="申请日期" prop="applyDate">
              <el-date-picker v-model="form.applyDate" type="date" placeholder="选择日期" style="width: 100%" value-format="YYYY-MM-DD" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">续签信息</el-divider>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="续签期限" prop="renewDuration">
              <el-select v-model="form.renewDuration" placeholder="请选择" style="width: 100%">
                <el-option label="1年" :value="1" />
                <el-option label="2年" :value="2" />
                <el-option label="3年" :value="3" />
                <el-option label="无固定期限" :value="0" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="新合同到期日" prop="newContractEndDate">
              <el-date-picker v-model="form.newContractEndDate" type="date" placeholder="选择日期" style="width: 100%" value-format="YYYY-MM-DD" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="续签说明" prop="reason">
          <el-input v-model="form.reason" type="textarea" :rows="4" placeholder="请说明续签原因及工作表现" />
        </el-form-item>

        <el-divider content-position="left">审批意见</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="部门意见">
              <el-input v-model="form.deptOpinion" type="textarea" :rows="3" placeholder="部门负责人填写" :disabled="!canEditDeptOpinion" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="HR意见">
              <el-input v-model="form.hrOpinion" type="textarea" :rows="3" placeholder="HR填写" :disabled="!canEditHrOpinion" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { useUserStore } from '@/utils/store'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const currentUser = computed(() => userStore.user)

const formRef = ref(null)
const submitting = ref(false)

const form = reactive({
  id: null,
  employeeId: null,
  employeeName: '',
  deptId: null,
  deptName: '',
  positionName: '',
  entryDate: null,
  contractEndDate: null,
  applyDate: null,
  renewDuration: 1,
  newContractEndDate: null,
  reason: '',
  deptOpinion: '',
  hrOpinion: '',
  status: 'draft'
})

const rules = {
  applyDate: [{ required: true, message: '请选择申请日期', trigger: 'change' }],
  renewDuration: [{ required: true, message: '请选择续签期限', trigger: 'change' }],
  newContractEndDate: [{ required: true, message: '请选择新合同到期日', trigger: 'change' }],
  reason: [{ required: true, message: '请填写续签说明', trigger: 'blur' }]
}

const canEditDeptOpinion = computed(() => false)
const canEditHrOpinion = computed(() => false)

const goBack = () => {
  router.push('/hr/workflow/renew')
}

const loadEmployee = async (employeeId) => {
  try {
    const res = await request.get(`/employee/${employeeId}`)
    if (res.data) {
      form.employeeId = res.data.id
      form.employeeName = res.data.name || ''
      form.deptName = res.data.deptName || ''
      form.positionName = res.data.position || ''
      form.entryDate = res.data.entryDate || null
      form.contractEndDate = res.data.contractEnd || null
    }
  } catch (e) {
    console.error(e)
  }
}

const loadRenewalApply = async (id) => {
  try {
    const res = await request.get(`/hr/renewal/${id}`)
    if (res.data) {
      Object.assign(form, res.data)
    }
  } catch (e) {
    // 没有记录，使用默认值
    const today = new Date()
    form.applyDate = today.toISOString().split('T')[0]
  }
}

const handleSubmit = async () => {
  await formRef.value.validate()
  submitting.value = true
  try {
    let savedData
    if (form.id) {
      await request.put('/hr/renewal', form)
      savedData = form
    } else {
      const res = await request.post('/hr/renewal', form)
      savedData = res.data || form
    }
    
    // 发起OA续签审批流程
    try {
      await request.post('/hr/workflow/start', {
        workflowType: 'renewal',
        employeeId: form.employeeId,
        employeeNo: currentUser.value?.empNo || '',
        employeeName: currentUser.value?.name || '',
        departmentName: currentUser.value?.deptName || '',
        // 表单数据
        newContractEndDate: form.newContractEndDate,
        renewDuration: form.renewDuration,
        reason: form.reason,
        applyDate: form.applyDate,
        contractEndDate: form.contractEndDate,
        deptName: form.deptName,
        positionName: form.positionName,
        entryDate: form.entryDate,
        name: form.employeeName
      })
      ElMessage.success('续签申请已提交，等待OA审批')
    } catch (workflowErr) {
      console.error('OA审批流程发起失败:', workflowErr)
      ElMessage.warning('申请已保存，但OA审批发起失败：' + (workflowErr.response?.data?.message || workflowErr.message))
    }
    
    goBack()
  } catch (e) {
    ElMessage.error('保存失败')
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  const employeeId = route.query.employeeId
  const id = route.query.id
  
  if (employeeId) {
    await loadEmployee(employeeId)
  }
  if (id) {
    await loadRenewalApply(id)
  } else {
    const today = new Date()
    form.applyDate = today.toISOString().split('T')[0]
  }
})
</script>

<style scoped>
.page-container {
  padding: 16px;
  background: #f5f7fa;
  min-height: calc(100vh - 32px);
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.card-header .title {
  font-size: 16px;
  font-weight: bold;
}
</style>
