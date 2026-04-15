<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <el-button @click="goBack" :icon="ArrowLeft">返回</el-button>
          <span class="title">离职申请</span>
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
            <el-form-item label="申请日期" prop="applyDate">
              <el-date-picker v-model="form.applyDate" type="date" placeholder="选择日期" style="width: 100%" value-format="YYYY-MM-DD" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="期望离职日期" prop="expectedLeaveDate">
              <el-date-picker v-model="form.expectedLeaveDate" type="date" placeholder="选择日期" style="width: 100%" value-format="YYYY-MM-DD" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">离职信息</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="离职类型" prop="resignType">
              <el-select v-model="form.resignType" placeholder="请选择" style="width: 100%">
                <el-option label="主动离职" value="voluntary" />
                <el-option label="辞退" value="dismissal" />
                <el-option label="合同到期" value="contract_end" />
                <el-option label="退休" value="retirement" />
                <el-option label="其他" value="other" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="工作交接人">
              <el-input v-model="form.handoverTo" placeholder="请输入交接人姓名" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="离职原因" prop="resignReason">
          <el-input v-model="form.resignReason" type="textarea" :rows="4" placeholder="请详细说明离职原因" />
        </el-form-item>

        <el-divider content-position="left">工作交接</el-divider>
        <el-form-item label="交接状态">
          <el-radio-group v-model="form.handoverStatus">
            <el-radio label="pending">待交接</el-radio>
            <el-radio label="in_progress">交接中</el-radio>
            <el-radio label="completed">已完成</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="交接事项">
          <div class="handover-items">
            <el-checkbox-group v-model="handoverItems">
              <el-checkbox label="工作文档交接">工作文档交接</el-checkbox>
              <el-checkbox label="项目交接">项目交接</el-checkbox>
              <el-checkbox label="客户资源交接">客户资源交接</el-checkbox>
              <el-checkbox label="办公设备归还">办公设备归还</el-checkbox>
              <el-checkbox label="门禁卡/工牌归还">门禁卡/工牌归还</el-checkbox>
              <el-checkbox label="财务结算">财务结算</el-checkbox>
              <el-checkbox label="社保公积金转移">社保公积金转移</el-checkbox>
            </el-checkbox-group>
          </div>
        </el-form-item>

        <!-- 审批流程预览 -->
        <ApprovalFlowPreview 
          :process-key="oaProcessKey" 
          :form-data="approvalFormData"
          :show-detail="true"
        />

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
import { ref, reactive, onMounted, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import request from '@/utils/request'
import ApprovalFlowPreview from '@/components/workflow/ApprovalFlowPreview.vue'
import { useUserStore } from '@/utils/store'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const currentUser = computed(() => userStore.user)

const formRef = ref(null)
const submitting = ref(false)
const handoverItems = ref([])
const oaProcessKey = ref('PROC-KG3NSXH0HRXVARZBOSTS3Y8G8QY6PS') // 离职流程的OA流程标识

// 用于审批流匹配的表单数据
const approvalFormData = computed(() => ({
  resignType: form.resignType,
  deptName: form.deptName,
  employeeName: form.employeeName
}))

const form = reactive({
  id: null,
  candidateId: null,
  employeeId: null,
  employeeName: '',
  deptId: null,
  deptName: '',
  positionName: '',
  entryDate: null,
  applyDate: null,
  expectedLeaveDate: null,
  resignType: 'voluntary',
  resignReason: '',
  handoverTo: '',
  handoverStatus: 'pending',
  handoverItems: '',
  deptOpinion: '',
  hrOpinion: '',
  status: 'draft'
})

const rules = {
  applyDate: [{ required: true, message: '请选择申请日期', trigger: 'change' }],
  expectedLeaveDate: [{ required: true, message: '请选择期望离职日期', trigger: 'change' }],
  resignType: [{ required: true, message: '请选择离职类型', trigger: 'change' }],
  resignReason: [{ required: true, message: '请填写离职原因', trigger: 'blur' }]
}

const canEditDeptOpinion = computed(() => false)
const canEditHrOpinion = computed(() => false)

watch(handoverItems, (val) => {
  form.handoverItems = JSON.stringify(val)
})

const goBack = () => {
  router.push('/hr/recruit?step=9')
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

const loadResignApply = async (candidateId) => {
  try {
    const res = await request.get(`/recruit/resign/${candidateId}`)
    if (res.data) {
      Object.assign(form, res.data)
      if (res.data.handoverItems) {
        try {
          handoverItems.value = JSON.parse(res.data.handoverItems)
        } catch (e) {
          handoverItems.value = []
        }
      }
    }
  } catch (e) {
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
      await request.put('/recruit/resign', form)
      savedData = form
    } else {
      const res = await request.post('/recruit/resign', form)
      savedData = res.data
    }
    
    // 发起OA离职审批流程
    try {
      await request.post('/hr/workflow/start', {
        workflowType: 'resign',
        employeeId: form.employeeId || savedData.employeeId,
        employeeNo: currentUser.value?.empNo || '',
        employeeName: currentUser.value?.name || '',
        departmentName: currentUser.value?.deptName || '',
        // 表单数据
        resignType: form.resignType,
        resignReason: form.resignReason,
        expectedLeaveDate: form.expectedLeaveDate,
        applyDate: form.applyDate,
        handoverTo: form.handoverTo,
        handoverStatus: form.handoverStatus,
        handoverItems: form.handoverItems,
        deptName: form.deptName,
        positionName: form.positionName,
        entryDate: form.entryDate,
        name: form.employeeName
      })
      ElMessage.success('离职申请已提交，等待OA审批')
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
    await loadResignApply(candidateId)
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
.handover-items {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}
</style>
