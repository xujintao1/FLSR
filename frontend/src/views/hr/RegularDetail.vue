<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <el-button @click="goBack" :icon="ArrowLeft">返回</el-button>
          <span class="title">转正申请</span>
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
            <el-form-item label="试用期结束">
              <el-date-picker v-model="form.probationEndDate" type="date" disabled style="width: 100%" value-format="YYYY-MM-DD" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="申请转正日期" prop="applyDate">
              <el-date-picker v-model="form.applyDate" type="date" placeholder="选择日期" style="width: 100%" value-format="YYYY-MM-DD" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">试用期总结</el-divider>
        <el-form-item label="自我评价" prop="selfEvaluation">
          <el-input v-model="form.selfEvaluation" type="textarea" :rows="4" placeholder="请对试用期工作表现进行自我评价" />
        </el-form-item>
        <el-form-item label="工作内容总结" prop="workSummary">
          <el-input v-model="form.workSummary" type="textarea" :rows="4" placeholder="请总结试用期内的主要工作内容" />
        </el-form-item>
        <el-form-item label="工作成果">
          <el-input v-model="form.achievements" type="textarea" :rows="3" placeholder="请列举试用期内取得的主要工作成果" />
        </el-form-item>
        <el-form-item label="改进计划">
          <el-input v-model="form.improvements" type="textarea" :rows="3" placeholder="请说明后续工作的改进计划和目标" />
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
  candidateId: null,
  employeeId: null,
  employeeName: '',
  deptId: null,
  deptName: '',
  positionName: '',
  entryDate: null,
  probationEndDate: null,
  applyDate: null,
  selfEvaluation: '',
  workSummary: '',
  achievements: '',
  improvements: '',
  deptOpinion: '',
  hrOpinion: '',
  status: 'draft'
})

const rules = {
  applyDate: [{ required: true, message: '请选择申请转正日期', trigger: 'change' }],
  selfEvaluation: [{ required: true, message: '请填写自我评价', trigger: 'blur' }],
  workSummary: [{ required: true, message: '请填写工作内容总结', trigger: 'blur' }]
}

const canEditDeptOpinion = computed(() => false) // 根据权限判断
const canEditHrOpinion = computed(() => false) // 根据权限判断

const goBack = () => {
  router.push('/hr/recruit?step=6')
}

const loadCandidate = async (candidateId) => {
  try {
    const res = await request.get(`/recruit/candidate/${candidateId}`)
    if (res.data) {
      form.candidateId = res.data.id
      form.employeeName = res.data.name || ''
      form.positionName = res.data.applyPosition || ''
    }
  } catch (e) {
    console.error(e)
  }
}

const loadRegularApply = async (candidateId) => {
  try {
    const res = await request.get(`/recruit/regular/${candidateId}`)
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
      await request.put('/recruit/regular', form)
      savedData = form
    } else {
      const res = await request.post('/recruit/regular', form)
      savedData = res.data || form
    }
    
    // 发起OA转正审批流程
    try {
      await request.post('/hr/workflow/start', {
        workflowType: 'regular',
        employeeId: form.employeeId || savedData.employeeId,
        employeeNo: currentUser.value?.empNo || '',
        employeeName: currentUser.value?.name || '',
        departmentName: currentUser.value?.deptName || '',
        // 表单数据
        selfEvaluation: form.selfEvaluation,
        workSummary: form.workSummary,
        achievements: form.achievements,
        improvements: form.improvements,
        applyDate: form.applyDate,
        probationEndDate: form.probationEndDate,
        deptName: form.deptName,
        positionName: form.positionName,
        entryDate: form.entryDate,
        name: form.employeeName
      })
      ElMessage.success('转正申请已提交，等待OA审批')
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
  const candidateId = route.query.candidateId
  if (candidateId) {
    await loadCandidate(candidateId)
    await loadRegularApply(candidateId)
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
