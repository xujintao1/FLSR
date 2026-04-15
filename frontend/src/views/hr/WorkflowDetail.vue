<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <el-button @click="goBack" :icon="ArrowLeft">返回</el-button>
          <span class="title">{{ typeMap[workflowType] }}流程</span>
        </div>
      </template>

      <!-- 入职流程 -->
      <div v-if="workflowType === 'entry'" class="workflow-form" :class="{ 'view-mode': isViewMode }">
        <el-form ref="formRef" :model="form" :rules="entryRules" label-width="120px">
          <el-divider content-position="left">基本信息</el-divider>
          <!-- 第1行：人员类型 -->
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="人员类型" prop="staffType">
                <el-select v-model="form.staffType" placeholder="请选择人员类型" style="width: 100%">
                  <el-option label="集团公司及子公司经理级（含）以下其他人员" value="staff" />
                  <el-option label="集团公司及子公司（副）总监及以上，总经理、副总经理" value="manager" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 第2行：姓名、手机号码、入职日期 -->
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="姓名" prop="name">
                <el-input v-model="form.name" placeholder="请输入姓名" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="手机号码" prop="mobile">
                <el-input v-model="form.mobile" placeholder="请输入手机号码" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="入职日期" prop="entryDate">
                <el-date-picker v-model="form.entryDate" type="date" placeholder="选择入职日期" style="width: 100%" value-format="YYYY-MM-DD" @change="calcContractDates" />
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 第3行：入职项目、入职部门、入职岗位 -->
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="入职项目" prop="projectId">
                <el-tree-select v-model="form.projectId" :data="deptTree" :props="{ label: 'deptName', value: 'id', children: 'children' }" placeholder="请选择项目" style="width: 100%" filterable check-strictly />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="入职部门" prop="deptId">
                <el-tree-select v-model="form.deptId" :data="deptTree" :props="{ label: 'deptName', value: 'id', children: 'children' }" placeholder="请选择部门" style="width: 100%" filterable check-strictly />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="入职岗位" prop="positionName">
                <el-input v-model="form.positionName" placeholder="请选择岗位" readonly @click="openPositionDialog">
                  <template #append>
                    <el-button @click="openPositionDialog">...</el-button>
                  </template>
                </el-input>
              </el-form-item>
            </el-col>
          </el-row>

          <el-divider content-position="left">合同信息</el-divider>
          <!-- 第4行：合同编号、乙方、签订日期 -->
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="合同编号" prop="contractNo">
                <el-input v-model="form.contractNo" disabled />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="乙方">
                <el-input :value="form.name || '-'" disabled />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="签订日期" prop="signDate">
                <el-date-picker v-model="form.signDate" type="date" placeholder="选择签订日期" style="width: 100%" value-format="YYYY-MM-DD" />
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 第5行：合同期限类型、合同期限、试用期 -->
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="合同期限类型" prop="contractType">
                <el-select v-model="form.contractType" placeholder="请选择合同期限类型" style="width: 100%">
                  <el-option label="固定期限劳动合同" value="fixed" />
                  <el-option label="无固定期限劳动合同" value="indefinite" />
                  <el-option label="以完成一定工作任务为期限的劳动合同" value="task" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8" v-if="form.contractType === 'fixed'">
              <el-form-item label="合同期限" prop="contractDuration">
                <el-select v-model="form.contractDuration" placeholder="请选择合同期限" style="width: 100%" @change="calcContractDates">
                  <el-option label="3年" :value="3" />
                  <el-option label="5年" :value="5" />
                  <el-option label="10年" :value="10" />
                  <el-option label="长期" :value="99" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8" v-if="form.contractType === 'fixed'">
              <el-form-item label="试用期" prop="probationDuration">
                <el-select v-model="form.probationDuration" placeholder="请选择试用期" style="width: 100%" @change="calcContractDates">
                  <el-option label="3个月" :value="3" />
                  <el-option label="6个月" :value="6" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 第6行：根据合同类型显示不同内容 -->
          <el-row :gutter="20" v-if="form.contractType === 'fixed'">
            <el-col :span="12">
              <el-form-item label="有效期限" prop="contractPeriod">
                <div style="display: flex; align-items: center; gap: 8px;">
                  <el-date-picker v-model="form.contractPeriod" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" style="flex: 1" value-format="YYYY-MM-DD" />
                  <span class="period-text">{{ contractPeriodText }}</span>
                </div>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="试用期限" prop="probationPeriod">
                <div style="display: flex; align-items: center; gap: 8px;">
                  <el-date-picker v-model="form.probationPeriod" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" style="flex: 1" value-format="YYYY-MM-DD" />
                  <span class="period-text">{{ probationPeriodText }}</span>
                </div>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20" v-else-if="form.contractType === 'indefinite'">
            <el-col :span="12">
              <el-form-item label="有效期限" prop="indefiniteStartDate">
                <el-date-picker v-model="form.indefiniteStartDate" type="date" placeholder="选择开始日期" style="width: 100%" value-format="YYYY-MM-DD" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20" v-else-if="form.contractType === 'task'">
            <el-col :span="24">
              <el-form-item label="工作任务" prop="workTask">
                <el-input v-model="form.workTask" type="textarea" :rows="2" placeholder="请输入工作任务内容" />
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 第7行：薪酬级别、社会保险 -->
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="薪酬级别">
                <el-select v-model="form.salaryLevel" placeholder="请选择或输入薪酬级别" style="width: 100%" filterable allow-create default-first-option clearable>
                  <el-option v-for="item in salaryLevelList" :key="item" :label="item" :value="item" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="社会保险" prop="socialInsurance">
                <el-select v-model="form.socialInsurance" placeholder="请选择社会保险类型" style="width: 100%">
                  <el-option label="工作地缴纳" value="local" />
                  <el-option label="代缴方缴纳" value="proxy" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 第8行：乙方通讯地址、身份证号码 -->
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="乙方通讯地址" prop="address">
                <el-input v-model="form.address" placeholder="请输入通讯地址" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="身份证号码">
                <el-input v-model="form.idCard" placeholder="请输入身份证号码" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-divider content-position="left">附件资料</el-divider>
          <el-table :data="attachmentList" border style="width: 100%">
            <el-table-column type="index" label="序号" width="60" align="center" />
            <el-table-column label="附件名称" width="200">
              <template #default="{ row }">
                <span v-if="row.required">{{ row.name }}</span>
                <el-input v-else v-model="row.name" placeholder="请输入附件名称" size="small" />
              </template>
            </el-table-column>
            <el-table-column label="附件" min-width="200">
              <template #default="{ row, $index }">
                <div v-if="row.uploading" class="attachment-uploading">
                  <el-icon class="is-loading"><Loading /></el-icon>
                  <span>上传中...</span>
                </div>
                <div v-else-if="row.fileUrl" class="attachment-file uploaded" @click="handlePreview($index)">
                  <el-icon><Document /></el-icon>
                  <span>{{ row.fileName || row.file?.name }}</span>
                  <el-icon class="preview-icon"><View /></el-icon>
                </div>
                <div v-else-if="row.file" class="attachment-file" @click="handlePreview($index)">
                  <el-icon><Document /></el-icon>
                  <span>{{ row.file.name }}</span>
                  <el-icon class="preview-icon"><View /></el-icon>
                </div>
                <span v-else class="no-file">未上传</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="200" align="center">
              <template #default="{ row, $index }">
                <el-button v-if="row.canGenerate" type="success" link @click="handleGenerateAttachment($index, row.canGenerate)">{{ row.fileUrl ? '修改' : '生成' }}</el-button>
                <el-upload
                  :show-file-list="false"
                  :before-upload="(file) => handleAttachmentUpload(file, $index)"
                  accept=".pdf,.doc,.docx,.jpg,.jpeg,.png"
                  style="display: inline-block"
                >
                  <el-button type="primary" link>上传</el-button>
                </el-upload>
                <el-button type="danger" link @click="handleAttachmentDelete($index)" v-if="row.required" :disabled="!row.file">删除</el-button>
                <el-button type="danger" link @click="handleRemoveAttachment($index)" v-else>移除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="attachment-footer">
            <span class="attachment-tip">* 以上7项附件均为必填项</span>
            <el-button type="primary" link @click="handleAddAttachment">
              <el-icon><Plus /></el-icon> 新增附件
            </el-button>
          </div>
        </el-form>
      </div>

      <!-- 转正流程 -->
      <div v-else-if="workflowType === 'regular'" class="workflow-form" :class="{ 'view-mode': isViewMode }">
        <el-form ref="formRef" :model="form" :rules="regularRules" label-width="100px" label-position="top">
          <el-divider content-position="left">转正信息</el-divider>
          <!-- 第1行：人员类型 -->
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="人员类型" prop="staffType">
                <el-select v-model="form.staffType" placeholder="请选择人员类型" style="width: 100%">
                  <el-option label="集团公司及子公司经理级（含）以下其他人员" value="staff" />
                  <el-option label="集团公司及子公司（副）总监及以上，总经理、副总经理" value="manager" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 第2行：转正人员、所在部门 -->
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="转正人员" prop="regularEmpName">
                <el-input v-model="form.regularEmpName" placeholder="请输入" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="所在部门" prop="deptId">
                <el-tree-select v-model="form.deptId" :data="deptTree" :props="{ label: 'deptName', value: 'id', children: 'children' }" placeholder="请输入关键字进行搜索" style="width: 100%" filterable check-strictly />
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 第3行：岗位名称、转正类型 -->
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="岗位名称" prop="positionName">
                <el-input v-model="form.positionName" placeholder="请输入" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="转正类型" prop="regularType">
                <el-select v-model="form.regularType" placeholder="请选择转正类型" style="width: 100%">
                  <el-option label="正常转正" value="normal" />
                  <el-option label="提前转正" value="early" />
                  <el-option label="延期转正" value="delayed" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 第4行：入职日期、转正日期 -->
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="入职日期" prop="entryDate">
                <el-date-picker v-model="form.entryDate" type="date" placeholder="请选择" style="width: 100%" value-format="YYYY-MM-DD" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="转正日期" prop="regularDate">
                <el-date-picker v-model="form.regularDate" type="date" placeholder="请选择" style="width: 100%" value-format="YYYY-MM-DD" />
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 第5行：转正评估 -->
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="转正评估" prop="evaluation">
                <el-input v-model="form.evaluation" type="textarea" :rows="8" placeholder="请输入" />
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 第6行：附件 -->
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="附件">
                <el-upload
                  v-model:file-list="regularAttachments"
                  :auto-upload="false"
                  :limit="5"
                  accept=".pdf,.doc,.docx,.jpg,.jpeg,.png"
                >
                  <el-button type="primary" plain>
                    <el-icon><Upload /></el-icon> 上传文件
                  </el-button>
                </el-upload>
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </div>

      <!-- 续签流程 -->
      <div v-else-if="workflowType === 'renewal'" class="workflow-form" :class="{ 'view-mode': isViewMode }">
        <el-form ref="formRef" :model="form" :rules="renewalRules" label-width="100px" label-position="top">
          <!-- 个人信息卡片 -->
          <el-card shadow="never" class="form-card">
            <template #header><div class="card-title">个人信息</div></template>
            <el-row :gutter="20">
              <el-col :span="24">
                <el-form-item label="人员类型" prop="staffType">
                  <el-select v-model="form.staffType" placeholder="请选择人员类型" style="width: 100%">
                    <el-option label="集团公司及子公司经理级（含）以下其他人员" value="staff" />
                    <el-option label="集团公司及子公司（副）总监及以上，总经理、副总经理" value="manager" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="姓名" prop="renewalName">
                  <el-input v-model="form.renewalName" placeholder="请输入" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="入职日期" prop="entryDate">
                  <el-date-picker v-model="form.entryDate" type="date" placeholder="请选择" style="width: 100%" value-format="YYYY-MM-DD" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="入职部门" prop="deptId">
                  <el-tree-select v-model="form.deptId" :data="deptTree" :props="{ label: 'deptName', value: 'id', children: 'children' }" placeholder="请选择入职公司" style="width: 100%" filterable check-strictly />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="入职岗位" prop="positionName">
                  <el-input v-model="form.positionName" placeholder="请输入" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-card>

          <!-- 原合同信息卡片 -->
          <el-card shadow="never" class="form-card">
            <template #header><div class="card-title">原合同信息</div></template>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="姓名" prop="oldContractName">
                  <el-input v-model="form.oldContractName" placeholder="请输入" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="籍贯" prop="oldNativePlace">
                  <el-input v-model="form.oldNativePlace" placeholder="请输入" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="身份证件" prop="oldIdType">
                  <el-select v-model="form.oldIdType" placeholder="请选择" style="width: 100%">
                    <el-option label="身份证" value="idcard" />
                    <el-option label="护照" value="passport" />
                    <el-option label="港澳通行证" value="hkmo" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="身份证号码" prop="oldIdNumber">
                  <el-input v-model="form.oldIdNumber" placeholder="请输入" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="家庭住址" prop="oldAddress">
                  <el-input v-model="form.oldAddress" placeholder="请输入" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="移动电话" prop="oldPhone">
                  <el-input v-model="form.oldPhone" placeholder="请输入" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="合同开始日期" prop="oldContractStart">
                  <el-date-picker v-model="form.oldContractStart" type="date" placeholder="请选择" style="width: 100%" value-format="YYYY-MM-DD" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="合同结束日期" prop="oldContractEnd">
                  <el-date-picker v-model="form.oldContractEnd" type="date" placeholder="请选择" style="width: 100%" value-format="YYYY-MM-DD" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="合同期限" prop="oldContractDuration">
                  <el-select v-model="form.oldContractDuration" placeholder="请选择" style="width: 100%">
                    <el-option label="1年" :value="1" />
                    <el-option label="2年" :value="2" />
                    <el-option label="3年" :value="3" />
                    <el-option label="5年" :value="5" />
                    <el-option label="无固定" :value="0" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="试用期">
                  <el-select v-model="form.oldProbation" placeholder="请选择" style="width: 100%">
                    <el-option label="1个月" :value="1" />
                    <el-option label="3个月" :value="3" />
                    <el-option label="6个月" :value="6" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="合同薪酬">
                  <el-input v-model="form.oldSalary" placeholder="请输入" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="社保公积金">
                  <el-input v-model="form.oldSocialInsurance" placeholder="请输入" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-card>

          <!-- 新合同信息卡片 -->
          <el-card shadow="never" class="form-card new-contract-card">
            <template #header><div class="card-title">新合同信息</div></template>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="姓名" prop="newContractName">
                  <el-input v-model="form.newContractName" placeholder="请输入" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="籍贯" prop="newNativePlace">
                  <el-input v-model="form.newNativePlace" placeholder="请输入" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="身份证件" prop="newIdType">
                  <el-select v-model="form.newIdType" placeholder="请选择" style="width: 100%">
                    <el-option label="身份证" value="idcard" />
                    <el-option label="护照" value="passport" />
                    <el-option label="港澳通行证" value="hkmo" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="身份证号码" prop="newIdNumber">
                  <el-input v-model="form.newIdNumber" placeholder="请输入" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="家庭住址" prop="newAddress">
                  <el-input v-model="form.newAddress" placeholder="请输入" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="移动电话" prop="newPhone">
                  <el-input v-model="form.newPhone" placeholder="请输入" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="合同开始日期" prop="newContractStart">
                  <el-date-picker v-model="form.newContractStart" type="date" placeholder="请选择" style="width: 100%" value-format="YYYY-MM-DD" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="合同结束日期" prop="newContractEnd">
                  <el-date-picker v-model="form.newContractEnd" type="date" placeholder="请选择" style="width: 100%" value-format="YYYY-MM-DD" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="合同期限" prop="newContractDuration">
                  <el-select v-model="form.newContractDuration" placeholder="请选择" style="width: 100%">
                    <el-option label="1年" :value="1" />
                    <el-option label="2年" :value="2" />
                    <el-option label="3年" :value="3" />
                    <el-option label="5年" :value="5" />
                    <el-option label="无固定" :value="0" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="合同结束日期" prop="newContractEndType">
                  <el-select v-model="form.newContractEndType" placeholder="请选择" style="width: 100%">
                    <el-option label="无固定" value="indefinite" />
                    <el-option label="固定期限" value="fixed" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="合同薪酬">
                  <el-input v-model="form.newSalary" type="textarea" :rows="3" placeholder="请输入" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="其他说明">
                  <el-input v-model="form.newOtherRemark" placeholder="请输入" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="社保公积金">
                  <el-input v-model="form.newSocialInsurance" placeholder="请输入" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-card>

          <!-- 流程说明 -->
          <el-row :gutter="20" style="margin-top: 20px;">
            <el-col :span="24">
              <el-form-item label="流程说明">
                <el-input v-model="form.renewalRemark" type="textarea" :rows="6" placeholder="请输入" />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 附件 -->
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="附件">
                <el-upload
                  v-model:file-list="renewalAttachments"
                  :auto-upload="false"
                  :limit="5"
                  accept=".pdf,.doc,.docx,.jpg,.jpeg,.png"
                >
                  <el-button type="primary" plain>
                    <el-icon><Upload /></el-icon> 上传文件
                  </el-button>
                </el-upload>
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </div>

      <!-- 调转流程 -->
      <div v-else-if="workflowType === 'transfer'" class="workflow-form" :class="{ 'view-mode': isViewMode }">
        <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
          <el-divider content-position="left">基本信息</el-divider>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="流程标题" prop="title">
                <el-input v-model="form.title" placeholder="请输入流程标题" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="目标员工" prop="targetEmpId">
                <el-select v-model="form.targetEmpId" placeholder="请选择员工" filterable style="width: 100%">
                  <el-option v-for="emp in employees" :key="emp.id" :label="emp.name" :value="emp.id" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="调转类型" prop="transferType">
                <el-select v-model="form.transferType" placeholder="请选择调转类型" style="width: 100%">
                  <el-option label="部门调动" value="dept" />
                  <el-option label="岗位调整" value="position" />
                  <el-option label="晋升" value="promotion" />
                  <el-option label="降级" value="demotion" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="生效日期" prop="effectiveDate">
                <el-date-picker v-model="form.effectiveDate" type="date" placeholder="选择生效日期" style="width: 100%" value-format="YYYY-MM-DD" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="原部门">
                <el-input :value="form.oldDeptName || '-'" disabled />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="新部门" prop="newDeptId">
                <el-tree-select v-model="form.newDeptId" :data="deptTree" :props="{ label: 'deptName', value: 'id', children: 'children' }" placeholder="请选择新部门" style="width: 100%" filterable check-strictly />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="原岗位">
                <el-input :value="form.oldPosition || '-'" disabled />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="新岗位" prop="newPosition">
                <el-input v-model="form.newPosition" placeholder="请输入新岗位" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="调转原因">
            <el-input v-model="form.reason" type="textarea" :rows="3" placeholder="请输入调转原因" />
          </el-form-item>
          <el-form-item label="备注说明">
            <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="请输入备注说明" />
          </el-form-item>
        </el-form>
      </div>

      <!-- 离职流程 -->
      <div v-else-if="workflowType === 'leave' || workflowType === 'resign'" class="workflow-form" :class="{ 'view-mode': isViewMode }">
        <el-form ref="formRef" :model="form" :rules="leaveRules" label-width="100px" label-position="top">
          <el-divider content-position="left">离职信息</el-divider>
          <!-- 人员类型 -->
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="人员类型" prop="staffType">
                <el-select v-model="form.staffType" placeholder="请选择人员类型" style="width: 100%">
                  <el-option label="集团公司及子公司经理级（含）以下其他人员" value="staff" />
                  <el-option label="集团公司及子公司（副）总监及以上，总经理、副总经理" value="manager" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 姓名 -->
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="姓名" prop="leaveEmpName">
                <el-input v-model="form.leaveEmpName" placeholder="请输入" />
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 离职日期 -->
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="离职日期" prop="leaveDate">
                <el-date-picker v-model="form.leaveDate" type="date" placeholder="请选择" style="width: 100%" value-format="YYYY-MM-DD" />
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 离职类型 -->
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="离职类型" prop="leaveType">
                <el-select v-model="form.leaveType" placeholder="请选择" style="width: 100%">
                  <el-option label="主动离职" value="voluntary" />
                  <el-option label="被动离职" value="passive" />
                  <el-option label="劳动合同期满不再续约" value="expired" />
                  <el-option label="法定退休年龄劳动合同终止" value="retirement" />
                  <el-option label="劳动合同续签" value="renewal" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 离职原因 -->
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="离职原因" prop="leaveReason">
                <el-input v-model="form.leaveReason" type="textarea" :rows="8" placeholder="请输入" />
              </el-form-item>
            </el-col>
          </el-row>
          <!-- 附件 -->
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="附件">
                <el-upload
                  v-model:file-list="leaveAttachments"
                  :auto-upload="false"
                  :limit="5"
                  accept=".pdf,.doc,.docx,.jpg,.jpeg,.png"
                >
                  <el-button type="primary" plain>
                    <el-icon><Upload /></el-icon> 上传文件
                  </el-button>
                </el-upload>
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </div>

      <!-- OA审批流程 - 查看模式显示实际进度，新建模式显示预览 -->
      <div class="timeline-section">
        <h4>审批流程</h4>
        <div v-if="previewLoading" class="loading-tip">
          <el-icon class="is-loading"><Loading /></el-icon> 加载中...
        </div>
        <!-- 预览模式：当有预览数据时显示（优先级高于实际进度） -->
        <div v-else-if="oaPreview?.nodes?.length > 0" class="approval-flow-vertical">
          <div v-for="(node, idx) in oaPreview.nodes" :key="idx" class="flow-step" :class="{ 'skipped': node.skip }">
            <div class="flow-step-left">
              <!-- 审批节点显示加签按钮（查看模式下隐藏） -->
              <el-popover v-if="node.type === 1 && !node.skip && !isViewMode" placement="bottom" trigger="click" :width="140">
                <template #reference>
                  <div class="flow-step-icon icon-approve add-sign-btn" title="点击加签或换人">
                    <el-icon size="14"><Plus /></el-icon>
                  </div>
                </template>
                <div class="sign-popover-menu">
                  <div class="sign-menu-item" @click="openSignDialog(node, 'before')">
                    <el-icon color="#e6a23c"><Top /></el-icon>
                    <span>前加签</span>
                  </div>
                  <div class="sign-menu-item" @click="openSignDialog(node, 'after')">
                    <el-icon color="#67c23a"><Bottom /></el-icon>
                    <span>后加签</span>
                  </div>
                  <div class="sign-menu-item" @click="openReplaceDialog(node)">
                    <el-icon color="#409eff"><Edit /></el-icon>
                    <span>换人</span>
                  </div>
                  <div class="sign-menu-item danger" @click="skipNode(node)">
                    <el-icon color="#f56c6c"><Delete /></el-icon>
                    <span>跳过</span>
                  </div>
                </div>
              </el-popover>
              <!-- 查看模式下根据审批状态显示不同图标 -->
              <div v-else-if="isViewMode" class="flow-step-icon" 
                :class="{
                  'icon-start': node.type === 0,
                  'icon-approved': node.status === 'approved',
                  'icon-pending': node.status === 'pending',
                  'icon-waiting': node.status === 'waiting',
                  'icon-rejected': node.status === 'rejected',
                  'icon-approve': !node.status && node.type === 1,
                  'icon-skipped': node.skip
                }">
                <el-icon v-if="node.type === 0" size="16"><User /></el-icon>
                <el-icon v-else-if="node.status === 'approved'" size="16"><Check /></el-icon>
                <el-icon v-else-if="node.status === 'rejected'" size="16"><Close /></el-icon>
                <el-icon v-else-if="node.status === 'pending'" size="16"><Loading /></el-icon>
                <el-icon v-else-if="node.status === 'waiting'" size="16"><Clock /></el-icon>
                <el-icon v-else size="16"><Check /></el-icon>
              </div>
              <!-- 非查看模式：非审批节点或已跳过节点显示普通图标 -->
              <div v-else class="flow-step-icon" :class="{'icon-start': node.type === 0, 'icon-approve': node.type === 1, 'icon-skipped': node.skip}">
                <el-icon v-if="node.type === 0" size="16"><User /></el-icon>
                <el-icon v-else-if="node.skip" size="16"><Close /></el-icon>
                <el-icon v-else size="16"><Check /></el-icon>
              </div>
              <div v-if="idx < oaPreview.nodes.length - 1" class="flow-step-line"></div>
            </div>
            <div class="flow-step-right">
              <div class="flow-step-title">
                {{ node.nodeName || node.name }}
                <span v-if="node.skip" class="skip-tag">已跳过</span>
                <el-button v-if="node.skip && !isViewMode" type="primary" link size="small" @click="restoreNode(node)">恢复</el-button>
              </div>
              <!-- 发起人节点：显示当前用户 -->
              <div v-if="node.type === 0" class="flow-step-approvers">
                <span class="approver-tag">{{ currentUserName }}</span>
                <span v-if="isViewMode && node.statusName" class="status-tag" :class="'status-' + node.status">
                  {{ node.statusName }}
                </span>
              </div>
              <!-- 替换后的审批人（非发起人节点） -->
              <div v-else-if="node.replacedUser" class="flow-step-approvers">
                <el-tag type="primary" :closable="!isViewMode" size="small" @close="clearReplacedUser(node)">
                  {{ node.replacedUser.realName || node.replacedUser.name }}
                </el-tag>
                <span class="replaced-hint">(已替换)</span>
              </div>
              <!-- 原审批人（非发起人节点） -->
              <div v-else-if="node.approvers && node.approvers.length > 0 && !node.skip" class="flow-step-approvers">
                <span v-for="(a, aIdx) in node.approvers" :key="aIdx" class="approver-tag">
                  {{ a.name || a.realName }}
                </span>
                <span v-if="isViewMode && node.statusName" class="status-tag" :class="'status-' + node.status">
                  {{ node.statusName }}
                </span>
              </div>
              <!-- 审批意见 -->
              <div v-if="isViewMode && node.comment" class="flow-step-comment">
                <span class="comment-label">意见：</span>
                <span class="comment-text">{{ node.comment }}</span>
              </div>
              <!-- 审批附件 -->
              <div v-if="isViewMode && node.attachments && node.attachments.length > 0" class="flow-step-attachments">
                <span class="attachments-label">附件：</span>
                <div class="attachments-list">
                  <div v-for="(file, fIdx) in node.attachments" :key="fIdx" class="attachment-item" @click="previewAttachment(file)">
                    <el-icon v-if="isImageFile(file)" class="file-icon"><Picture /></el-icon>
                    <el-icon v-else class="file-icon"><Document /></el-icon>
                    <span class="file-name">{{ file.fileName || file.name }}</span>
                  </div>
                </div>
              </div>
              <!-- 审批时间 -->
              <div v-if="isViewMode && node.completeTime" class="flow-step-time">
                <span class="time-text">{{ formatTime(node.completeTime) }}</span>
              </div>
              <!-- 前加签人员 -->
              <div v-if="node.beforeSignUsers && node.beforeSignUsers.length > 0" class="sign-users-area before-sign">
                <span class="sign-label">前加签：</span>
                <el-tag v-for="user in node.beforeSignUsers" :key="'before-' + user.id" type="warning" :closable="!isViewMode" size="small" 
                  @close="removeSignUser(node, 'before', user)" style="margin-right: 4px;">
                  {{ user.realName || user.name }}
                </el-tag>
              </div>
              <!-- 后加签人员 -->
              <div v-if="node.afterSignUsers && node.afterSignUsers.length > 0" class="sign-users-area after-sign">
                <span class="sign-label">后加签：</span>
                <el-tag v-for="user in node.afterSignUsers" :key="'after-' + user.id" type="success" :closable="!isViewMode" size="small" 
                  @close="removeSignUser(node, 'after', user)" style="margin-right: 4px;">
                  {{ user.realName || user.name }}
                </el-tag>
              </div>
            </div>
          </div>
        </div>
        <!-- 查看模式：暂时隐藏横向审批流程，统一使用垂直样式 -->
        <!-- <div v-else-if="oaTasks.length > 0" class="approval-timeline-horizontal">
          <div v-for="(task, idx) in oaTasks" :key="idx" class="approval-step">
            <div class="step-icon" :class="getTaskIconClass(task)"></div>
            <div class="step-content">
              <div class="step-name">{{ task.taskName }}</div>
              <div class="step-approvers">{{ task.assigneeName || '-' }}</div>
              <div class="step-status" :class="getTaskStatusClass(task)">{{ task.statusName }}</div>
              <div 
                class="step-comment" 
                @click="selectComment(idx, task)"
                :title="task.comment || ''"
              >{{ task.comment || '\u00A0' }}</div>
            </div>
            <div v-if="idx < oaTasks.length - 1" class="step-arrow">
              <el-icon><ArrowRight /></el-icon>
            </div>
          </div>
        </div> -->
        <el-empty v-else description="暂无审批流程" :image-size="60" />
        <!-- 审批意见详情展示区 -->
        <div v-if="selectedComment" class="comment-detail-box">
          <div class="comment-detail-header">
            <span class="comment-detail-title">{{ selectedComment.taskName }} - {{ selectedComment.assigneeName }}</span>
            <el-button link @click="selectedComment = null">收起</el-button>
          </div>
          <div class="comment-detail-content">{{ selectedComment.comment || '无审批意见' }}</div>
        </div>
      </div>

      <!-- 提交按钮（查看模式隐藏） -->
      <div class="form-footer" v-if="!isViewMode">
        <el-button type="primary" @click="handleSubmit" :loading="submitting">
          提交
        </el-button>
        <el-button @click="goBack">取消</el-button>
      </div>
      <div class="form-footer" v-else>
        <el-button @click="goBack">返回</el-button>
      </div>
    </el-card>

    <!-- 图片预览弹窗 -->
    <el-dialog v-model="previewImageVisible" title="图片预览" width="auto">
      <img :src="previewImageUrl" style="max-width: 100%; max-height: 70vh;" />
    </el-dialog>

    <!-- 岗位选择弹窗 -->
    <el-dialog v-model="positionDialogVisible" title="选择岗位" width="700px">
      <div style="margin-bottom: 16px;">
        <el-input v-model="positionSearch" placeholder="搜索岗位名称" style="width: 300px" @input="searchPositions">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
      </div>
      <el-table :data="positionList" v-loading="positionLoading" @row-click="selectPosition" highlight-current-row style="cursor: pointer;">
        <el-table-column prop="positionName" label="岗位名称" />
        <el-table-column prop="deptName" label="所属部门" />
        <el-table-column prop="positionLevel" label="人员类型" width="200">
          <template #default="{ row }">
            {{ row.positionLevel === 'staff' ? '经理级（含）以下' : row.positionLevel === 'manager' ? '总监及以上' : row.positionLevel || '-' }}
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="positionPage"
        v-model:page-size="positionSize"
        :total="positionTotal"
        layout="total, prev, pager, next"
        @change="loadPositions"
        style="margin-top: 16px; justify-content: flex-end"
      />
    </el-dialog>
    
    <!-- 选择审批人弹窗 -->
    <OaUserPicker v-model="approverPickerVisible" :multiple="false" @select="onMemberSelectConfirm" />
    
    
    <!-- 加签人员选择弹窗 -->
    <OaUserPicker v-model="signDialogVisible" :multiple="true" @select="onSignMemberConfirm" />
    
    <!-- 替换审批人弹窗 -->
    <OaUserPicker v-model="replaceDialogVisible" :multiple="false" @select="onReplaceMemberConfirm" />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, ArrowRight, Search, Document, View, Plus, Connection, User, Check, Upload, Bell, Loading, Close, Top, Bottom, Edit, Delete, Clock, Picture } from '@element-plus/icons-vue'
import request from '@/utils/request'
import OaUserPicker from '@/components/OaUserPicker.vue'
import { useUserStore } from '@/utils/store'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 当前用户名
const currentUserName = computed(() => userStore.user?.realName || userStore.user?.name || userStore.user?.username || '当前用户')

const workflowType = ref('')
const employees = ref([])
const deptTree = ref([])
const formRef = ref()
const submitting = ref(false)

const typeMap = { entry: '入职', regular: '转正', renewal: '续签', transfer: '调转', leave: '离职', resign: '离职' }

// 查看模式：有id参数且已加载候选人数据时为查看模式
const isViewMode = computed(() => {
  return !!route.query.id && !!form.instanceStatus
})

const salaryLevelList = ref(['按甲方规定执行'])

// OA审批流相关
const oaPreview = ref(null)
const oaPreviewError = ref('')
const previewLoading = ref(false)
const initCompleted = ref(false)  // 初始化完成标志
const instanceId = ref(null)  // 流程实例ID（查看模式）
const oaTasks = ref([])  // OA实际审批进度
const selectedComment = ref(null)


// 加签/换人相关
const signDialogVisible = ref(false)
const replaceDialogVisible = ref(false)
const currentSignNode = ref(null)
const currentSignType = ref('before')  // 'before' | 'after'
const currentReplaceNode = ref(null)

// 打开加签人员选择弹窗
const openSignDialog = (node, signType) => {
  currentSignNode.value = node
  currentSignType.value = signType
  // 确保节点有加签人员数组
  if (!node.beforeSignUsers) node.beforeSignUsers = []
  if (!node.afterSignUsers) node.afterSignUsers = []
  signDialogVisible.value = true
}

// 加签人员选择确认
const onSignMemberConfirm = (members) => {
  if (!currentSignNode.value || !members || members.length === 0) return
  const users = members.map(m => ({
    id: m.id,
    realName: m.realName,
    name: m.realName || m.username
  }))
  if (currentSignType.value === 'before') {
    currentSignNode.value.beforeSignUsers = [...(currentSignNode.value.beforeSignUsers || []), ...users]
  } else {
    currentSignNode.value.afterSignUsers = [...(currentSignNode.value.afterSignUsers || []), ...users]
  }
}

// 移除加签人员
const removeSignUser = (node, signType, user) => {
  const list = signType === 'before' ? node.beforeSignUsers : node.afterSignUsers
  if (list) {
    const index = list.findIndex(u => u.id === user.id)
    if (index >= 0) list.splice(index, 1)
  }
}

// 打开替换审批人弹窗
const openReplaceDialog = (node) => {
  currentReplaceNode.value = node
  replaceDialogVisible.value = true
}

// 替换审批人确认
const onReplaceMemberConfirm = (members) => {
  if (!currentReplaceNode.value || !members || members.length === 0) return
  const member = members[0]
  currentReplaceNode.value.replacedUser = {
    id: member.id,
    realName: member.realName,
    name: member.realName || member.username
  }
}

// 清除替换的审批人
const clearReplacedUser = (node) => {
  node.replacedUser = null
}

// 跳过节点
const skipNode = (node) => {
  node.skip = true
}

// 恢复跳过的节点
const restoreNode = (node) => {
  node.skip = false
}

const selectComment = (idx, task) => {
  if (selectedComment.value && selectedComment.value.index === idx) {
    selectedComment.value = null
  } else {
    selectedComment.value = { index: idx, ...task }
  }
}

// OA流程配置（从后端获取）
const oaWorkflowConfigs = ref({})

// 获取OA流程配置
const loadOaWorkflowConfigs = async () => {
  try {
    const res = await request.get('/system/config')
    const configs = res.data?.workflow || []
    configs.forEach(c => {
      oaWorkflowConfigs.value[c.configKey] = c.configValue
    })
  } catch (e) {
    console.error('获取OA流程配置失败:', e)
  }
}

// 获取流程标识
const getProcessKey = () => {
  const keyMap = {
    entry: 'onboard_workflow_type',
    regular: 'regular_workflow_type',
    renewal: 'renewal_workflow_type',
    transfer: 'transfer_workflow_type',
    leave: 'leave_workflow_type',
    resign: 'leave_workflow_type'
  }
  const configKey = keyMap[workflowType.value] || 'onboard_workflow_type'
  return oaWorkflowConfigs.value[configKey] || ''
}

// 请求ID，用于防止请求竞争
let previewRequestId = 0

// 预览OA审批流程（根据表单条件实时匹配）
const previewOaWorkflow = async () => {
  const currentRequestId = ++previewRequestId
  console.log('[WorkflowDetail] previewOaWorkflow called, requestId=', currentRequestId, 'staffType=', form.staffType)
  previewLoading.value = true
  oaPreviewError.value = ''
  try {
    const workflowTypeKey = getOaWorkflowTypeKey(workflowType.value)
    if (!workflowTypeKey) {
      oaPreviewError.value = '未配置审批流程标识'
      previewLoading.value = false
      return
    }
    // 构建匹配用的表单数据，转换选项值为显示文字
    const matchFormData = {
      ...buildBusinessData(),
      // 人员类型：使用OA配置的字段名"人员类型"
      '人员类型': getStaffTypeLabel(form.staffType),
      // 合同期限类型：转换为中文标签
      contractType: getContractTypeLabel(form.contractType)
    }
    const res = await request.post(`/oa/workflow/match/${workflowTypeKey}`, matchFormData)
    // 检查是否是最新请求，如果不是则忽略响应
    if (currentRequestId !== previewRequestId) {
      console.log('[WorkflowDetail] Ignoring stale response, requestId=', currentRequestId)
      return
    }
    console.log('[WorkflowDetail] Processing response, requestId=', currentRequestId, 'nodes:', res.data?.nodes?.length)
    if (res.data) {
      oaPreview.value = res.data
    } else {
      oaPreviewError.value = res.message || '获取审批流程失败'
    }
  } catch (e) {
    if (currentRequestId !== previewRequestId) return
    console.error('预览审批流失败:', e)
    oaPreviewError.value = '获取OA审批流程失败'
  } finally {
    if (currentRequestId === previewRequestId) {
      previewLoading.value = false
    }
  }
}

// 获取审批人名称
const getApproverNames = (approvers) => {
  if (!approvers || approvers.length === 0) return ''
  return approvers.map(a => a.name).join(', ')
}

// 自选审批人相关
const selectedApprovers = ref({})  // key: nodeIdx, value: { id, name, nodeKey }
const approverPickerVisible = ref(false)
const currentSelectingNode = ref({ idx: null, node: null })

// 判断节点是否需要自选审批人
const needSelectApprover = (node) => {
  // 如果节点没有预设审批人或类型为自选，则需要选择
  return !node.approvers || node.approvers.length === 0 || node.approverType === 'self_select'
}

// 打开选择审批人弹窗
const openMemberSelect = (idx, node) => {
  currentSelectingNode.value = { idx, node }
  approverPickerVisible.value = true
}

// 选择审批人确认回调
const onMemberSelectConfirm = (users) => {
  const { idx, node } = currentSelectingNode.value
  if (idx !== null && users && users.length > 0) {
    const member = users[0]
    selectedApprovers.value[idx] = {
      id: member.id,
      userId: member.id,
      name: member.realName || member.username,
      // 使用 node_{order} 格式作为 nodeKey，与 OA 系统匹配
      nodeKey: node?.order !== undefined ? `node_${node.order}` : (node?.nodeKey || node?.nodeName)
    }
  }
}

// 移除审批人
const removeApprover = (idx) => {
  delete selectedApprovers.value[idx]
}

// 审批人选择变化
const onApproverChange = (node, idx, val) => {
  if (val) {
    selectedApprovers.value[idx] = {
      id: val.id,
      userId: val.id,
      name: val.realName || val.username,
      // 使用 node_{order} 格式作为 nodeKey，与 OA 系统匹配
      nodeKey: node?.order !== undefined ? `node_${node.order}` : (node?.nodeKey || node?.nodeName)
    }
  } else {
    delete selectedApprovers.value[idx]
  }
}

// 获取节点样式类
const getNodeClass = (type) => {
  switch (type) {
    case 0: return 'dot-starter'
    case 1: return 'dot-approver'
    case 2: return 'dot-cc'
    default: return ''
  }
}

// 获取节点类型名称
const getNodeTypeName = (type) => {
  switch (type) {
    case 0: return '发起人'
    case 1: return '审核人'
    case 2: return '抄送人'
    default: return '其他'
  }
}

// 获取节点标签类型
const getNodeTagType = (type) => {
  switch (type) {
    case 0: return 'info'
    case 1: return 'primary'
    case 2: return 'warning'
    default: return 'default'
  }
}

// OA任务图标类（实际审批进度）
const getTaskIconClass = (task) => {
  if (task.status === 1) return 'icon-success'  // 已同意
  if (task.status === 2) return 'icon-danger'   // 已拒绝
  return 'icon-pending'  // 待处理
}

// OA任务状态类
const getTaskStatusClass = (task) => {
  if (task.status === 1) return 'status-success'
  if (task.status === 2) return 'status-danger'
  return 'status-pending'
}

// 获取审批图标类
const getApprovalIconClass = (node, index) => {
  // 第一个节点（发起人）显示成功
  if (index === 0) return 'icon-success'
  // 其他节点根据类型显示
  if (node.type === 1) return 'icon-pending' // 审核人
  if (node.type === 2) return 'icon-waiting' // 抄送人
  return 'icon-waiting'
}

// 钉钉审批流相关（保留兼容）
const dingtalkPreview = ref(null)
const dingtalkInstance = ref(null)

// 转正流程附件
const regularAttachments = ref([])

// 离职流程附件
const leaveAttachments = ref([])

// 续签流程附件
const renewalAttachments = ref([])

// 续签流程验证规则
const renewalRules = {
  staffType: [{ required: true, message: '请选择人员类型', trigger: 'change' }],
  renewalName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  entryDate: [{ required: true, message: '请选择入职日期', trigger: 'change' }],
  deptId: [{ required: true, message: '请选择入职部门', trigger: 'change' }],
  positionName: [{ required: true, message: '请输入入职岗位', trigger: 'blur' }],
  oldContractName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  oldIdType: [{ required: true, message: '请选择身份证件类型', trigger: 'change' }],
  oldIdNumber: [{ required: true, message: '请输入身份证号码', trigger: 'blur' }],
  oldAddress: [{ required: true, message: '请输入家庭住址', trigger: 'blur' }],
  oldPhone: [{ required: true, message: '请输入移动电话', trigger: 'blur' }],
  oldContractStart: [{ required: true, message: '请选择合同开始日期', trigger: 'change' }],
  oldContractEnd: [{ required: true, message: '请选择合同结束日期', trigger: 'change' }],
  oldContractDuration: [{ required: true, message: '请选择合同期限', trigger: 'change' }],
  newContractName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  newIdType: [{ required: true, message: '请选择身份证件类型', trigger: 'change' }],
  newIdNumber: [{ required: true, message: '请输入身份证号码', trigger: 'blur' }],
  newAddress: [{ required: true, message: '请输入家庭住址', trigger: 'blur' }],
  newPhone: [{ required: true, message: '请输入移动电话', trigger: 'blur' }],
  newContractStart: [{ required: true, message: '请选择合同开始日期', trigger: 'change' }],
  newContractEnd: [{ required: true, message: '请选择合同结束日期', trigger: 'change' }],
  newContractDuration: [{ required: true, message: '请选择合同期限', trigger: 'change' }]
}

// 离职流程验证规则
const leaveRules = {
  staffType: [{ required: true, message: '请选择人员类型', trigger: 'change' }],
  leaveEmpName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  leaveDate: [{ required: true, message: '请选择离职日期', trigger: 'change' }],
  leaveType: [{ required: true, message: '请选择离职类型', trigger: 'change' }],
  leaveReason: [{ required: true, message: '请输入离职原因', trigger: 'blur' }]
}

// 转正流程验证规则
const regularRules = {
  staffType: [{ required: true, message: '请选择人员类型', trigger: 'change' }],
  regularEmpName: [{ required: true, message: '请输入转正人员', trigger: 'blur' }],
  deptId: [{ required: true, message: '请选择所在部门', trigger: 'change' }],
  positionName: [{ required: true, message: '请输入岗位名称', trigger: 'blur' }],
  regularType: [{ required: true, message: '请选择转正类型', trigger: 'change' }],
  entryDate: [{ required: true, message: '请选择入职日期', trigger: 'change' }],
  regularDate: [{ required: true, message: '请选择转正日期', trigger: 'change' }],
  evaluation: [{ required: true, message: '请输入转正评估', trigger: 'blur' }]
}

// 附件列表
const attachmentList = ref([
  { name: '应聘登记表', file: null, required: true, canGenerate: 'application' },
  { name: '人才面试及录用审批表', file: null, required: true },
  { name: '体检报告', file: null, required: true },
  { name: '学历验证', file: null, required: true },
  { name: '背景调查报告', file: null, required: true, canGenerate: 'background' },
  { name: '劳动合同书', file: null, required: true, canGenerate: 'contract' },
  { name: '离职证明', file: null, required: true }
])

const handleAttachmentUpload = async (file, index) => {
  const item = attachmentList.value[index]
  item.file = file
  item.uploading = true
  
  try {
    // 立即上传到MinIO
    const formData = new FormData()
    formData.append('file', file)
    const res = await request.post('/file/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.code === 200 && res.data) {
      item.fileUrl = res.data
      item.fileName = file.name
      console.log('[WorkflowDetail] 附件上传成功:', item.name, res.data)
      ElMessage.success('附件上传成功')
    } else {
      ElMessage.error('附件上传失败')
      item.file = null
    }
  } catch (e) {
    console.error('[WorkflowDetail] 附件上传失败:', e)
    ElMessage.error('附件上传失败')
    item.file = null
  } finally {
    item.uploading = false
  }
  
  return false // 阻止自动上传
}

const handleAttachmentDelete = async (index) => {
  const item = attachmentList.value[index]
  
  // 如果有已上传的文件，先从MinIO删除
  if (item.fileUrl) {
    try {
      await request.delete('/file/delete', { params: { url: item.fileUrl } })
      console.log('[WorkflowDetail] 附件删除成功:', item.fileUrl)
    } catch (e) {
      console.error('[WorkflowDetail] 附件删除失败:', e)
      // 继续清理本地状态
    }
  }
  
  item.file = null
  item.fileUrl = null
  item.fileName = null
}

const handleAddAttachment = () => {
  attachmentList.value.push({ name: '', file: null, required: false })
}

const handleRemoveAttachment = async (index) => {
  const item = attachmentList.value[index]
  
  // 如果有已上传的文件，先从MinIO删除
  if (item.fileUrl) {
    try {
      await request.delete('/file/delete', { params: { url: item.fileUrl } })
      console.log('[WorkflowDetail] 附件删除成功:', item.fileUrl)
    } catch (e) {
      console.error('[WorkflowDetail] 附件删除失败:', e)
    }
  }
  
  attachmentList.value.splice(index, 1)
}

// 自动生成可生成的附件
const autoGenerateAttachments = async () => {
  console.log('[WorkflowDetail] 自动生成附件...')
  for (let i = 0; i < attachmentList.value.length; i++) {
    const item = attachmentList.value[i]
    if (item.canGenerate && !item.fileUrl) {
      try {
        await handleGenerateAttachment(i, item.canGenerate)
      } catch (e) {
        console.error(`[WorkflowDetail] 自动生成 ${item.name} 失败:`, e)
      }
    }
  }
}

// 生成附件
const handleGenerateAttachment = async (index, type) => {
  const candidateId = route.query.candidateId
  if (!candidateId) {
    ElMessage.warning('缺少候选人信息，无法生成')
    return
  }
  
  try {
    let apiUrl = ''
    let postData = {}
    let filename = ''
    
    if (type === 'application') {
      // 生成应聘登记表 - 使用与CandidateDetail相同的数据格式
      const formRes = await request.get(`/recruit/application-form/by-candidate/${candidateId}`)
      if (!formRes.data) {
        ElMessage.warning('未找到应聘登记表数据')
        return
      }
      const af = formRes.data
      postData = {
        '姓名': af.name || '',
        '性别': af.gender || '',
        '出生年月': af.birthDate || '',
        '婚姻状况': af.maritalStatus || '',
        '民族': af.ethnicity || '',
        '最高学历': af.education || '',
        '专业': af.major || '',
        '身高': af.height || '',
        '体重': af.weight || '',
        '籍贯': af.nativePlace || '',
        '政治面貌': af.politicalStatus || '',
        '联系电话': af.phone || '',
        '身份证号码': af.idCard || '',
        '户口所在地': af.domicile || '',
        '现住地址': af.currentAddress || '',
        '紧急联系人': af.emergencyContact || '',
        '与联系人关系': af.emergencyRelation || '',
        '紧急联系人电话': af.emergencyPhone || '',
        '外语水平': af.foreignLanguage || '',
        '电脑软件技能': af.computerSkills || '',
        '是否有亲属在公司任职': af.hasRelativeInCompany || '',
        '亲属姓名': af.relativeName || '',
        '亲属任职': af.relativePosition || '',
        '是否有传染病': af.hasInfectiousDisease || '',
        '是否有重大疾病': af.hasMajorIllness || af.hasMajorDisease || '',
        '能否接受加班': af.canOvertime || '',
        '能否接受出差': af.canBusinessTrip || '',
        '能否接受调岗': af.canRelocate || '',
        '期望薪资': af.expectedSalary || '',
        '预计到岗时间': af.expectedStartDate || '',
        '应聘岗位': af.applyPosition || '',
        '签名日期': af.signDate || '',
        '签名图片': af.signature || '',
        '教育经历': af.educationHistory || '[]',
        '工作经历': af.workHistory || '[]',
        '家庭关系': af.familyMembers || '[]'
      }
      apiUrl = '/api/recruit/application-form/generate'
      filename = `应聘登记表_${form.name || '候选人'}`
    } else if (type === 'background') {
      // 生成背景调查报告 - 使用与BackgroundCheckDetail相同的数据格式
      const candidateRes = await request.get(`/recruit/candidate/${candidateId}`)
      const bgRes = await request.get(`/recruit/background/${candidateId}`)
      const candidate = candidateRes.data || {}
      const bg = bgRes.data || {}
      
      postData = {
        '姓名': candidate.name || '',
        '应聘岗位': candidate.applyPosition || '',
        '背调结论': bg.result === 'passed' ? '通过' : '不通过',
        '教育背景调查': bg.educationCheck || '',
        '业务水平': bg.businessLevel || '',
        '团队合作': bg.teamwork || '',
        '性格特点': bg.personality || '',
        '违纪违规': bg.violations || '',
        '调查日期': bg.checkDate || '',
        '调查人': bg.investigator || '',
        '联系人信息': bg.contacts || '[]',
        '访谈记录': bg.interviewRecords || '[]'
      }
      apiUrl = '/api/recruit/background-check/generate'
      filename = `背景调查报告_${form.name || '候选人'}`
    } else if (type === 'contract') {
      // 生成劳动合同书 - 使用入职办理表单数据
      const staffTypeMap = {
        'staff': '集团公司及子公司经理级（含）以下其他人员',
        'manager': '集团公司及子公司（副）总监及以上，总经理、副总经理'
      }
      const contractTypeMap = {
        'fixed': '固定期限劳动合同',
        'indefinite': '无固定期限劳动合同',
        'task': '以完成一定工作任务为期限的劳动合同'
      }
      const insuranceMap = {
        'local': '1',
        'proxy': '2'
      }
      // 获取项目名称和部门名称
      const findNode = (nodes, id) => {
        for (const node of nodes) {
          if (node.id === id) return node.deptName
          if (node.children) {
            const found = findNode(node.children, id)
            if (found) return found
          }
        }
        return null
      }
      let projectName = ''
      let deptName = ''
      if (deptTree.value.length > 0) {
        if (form.projectId) {
          projectName = findNode(deptTree.value, form.projectId) || ''
        }
        if (form.deptId) {
          deptName = findNode(deptTree.value, form.deptId) || ''
        }
      }
      
      // 日期格式化函数：2025-02-24 -> 2025年02月24日
      const formatDateCN = (dateStr) => {
        if (!dateStr) return '/'
        const parts = dateStr.split('-')
        if (parts.length === 3) {
          return `${parts[0]}年${parts[1]}月${parts[2]}日`
        }
        return dateStr
      }
      
      // 根据合同类型生成占位符值（/左右各4个空格）
      const emptyVal = '    /    '
      let periodStartVal = emptyVal
      let periodEndVal = emptyVal
      let probStartVal = emptyVal
      let probEndVal = emptyVal
      let workTaskVal = emptyVal
      let indefiniteStartVal = emptyVal
      
      if (form.contractType === 'fixed') {
        // 固定期限：使用实际日期，工作任务为/
        periodStartVal = formatDateCN(form.contractPeriod?.[0])
        periodEndVal = formatDateCN(form.contractPeriod?.[1])
        probStartVal = formatDateCN(form.probationPeriod?.[0])
        probEndVal = formatDateCN(form.probationPeriod?.[1])
        workTaskVal = emptyVal
        indefiniteStartVal = emptyVal
      } else if (form.contractType === 'indefinite') {
        // 无固定期限：只有无固定有效期限开始使用实际日期
        periodStartVal = emptyVal
        periodEndVal = emptyVal
        probStartVal = emptyVal
        probEndVal = emptyVal
        workTaskVal = emptyVal
        indefiniteStartVal = formatDateCN(form.indefiniteStartDate)
      } else if (form.contractType === 'task') {
        // 完成工作任务：工作任务使用实际值，日期为/
        periodStartVal = emptyVal
        periodEndVal = emptyVal
        probStartVal = emptyVal
        probEndVal = emptyVal
        workTaskVal = form.workTask || emptyVal
        indefiniteStartVal = emptyVal
      }
      
      // 根据合同类型生成勾选框符号
      const fixedCheck = form.contractType === 'fixed' ? '☑' : '☒'
      const indefiniteCheck = form.contractType === 'indefinite' ? '☑' : '☒'
      const taskCheck = form.contractType === 'task' ? '☑' : '☒'
      
      postData = {
        '人员类型': staffTypeMap[form.staffType] || form.staffType || '',
        '姓名': form.name || '',
        '手机号码': form.mobile || '',
        '身份证号码': form.idCard || '',
        '入职日期': form.entryDate || '',
        '入职项目': projectName,
        '入职部门': deptName,
        '入职岗位': form.positionName || '',
        '合同编号': form.contractNo || '',
        '乙方': form.name || '',
        '签订日期': form.signDate || '',
        '合同期限类型': contractTypeMap[form.contractType] || form.contractType || '',
        '固定期限勾选': fixedCheck,
        '无固定期限勾选': indefiniteCheck,
        '完成工作任务勾选': taskCheck,
        '有效期限开始': periodStartVal,
        '有效期限结束': periodEndVal,
        '无固定有效期限开始': indefiniteStartVal,
        '合同期限': form.contractPeriod ? `${form.contractPeriod[0]} 至 ${form.contractPeriod[1]}` : '',
        '试用期开始': probStartVal,
        '试用期结束': probEndVal,
        '试用期': form.probationPeriod ? `${form.probationPeriod[0]} 至 ${form.probationPeriod[1]}` : '',
        '工作任务': workTaskVal,
        '薪酬级别': form.salaryLevel || '',
        '社会保险': insuranceMap[form.socialInsurance] || form.socialInsurance || '',
        '乙方通讯地址': form.address || ''
      }
      apiUrl = '/api/recruit/onboarding/generate'
      filename = `劳动合同书_${form.name || '候选人'}`
    }
    
    // 使用fetch发送请求（与导出按钮相同的方式）
    const token = localStorage.getItem('token')
    const response = await fetch(apiUrl, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': token ? `Bearer ${token}` : ''
      },
      body: JSON.stringify(postData)
    })
    
    if (!response.ok) {
      throw new Error('生成失败')
    }
    
    const blob = await response.blob()
    // 从Content-Disposition响应头获取文件扩展名
    const contentDisposition = response.headers.get('Content-Disposition') || ''
    let ext = '.docx'
    if (contentDisposition.includes('.xlsx')) {
      ext = '.xlsx'
    } else if (contentDisposition.includes('.xls')) {
      ext = '.xls'
    }
    const file = new File([blob], `${filename}${ext}`, { type: blob.type })
    const item = attachmentList.value[index]
    item.file = file
    item.uploading = true
    
    // 上传到MinIO
    try {
      const formData = new FormData()
      formData.append('file', file)
      const uploadRes = await request.post('/file/upload', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
      if (uploadRes.code === 200 && uploadRes.data) {
        item.fileUrl = uploadRes.data
        item.fileName = file.name
        console.log('[WorkflowDetail] 生成文档上传成功:', uploadRes.data)
        ElMessage.success('文档已生成并上传')
      } else {
        ElMessage.warning('文档已生成但上传失败')
      }
    } catch (uploadError) {
      console.error('[WorkflowDetail] 生成文档上传失败:', uploadError)
      ElMessage.warning('文档已生成但上传失败')
    } finally {
      item.uploading = false
    }
  } catch (e) {
    console.error('生成失败', e)
    ElMessage.error('生成失败，请检查模板是否已上传')
  }
}

const handlePreview = (index) => {
  const item = attachmentList.value[index]
  const file = item.file
  if (!file) return
  
  const fileType = file.name.split('.').pop().toLowerCase()
  
  // 如果有已上传的URL，使用OA的文件预览页面
  if (item.fileUrl) {
    const encodedUrl = encodeURIComponent(item.fileUrl)
    const encodedName = encodeURIComponent(file.name)
    const previewUrl = `${OA_BASE_URL}/file-preview?url=${encodedUrl}&name=${encodedName}`
    window.open(previewUrl, '_blank')
    return
  }
  
  // 本地文件使用blob预览
  const url = URL.createObjectURL(file)
  
  if (['jpg', 'jpeg', 'png', 'gif', 'bmp'].includes(fileType)) {
    // 图片预览
    previewImageUrl.value = url
    previewImageVisible.value = true
  } else if (['pdf'].includes(fileType)) {
    // PDF直接在新窗口打开
    window.open(url, '_blank')
  } else {
    // 其他文档文件：使用下载方式
    const a = document.createElement('a')
    a.href = url
    a.download = file.name
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    URL.revokeObjectURL(url)
  }
}

// 图片预览
const previewImageVisible = ref(false)
const previewImageUrl = ref('')

// 岗位选择弹窗
const positionDialogVisible = ref(false)
const positionSearch = ref('')
const positionList = ref([])
const positionLoading = ref(false)
const positionPage = ref(1)
const positionSize = ref(10)
const positionTotal = ref(0)

const form = reactive({
  title: '',
  targetEmpId: null,
  remark: '',
  // 入职
  staffType: '',
  name: '',
  mobile: '',
  idCard: '',
  entryDate: '',
  deptId: null,
  positionId: null,
  positionName: '',
  contractNo: '',
  contractType: 'fixed',
  contractDuration: 3,
  probationDuration: null,
  signDate: '',
  contractPeriod: null,
  indefiniteStartDate: null,
  probationPeriod: null,
  workTask: '',
  salaryLevel: '按甲方规定执行',
  socialInsurance: '',
  address: '',
  idCardAddress: '',
  oaInstanceId: null,
  oaApprovalStatus: '',
  // 转正
  regularDate: '',
  evaluation: '',
  // 续签
  contractEndDate: '',
  renewalYears: null,
  newContractStart: '',
  newContractEnd: '',
  // 调转
  transferType: '',
  effectiveDate: '',
  oldDeptName: '',
  newDeptId: null,
  oldPosition: '',
  newPosition: '',
  reason: '',
  // 离职
  leaveType: '',
  lastWorkDate: '',
  workHandover: false,
  equipmentReturn: false,
  salarySettlement: false
})

const rules = {
  title: [{ required: true, message: '请输入流程标题', trigger: 'blur' }],
  targetEmpId: [{ required: true, message: '请选择目标员工', trigger: 'change' }]
}

const entryRules = {
  staffType: [{ required: true, message: '请选择人员类型', trigger: 'change' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  mobile: [{ required: true, message: '请输入手机号码', trigger: 'blur' }],
  idCard: [{ required: true, message: '请输入身份证号码', trigger: 'blur' }],
  entryDate: [{ required: true, message: '请选择入职日期', trigger: 'change' }],
  projectId: [{ required: true, message: '请选择入职项目', trigger: 'change' }],
  deptId: [{ required: true, message: '请选择入职部门', trigger: 'change' }],
  positionName: [{ required: true, message: '请输入入职岗位', trigger: 'blur' }],
  contractNo: [{ required: true, message: '请输入合同编号', trigger: 'blur' }],
  signDate: [{ required: true, message: '请选择签订日期', trigger: 'change' }],
  contractType: [{ required: true, message: '请选择合同期限类型', trigger: 'change' }],
  contractPeriod: [{ required: true, message: '请选择有效期限', trigger: 'change' }],
  salaryLevel: [{ required: true, message: '请选择薪酬级别', trigger: 'change' }],
  socialInsurance: [{ required: true, message: '请选择社会保险类型', trigger: 'change' }],
  address: [{ required: true, message: '请输入乙方通讯地址', trigger: 'blur' }]
}

const goBack = () => {
  // 根据流程类型跳转到对应列表
  const typeRouteMap = {
    entry: '/hr/workflow/onboard',
    regular: '/hr/workflow/regular',
    renewal: '/hr/workflow/renew',
    transfer: '/hr/workflow/transfer',
    leave: '/hr/workflow/resign',
    resign: '/hr/workflow/resign'
  }
  router.push(typeRouteMap[workflowType.value] || '/hr/workflow')
}

const loadEmployees = async () => {
  try {
    const res = await request.get('/hr/employee/list')
    employees.value = res.data || []
  } catch (e) {
    employees.value = []
  }
}

const loadDeptTree = async () => {
  try {
    const res = await request.get('/system/dept/tree')
    deptTree.value = res.data || []
  } catch (e) {
    deptTree.value = []
  }
}

// 计算期限年月显示
const calcPeriodText = (period) => {
  if (!period || !Array.isArray(period) || period.length !== 2 || !period[0] || !period[1]) return ''
  const start = new Date(period[0])
  const end = new Date(period[1])
  if (isNaN(start.getTime()) || isNaN(end.getTime())) return ''
  
  // 计算总月数（包含不足一个月按一个月计算）
  let months = (end.getFullYear() - start.getFullYear()) * 12 + (end.getMonth() - start.getMonth())
  // 如果结束日期的日期 >= 开始日期的日期，则算完整月份
  if (end.getDate() >= start.getDate()) {
    months += 1
  }
  // 如果是同一天或结束早于开始，至少显示1个月
  if (months <= 0) months = 1
  
  const years = Math.floor(months / 12)
  const remainMonths = months % 12
  if (years > 0 && remainMonths > 0) return `${years}年${remainMonths}个月`
  if (years > 0) return `${years}年`
  if (remainMonths > 0) return `${remainMonths}个月`
  return ''
}

const contractPeriodText = computed(() => {
  const period = form.contractPeriod
  return calcPeriodText(period)
})
const probationPeriodText = computed(() => {
  const period = form.probationPeriod
  return calcPeriodText(period)
})

// 岗位选择
const openPositionDialog = () => {
  positionDialogVisible.value = true
  loadPositions()
}

const loadPositions = async () => {
  positionLoading.value = true
  try {
    const res = await request.get('/system/position/page', {
      params: { page: positionPage.value, size: positionSize.value, keyword: positionSearch.value }
    })
    positionList.value = res.data?.records || []
    positionTotal.value = res.data?.total || 0
  } catch (e) {
    positionList.value = []
  } finally {
    positionLoading.value = false
  }
}

const searchPositions = () => {
  positionPage.value = 1
  loadPositions()
}

const selectPosition = (row) => {
  form.positionId = row.id
  form.positionName = row.positionName
  // 自动带出入职部门
  if (row.deptId) {
    form.deptId = row.deptId
  }
  // 根据岗位的人员类型自动设置（岗位管理中 positionLevel 现在存储 staff/manager）
  if (row.positionLevel) {
    form.staffType = row.positionLevel
  }
  positionDialogVisible.value = false
}

// 预览钉钉审批流程
const previewDingtalkWorkflow = async () => {
  previewLoading.value = true
  try {
    const businessData = buildBusinessData()
    const res = await request.post(`/dingtalk/workflow/preview?businessType=${workflowType.value}`, businessData)
    dingtalkPreview.value = res.data
    if (res.data?.matched) {
      ElMessage.success('已匹配到钉钉审批流程')
    }
  } catch (e) {
    console.error('预览审批流失败', e)
    dingtalkPreview.value = { matched: false, message: '获取审批流程失败' }
  } finally {
    previewLoading.value = false
  }
}

// 构建业务数据用于钉钉审批
const buildBusinessData = () => {
  return {
    name: form.name,
    phone: form.mobile,
    deptId: form.deptId,
    deptName: getDeptName(form.deptId),
    positionId: form.positionId,
    positionName: form.positionName,
    entryDate: form.entryDate,
    staffType: form.staffType,
    contractType: form.contractType,
    projectId: form.projectId
  }
}

// 获取部门名称
const getDeptName = (deptId) => {
  const findNode = (nodes, id) => {
    for (const node of nodes) {
      if (node.id === id) return node.deptName
      if (node.children) {
        const found = findNode(node.children, id)
        if (found) return found
      }
    }
    return null
  }
  return deptId ? findNode(deptTree.value, deptId) : ''
}

// 获取节点图标
const getNodeIcon = (activityType) => {
  if (activityType === 'start') return Check
  if (activityType === 'end') return Check
  return User
}

const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  // 收集自选审批人
  const approvers = Object.values(selectedApprovers.value).filter(a => a && a.id)
  
  submitting.value = true
  
  // 收集已上传的附件URL（仅入职流程）
  // 附件已在选择时立即上传到MinIO
  let uploadedAttachments = []
  if (workflowType.value === 'entry' && attachmentList.value.length > 0) {
    uploadedAttachments = attachmentList.value
      .filter(item => item.fileUrl)
      .map(item => ({
        name: item.name,
        fileName: item.fileName || item.file?.name,
        fileUrl: item.fileUrl
      }))
    console.log('[WorkflowDetail] 已上传附件:', uploadedAttachments)
  }
  
  // 构建待提交数据
  const currentUsername = userStore.user?.username || ''
  const submitData = {
    workflowType: workflowType.value,
    approvers: approvers.length > 0 ? approvers : undefined,
    employeeName: currentUserName.value,  // 当前用户姓名（发起人）
    employeeNo: currentUsername,  // 使用用户名作为工号
    attachments: uploadedAttachments.length > 0 ? uploadedAttachments : undefined,
    ...form
  }
  console.log('[WorkflowDetail] 发起人信息: employeeName=', currentUserName.value, ', employeeNo=', currentUsername)
  
  try {
    // 将页面上的审批流程（oaPreview）中的加签/换人/跳过信息添加到提交数据
    if (oaPreview.value?.nodes) {
      submitData.approvalNodes = oaPreview.value.nodes.map(node => {
        // 将approvers数组转换为OA系统期望的users字符串格式（如"张三、李四"）
        const usersStr = node.approvers?.length > 0 
          ? node.approvers.map(a => a.name || a.realName).filter(Boolean).join('、') 
          : ''
        
        return {
          nodeName: node.nodeName || node.name,
          nodeKey: node.nodeKey,
          type: node.type,
          settype: node.settype,
          // OA系统需要的users字符串字段
          users: usersStr,
          // 同时保留approvers数组供可能的其他用途
          approvers: node.approvers,
          nodeUserList: node.nodeUserList,
          // 加签信息
          beforeSignUsers: node.beforeSignUsers?.length > 0 
            ? node.beforeSignUsers.map(u => ({ id: u.id, name: u.realName || u.name })) 
            : null,
          afterSignUsers: node.afterSignUsers?.length > 0 
            ? node.afterSignUsers.map(u => ({ id: u.id, name: u.realName || u.name })) 
            : null,
          // 替换信息
          replacedUser: node.replacedUser 
            ? { id: node.replacedUser.id, name: node.replacedUser.realName || node.replacedUser.name } 
            : null,
          // 跳过标记
          skip: node.skip || false
        }
      })
    }
    
    console.log('[WorkflowDetail] 提交数据:', submitData)
    
    const localRes = await request.post('/hr/workflow/start', submitData)
    
    // 提交成功，标记已提交，避免删除已提交的附件
    hasSubmitted.value = true
    
    // 如果匹配了钉钉审批流程，同时发起钉钉审批
    if (dingtalkPreview.value?.matched) {
      try {
        const businessData = buildBusinessData()
        const businessId = localRes.data?.id || form.candidateId || Date.now()
        const title = `${form.name || ''}入职审批`
        
        const dingtalkRes = await request.post(
          `/dingtalk/workflow/start?businessType=${workflowType.value}&businessId=${businessId}&applicantUserId=&applicantName=${form.name || ''}&title=${encodeURIComponent(title)}`,
          businessData
        )
        
        if (dingtalkRes.data) {
          dingtalkInstance.value = dingtalkRes.data
          ElMessage.success('流程提交成功，已同步发起钉钉审批')
        }
      } catch (e) {
        console.error('发起钉钉审批失败', e)
        ElMessage.warning('本地流程提交成功，但钉钉审批发起失败')
      }
    } else {
      ElMessage.success('流程提交成功')
    }
    
    goBack()
  } catch (e) {
    ElMessage.error('提交失败')
  } finally {
    submitting.value = false
  }
}

// 人员类型值转标签
const getStaffTypeLabel = (value) => {
  const map = {
    'staff': '集团公司及子公司经理级（含）以下其他人员',
    'manager': '集团公司及子公司（副）总监及以上，总经理、副总经理'
  }
  return map[value] || value
}

// 合同期限类型值转标签
const getContractTypeLabel = (value) => {
  const map = {
    'fixed': '固定期限劳动合同',
    'indefinite': '无固定期限劳动合同',
    'task': '以完成一定工作任务为期限的劳动合同'
  }
  return map[value] || value
}

// 获取OA工作流类型key
const getOaWorkflowTypeKey = (type) => {
  const config = oaWorkflowConfigs.value
  if (type === 'entry') return config.onboard_workflow_type || 'onboard'
  if (type === 'regular') return config.regular_workflow_type || 'regular'
  if (type === 'transfer') return config.transfer_workflow_type || 'transfer'
  if (type === 'leave' || type === 'resign') return config.leave_workflow_type || 'leave'
  if (type === 'renewal') return config.renewal_workflow_type || 'renewal'
  return type
}

// 监听员工选择，自动填充信息
watch(() => form.targetEmpId, async (empId) => {
  if (empId) {
    const emp = employees.value.find(e => e.id === empId)
    if (emp) {
      if (!form.title) {
        form.title = `${emp.name}${typeMap[workflowType.value]}审批`
      }
      form.oldDeptName = emp.deptName || ''
      form.oldPosition = emp.position || ''
      form.entryDate = emp.entryDate || ''
      form.contractEndDate = emp.contractEndDate || ''
    }
  }
})

// 从后端获取唯一合同编号
const generateContractNo = async () => {
  try {
    const res = await request.get('/recruit/onboarding/generate-contract-no')
    return res.data || ''
  } catch (e) {
    console.log('生成合同编号失败', e)
    // 降级为本地生成
    const now = new Date()
    const dateStr = now.getFullYear().toString() + 
      String(now.getMonth() + 1).padStart(2, '0') + 
      String(now.getDate()).padStart(2, '0')
    return `ZHRL${dateStr}0001`
  }
}

// 合同编号唯一性检测
const contractNoError = ref('')
const checkContractNoUnique = async () => {
  if (!form.contractNo) {
    contractNoError.value = ''
    return
  }
  try {
    const res = await request.get('/recruit/onboarding/check-contract-no', { params: { contractNo: form.contractNo } })
    if (res.data === true) {
      contractNoError.value = '该合同编号已存在，请使用其他编号'
    } else {
      contractNoError.value = ''
    }
  } catch (e) {
    console.log('检查合同编号失败', e)
  }
}

// 加载应聘登记表数据
const loadApplicationForm = async (candidateId) => {
  try {
    const res = await request.get(`/recruit/application-form/by-candidate/${candidateId}`)
    if (res.data) {
      // 身份证号码 - 始终使用最新的应聘登记表数据
      if (res.data.idCard) {
        form.idCard = res.data.idCard
      }
      // 乙方通讯地址 = 现住地址
      if (res.data.currentAddress) {
        form.address = res.data.currentAddress
      }
    }
  } catch (e) {
    console.log('应聘登记表数据加载失败', e)
  }
}

// 加载面试审批表数据（入职日期、试用期）
const loadInterviewData = async (candidateId) => {
  try {
    const res = await request.get(`/recruit/interview/${candidateId}`)
    if (res.data) {
      // 入职日期
      if (res.data.entryDate) {
        form.entryDate = res.data.entryDate
      }
      // 试用期月数（从面试审批表同步，没有则默认6个月）
      if (res.data.probationMonths) {
        form.probationDuration = res.data.probationMonths
      } else {
        form.probationDuration = 6
      }
      // 试用期日期范围
      if (res.data.probationStart && res.data.probationEnd) {
        form.probationPeriod = [res.data.probationStart, res.data.probationEnd]
      }
      // 如果有入职日期，自动计算日期
      if (res.data.entryDate) {
        calcContractDates()
      }
    } else {
      // 没有面试数据，设置默认试用期为6个月
      form.probationDuration = 6
    }
  } catch (e) {
    console.log('面试审批表数据加载失败', e)
    // 加载失败，设置默认试用期为6个月
    form.probationDuration = 6
  }
}

const getTodayStr = () => {
  const now = new Date()
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
}

// 格式化时间显示
const formatTime = (timeStr) => {
  if (!timeStr) return ''
  try {
    const date = new Date(timeStr)
    if (isNaN(date.getTime())) return timeStr
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
  } catch {
    return timeStr
  }
}

// 判断是否是图片文件
const isImageFile = (file) => {
  const fileName = file.fileName || file.name || ''
  const imageExts = ['.jpg', '.jpeg', '.png', '.gif', '.bmp', '.webp', '.svg']
  return imageExts.some(ext => fileName.toLowerCase().endsWith(ext))
}

// OA系统基础URL
const OA_BASE_URL = 'https://oa.ahzhongheng.com'

// 预览附件（使用OA系统的file-preview页面）
const previewAttachment = (file) => {
  const fileUrl = file.fileUrl || file.url
  const fileName = file.fileName || file.name || '文件'
  if (!fileUrl) {
    ElMessage.warning('无法获取文件地址')
    return
  }
  // 使用OA系统的文件预览页面
  const encodedUrl = encodeURIComponent(fileUrl)
  const encodedName = encodeURIComponent(fileName)
  const previewUrl = `${OA_BASE_URL}/file-preview?url=${encodedUrl}&name=${encodedName}`
  window.open(previewUrl, '_blank')
}

// 预览表单附件（form.attachments中的附件）
const previewFormAttachment = (att) => {
  const fileUrl = att.fileUrl || att.url
  const fileName = att.fileName || att.name || '文件'
  if (!fileUrl) {
    ElMessage.warning('无法获取文件地址')
    return
  }
  // 使用OA系统的文件预览页面
  const encodedUrl = encodeURIComponent(fileUrl)
  const encodedName = encodeURIComponent(fileName)
  const previewUrl = `${OA_BASE_URL}/file-preview?url=${encodedUrl}&name=${encodedName}`
  window.open(previewUrl, '_blank')
}

// 根据入职日期、合同期限、试用期自动计算日期
const calcContractDates = () => {
  if (!form.entryDate) return
  
  const entryDate = new Date(form.entryDate)
  
  // 无固定期限合同的有效期限开始日期同步入职日期
  form.indefiniteStartDate = form.entryDate
  
  // 计算合同有效期限
  if (form.contractDuration) {
    const startDate = new Date(entryDate)
    const endDate = new Date(entryDate)
    if (form.contractDuration === 99) {
      // 长期合同，设置为99年后
      endDate.setFullYear(endDate.getFullYear() + 99)
    } else {
      endDate.setFullYear(endDate.getFullYear() + form.contractDuration)
    }
    endDate.setDate(endDate.getDate() - 1) // 结束日期为开始日期+年数-1天
    
    const formatDate = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    form.contractPeriod = [formatDate(startDate), formatDate(endDate)]
  }
  
  // 计算试用期
  if (form.probationDuration) {
    const startDate = new Date(entryDate)
    const endDate = new Date(entryDate)
    endDate.setMonth(endDate.getMonth() + form.probationDuration)
    endDate.setDate(endDate.getDate() - 1) // 结束日期为开始日期+月数-1天
    
    const formatDate = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    form.probationPeriod = [formatDate(startDate), formatDate(endDate)]
  }
}

// 加载已有流程实例详情
const loadInstanceDetail = async (id) => {
  try {
    const res = await request.get(`/workflow/approval/instance/${id}`)
    if (res.data) {
      const instance = res.data
      // 解析 formData 并填充表单
      if (instance.formData) {
        const formData = typeof instance.formData === 'string' ? JSON.parse(instance.formData) : instance.formData
        Object.assign(form, formData)
      }
      form.instanceId = instance.id
      form.instanceStatus = instance.status
    }
  } catch (e) {
    console.error('加载流程实例失败', e)
  }
}

// 根据候选人ID加载入职流程数据
const loadCandidateDetail = async (candidateId) => {
  try {
    const res = await request.get(`/recruit/candidate/${candidateId}`)
    if (res.data) {
      const candidate = res.data
      form.candidateId = candidate.id
      form.name = candidate.name
      form.mobile = candidate.phone
      form.idCard = candidate.idCard
      form.positionName = candidate.applyPosition
      form.deptId = candidate.applyDeptId
      form.projectId = candidate.projectId
      form.entryDate = candidate.entryDate
      form.contractNo = candidate.contractNo
      // 重建合同期限数组
      if (candidate.contractStartDate && candidate.contractEndDate) {
        form.contractPeriod = [candidate.contractStartDate, candidate.contractEndDate]
      }
      form.contractEndDate = candidate.contractEndDate
      // 重建试用期数组
      if (candidate.probationStartDate && candidate.probationEndDate) {
        form.probationPeriod = [candidate.probationStartDate, candidate.probationEndDate]
      }
      form.probationEndDate = candidate.probationEndDate
      
      // 加载入职流程扩展字段
      if (candidate.staffType) {
        form.staffType = candidate.staffType
      }
      if (candidate.signDate) {
        form.signDate = candidate.signDate
      }
      if (candidate.contractType) {
        form.contractType = candidate.contractType
      }
      if (candidate.contractDuration) {
        form.contractDuration = candidate.contractDuration
      }
      if (candidate.probationDuration) {
        form.probationDuration = candidate.probationDuration
      }
      if (candidate.socialInsurance) {
        form.socialInsurance = candidate.socialInsurance
      }
      if (candidate.salaryLevel) {
        form.salaryLevel = candidate.salaryLevel
      }
      if (candidate.address) {
        form.address = candidate.address
      }
      if (candidate.idCardAddress) {
        form.idCardAddress = candidate.idCardAddress
      }
      if (candidate.workTask) {
        form.workTask = candidate.workTask
      }
      if (candidate.positionId) {
        form.positionId = candidate.positionId
      }
      // OA审批信息
      console.log('[WorkflowDetail] candidate OA info:', candidate.oaInstanceId, candidate.oaApprovalStatus)
      if (candidate.oaInstanceId) {
        form.oaInstanceId = candidate.oaInstanceId
        console.log('[WorkflowDetail] set form.oaInstanceId:', form.oaInstanceId)
      }
      if (candidate.oaApprovalStatus) {
        form.oaApprovalStatus = candidate.oaApprovalStatus
      }
      // 解析附件JSON
      if (candidate.entryAttachments) {
        try {
          form.attachments = JSON.parse(candidate.entryAttachments)
        } catch (e) {
          console.error('解析附件失败', e)
        }
      }
      
      // 设置查看模式
      form.instanceStatus = 'submitted'
      
      // 如果没有人员类型，根据岗位名称查询
      if (!form.staffType && candidate.applyPosition) {
        await loadStaffTypeByPositionName(candidate.applyPosition)
      }
    }
  } catch (e) {
    console.error('加载候选人详情失败', e)
  }
}

// 根据岗位名称加载人员类型
const loadStaffTypeByPositionName = async (positionName) => {
  try {
    const res = await request.get('/system/position/page', {
      params: { page: 1, size: 1, keyword: positionName }
    })
    const positions = res.data?.records || []
    const matchedPosition = positions.find(p => p.positionName === positionName)
    if (matchedPosition && matchedPosition.positionLevel) {
      form.staffType = matchedPosition.positionLevel
      form.positionId = matchedPosition.id
    }
  } catch (e) {
    console.error('获取岗位人员类型失败', e)
  }
}

// OA流程状态
const oaProcessNotFound = ref(false)

// 加载OA系统的实际审批进度
const loadOaProgress = async (id, external = false) => {
  try {
    previewLoading.value = true
    const url = external ? `/oa/oa-progress/${id}?external=true` : `/oa/oa-progress/${id}`
    const res = await request.get(url)
    if (res.code === 200 && res.data) {
      oaTasks.value = res.data.tasks || []
      oaProcessNotFound.value = false
      
      // 将OA实际进度转换为oaPreview格式显示
      if (res.data.nodes && res.data.nodes.length > 0) {
        oaPreview.value = { nodes: res.data.nodes }
      } else if (oaTasks.value.length > 0) {
        // 将OA tasks转换为nodes格式
        oaPreview.value = {
          nodes: oaTasks.value.map((task, idx) => {
            // 解析附件JSON
            let attachments = []
            if (task.attachments) {
              try {
                attachments = typeof task.attachments === 'string' ? JSON.parse(task.attachments) : task.attachments
              } catch (e) {
                console.warn('解析附件失败', e)
              }
            }
            return {
              nodeName: task.taskName || task.nodeName || `节点${idx + 1}`,
              type: task.taskType !== undefined ? task.taskType : (idx === 0 ? 0 : 1),
              approvers: task.assigneeName ? [{ name: task.assigneeName, realName: task.assigneeName }] : [],
              // OA状态映射：0=待处理 1=已同意 2=已拒绝 8=等待中
              status: task.status === 1 ? 'approved' : (task.status === 2 ? 'rejected' : (task.status === 0 ? 'pending' : 'waiting')),
              statusName: task.statusName,
              comment: task.comment,
              completeTime: task.completeTime,
              nodeOrder: task.nodeOrder,
              attachments: attachments
            }
          })
        }
      }
    } else {
      // OA流程不存在
      oaProcessNotFound.value = true
    }
  } catch (e) {
    console.log('获取OA审批进度失败', e)
    oaProcessNotFound.value = true
  } finally {
    previewLoading.value = false
  }
}

// 自动重置候选人状态（当OA流程被删除时）
const autoResetCandidateStatus = async (candidateId) => {
  if (!candidateId) return
  try {
    await request.put(`/recruit/candidate/${candidateId}/status`, null, { params: { status: 'offered' } })
    ElMessage.warning('OA流程已被删除，状态已自动重置为待入职')
    form.instanceStatus = null
    oaProcessNotFound.value = false
  } catch (e) {
    console.error('自动重置状态失败', e)
  }
}

// 手动重置候选人状态
const resetCandidateStatus = async () => {
  if (!form.candidateId) return
  try {
    await request.put(`/recruit/candidate/${form.candidateId}/status`, null, { params: { status: 'offered' } })
    ElMessage.success('状态已重置，可重新发起入职审批')
    form.instanceStatus = null
    oaProcessNotFound.value = false
  } catch (e) {
    ElMessage.error('重置失败')
  }
}

onMounted(async () => {
  workflowType.value = route.query.type || 'entry'
  const instanceId = route.query.id
  const empId = route.query.empId ? parseInt(route.query.empId) : null
  const empName = route.query.empName || ''
  
  // 如果有 id 参数，加载已有流程数据
  if (instanceId) {
    if (workflowType.value === 'entry') {
      // 入职流程：id 是候选人ID，加载候选人数据
      await loadCandidateDetail(instanceId)
      // 加载OA审批进度：优先用OA实例ID，否则用候选人ID（external=true）
      console.log('[WorkflowDetail] Loading OA progress, oaInstanceId:', form.oaInstanceId)
      if (form.oaInstanceId) {
        await loadOaProgress(form.oaInstanceId, false)
      } else {
        console.log('[WorkflowDetail] No oaInstanceId, using candidateId with external=true')
        await loadOaProgress(instanceId, true)  // 用候选人ID查询
      }
    } else {
      // 其他流程：id 是工作流实例ID
      await loadInstanceDetail(instanceId)
      await loadOaProgress(instanceId, false)
    }
  }
  
  if (empId) {
    form.targetEmpId = empId
    form.title = empName ? `${empName}${typeMap[workflowType.value]}审批` : ''
  }
  
  // 入职流程默认值（仅新建时）
  if (workflowType.value === 'entry' && !instanceId) {
    form.signDate = getTodayStr()
    form.contractNo = await generateContractNo()
    form.socialInsurance = 'local'  // 默认工作地缴纳
    
    // 从招聘管理跳转过来时，填充候选人信息
    if (route.query.name) {
      form.name = route.query.name
    }
    if (route.query.mobile) {
      form.mobile = route.query.mobile
    }
    if (route.query.position) {
      form.positionName = route.query.position
      // 根据岗位名称自动填充人员类型
      await loadStaffTypeByPositionName(route.query.position)
    }
    if (route.query.idCard) {
      form.idCard = route.query.idCard
    }
    // 项目ID和部门ID
    if (route.query.projectId) {
      form.projectId = parseInt(route.query.projectId)
    }
    if (route.query.deptId) {
      form.deptId = parseInt(route.query.deptId)
    }
    
    // 保存候选人ID到表单
    if (route.query.candidateId) {
      form.candidateId = route.query.candidateId
      loadApplicationForm(route.query.candidateId)
      loadInterviewData(route.query.candidateId)
    }
  }
  
  loadEmployees()
  loadDeptTree()
  
  // 先加载OA流程配置
  await loadOaWorkflowConfigs()
  
  // 标记初始化完成
  initCompleted.value = true
  
  // 预览审批流程（仅非查看模式，查看模式下使用loadOaProgress加载的实际进度）
  if (form.staffType && !isViewMode.value) {
    previewOaWorkflow()
  }
  
  // 入职流程：自动生成可生成的附件（应聘登记表、背景调查报告、劳动合同书）
  if (workflowType.value === 'entry' && !isViewMode.value && route.query.candidateId) {
    autoGenerateAttachments()
  }
  
  // 监听页面刷新/关闭，清理孤儿文件
  window.addEventListener('beforeunload', handleBeforeUnload)
})

// 标记是否已提交（提交成功后设为true，避免删除已提交的文件）
const hasSubmitted = ref(false)

// 清理孤儿文件的函数
const cleanupOrphanFiles = async () => {
  if (hasSubmitted.value) return  // 已提交，不清理
  
  const filesToDelete = attachmentList.value
    .filter(item => item.fileUrl)
    .map(item => item.fileUrl)
  
  if (filesToDelete.length > 0) {
    console.log('[WorkflowDetail] 清理孤儿文件:', filesToDelete)
    for (const url of filesToDelete) {
      try {
        await request.delete('/file/delete', { params: { url } })
      } catch (e) {
        console.error('[WorkflowDetail] 删除文件失败:', url, e)
      }
    }
  }
}

// 页面刷新/关闭时的处理
const handleBeforeUnload = (e) => {
  if (!hasSubmitted.value && attachmentList.value.some(item => item.fileUrl)) {
    // 使用sendBeacon同步删除文件（更可靠）
    const filesToDelete = attachmentList.value
      .filter(item => item.fileUrl)
      .map(item => item.fileUrl)
    
    for (const url of filesToDelete) {
      navigator.sendBeacon(`/api/file/delete?url=${encodeURIComponent(url)}`)
    }
  }
}

// 组件卸载时清理
onBeforeUnmount(() => {
  window.removeEventListener('beforeunload', handleBeforeUnload)
  cleanupOrphanFiles()
})

// 监听表单关键字段变化，自动刷新审批流
watch(() => form.staffType, (newVal, oldVal) => {
  console.log('[WorkflowDetail] staffType changed:', oldVal, '->', newVal)
  // 只在初始化完成后且非查看模式才触发预览
  if (newVal && initCompleted.value && !isViewMode.value) {
    previewOaWorkflow()
  }
})
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  gap: 16px;
}
.card-header .title {
  font-size: 18px;
  font-weight: 600;
}
.workflow-form {
  width: 100%;
}

/* 查看模式禁用表单 */
.workflow-form.view-mode :deep(.el-input__inner),
.workflow-form.view-mode :deep(.el-textarea__inner),
.workflow-form.view-mode :deep(.el-select),
.workflow-form.view-mode :deep(.el-date-editor),
.workflow-form.view-mode :deep(.el-upload),
.workflow-form.view-mode :deep(.el-tree-select) {
  pointer-events: none;
  cursor: default;
}

.workflow-form.view-mode :deep(.el-input.is-disabled .el-input__inner),
.workflow-form.view-mode :deep(.el-textarea.is-disabled .el-textarea__inner) {
  background-color: #f5f7fa;
  color: #606266;
}

.workflow-form.view-mode :deep(.el-button) {
  display: none;
}
.workflow-form :deep(.el-form-item__label::before) {
  display: none !important;
}
.form-footer {
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid #ebeef5;
  text-align: center;
}
.period-text {
  color: #409eff;
  font-weight: 500;
  white-space: nowrap;
}
.attachment-file {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #409eff;
  cursor: pointer;
}
.attachment-file:hover {
  text-decoration: underline;
}
.attachment-file.uploaded {
  color: #67c23a;
}
.attachment-uploading {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #909399;
}
.preview-icon {
  margin-left: 4px;
  font-size: 14px;
}
.no-file {
  color: #909399;
}
.attachment-footer {
  margin-top: 8px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.attachment-tip {
  color: #e6a23c;
  font-size: 12px;
}

/* 钉钉审批流预览样式 */
.dingtalk-preview {
  margin-top: 20px;
  padding: 15px;
  background: #f8fafc;
  border-radius: 8px;
}

.dingtalk-preview .el-divider {
  margin-bottom: 15px;
}

.flow-nodes {
  margin-top: 20px;
  padding: 20px;
  background: #fff;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
}

/* 续签流程卡片样式 */
.form-card {
  margin-bottom: 20px;
}

.form-card .card-title {
  font-weight: 600;
  color: #303133;
}

.form-card :deep(.el-card__header) {
  padding: 12px 20px;
  background: #f5f7fa;
  border-bottom: 1px solid #e4e7ed;
}

.new-contract-card {
  border: 2px dashed #409eff;
}

.new-contract-card :deep(.el-card__header) {
  background: #ecf5ff;
}

.new-contract-card .card-title {
  color: #409eff;
}

/* 审批流程预览样式 - 横向 */
.timeline-section {
  margin-top: 24px;
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  border: 1px solid #ebeef5;
}

.timeline-section h4 {
  margin: 0 0 20px 0;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  padding-bottom: 12px;
  border-bottom: 1px solid #ebeef5;
}

.loading-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #909399;
  font-size: 14px;
  padding: 20px;
  justify-content: center;
}

/* 横向审批流程 */
.approval-timeline-horizontal {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  gap: 0;
  overflow-x: auto;
  padding: 16px 0;
}

.approval-step {
  display: flex;
  align-items: flex-start;
  flex-shrink: 0;
}

.step-icon {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.step-icon.icon-success {
  background: linear-gradient(135deg, #52c41a 0%, #389e0d 100%);
  box-shadow: 0 4px 12px rgba(82, 196, 26, 0.35);
}

.step-icon.icon-success::after {
  content: '✓';
  color: #fff;
  font-size: 18px;
  font-weight: bold;
}

.step-icon.icon-danger {
  background: linear-gradient(135deg, #ff4d4f 0%, #cf1322 100%);
  box-shadow: 0 4px 12px rgba(255, 77, 79, 0.35);
}

.step-icon.icon-danger::after {
  content: '×';
  color: #fff;
  font-size: 20px;
  font-weight: bold;
}

.step-icon.icon-pending {
  background: #fff;
  border: 3px solid #faad14;
  box-shadow: 0 4px 12px rgba(250, 173, 20, 0.35);
}

.step-icon.icon-waiting {
  background: #e8e8e8;
}

.step-content {
  margin-left: 12px;
  text-align: left;
  min-width: 80px;
  display: flex;
  flex-direction: column;
  justify-content: flex-start;
  position: relative;
}

.step-name {
  font-weight: 600;
  font-size: 14px;
  color: #333;
  margin-bottom: 4px;
}

.step-type {
  font-size: 12px;
  color: #999;
}

.step-approvers {
  font-size: 12px;
  color: #409eff;
  margin-top: 4px;
}

.approver-name {
  display: inline-flex;
  align-items: center;
  cursor: pointer;
  padding: 2px 6px;
  border-radius: 3px;
  background: #ecf5ff;
}

.approver-name:hover {
  background: #d9ecff;
}

.approver-close {
  margin-left: 4px;
  font-size: 12px;
  cursor: pointer;
  color: #909399;
}

.approver-close:hover {
  color: #f56c6c;
}

.step-status {
  font-size: 12px;
  font-weight: 500;
  margin-top: 2px;
}

.step-status.status-success { color: #52c41a; }
.step-status.status-danger { color: #ff4d4f; }
.step-status.status-pending { color: #faad14; }

.step-comment {
  font-size: 12px;
  color: #666;
  margin-top: 4px;
  font-style: italic;
  max-width: 140px;
  min-height: 17px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  line-height: 1.4;
  cursor: pointer;
}

.step-comment:hover {
  color: #409eff;
}

.comment-detail-box {
  margin-top: 12px;
  padding: 12px;
  background: #f9f9f9;
  border-radius: 6px;
  border: 1px solid #e8e8e8;
}

.comment-detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.comment-detail-title {
  font-weight: 600;
  color: #333;
}

.comment-detail-content {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  line-height: 1.6;
  white-space: pre-wrap;
}

.step-arrow {
  display: flex;
  align-items: flex-start;
  justify-content: center;
  width: 40px;
  color: #c0c4cc;
  font-size: 20px;
  padding-top: 10px;
}

/* 审批流程垂直样式 */
.approval-flow-vertical {
  padding: 8px 0;
}

.flow-step {
  display: flex;
  min-height: 60px;
}

.flow-step-left {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 40px;
  flex-shrink: 0;
}

.flow-step-icon {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #e6f4ff;
  color: #409eff;
  flex-shrink: 0;
}

.flow-step-icon.icon-start {
  background: #e6fffb;
  color: #13c2c2;
}

.flow-step-icon.icon-approve {
  background: #e6f4ff;
  color: #409eff;
}

.flow-step-icon.icon-approved {
  background: #f6ffed;
  color: #52c41a;
}

.flow-step-icon.icon-pending {
  background: #fff7e6;
  color: #fa8c16;
}

.flow-step-icon.icon-waiting {
  background: #f5f5f5;
  color: #999;
}

.flow-step-icon.icon-rejected {
  background: #fff1f0;
  color: #f5222d;
}

.status-tag {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 4px;
  margin-left: 8px;
}

.status-tag.status-approved {
  background: #f6ffed;
  color: #52c41a;
}

.status-tag.status-pending {
  background: #fff7e6;
  color: #fa8c16;
}

.status-tag.status-waiting {
  background: #f5f5f5;
  color: #999;
}

.status-tag.status-rejected {
  background: #fff1f0;
  color: #f5222d;
}

.flow-step-line {
  width: 2px;
  flex: 1;
  background: #e8e8e8;
  margin: 4px 0;
}

.flow-step-right {
  flex: 1;
  padding-left: 12px;
  padding-bottom: 16px;
}

.flow-step-title {
  font-size: 14px;
  font-weight: 500;
  color: #333;
  line-height: 32px;
}

.flow-step-approvers {
  margin-top: 4px;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
}

.flow-step-comment {
  margin-top: 6px;
  padding: 6px 10px;
  background: #f9f9f9;
  border-radius: 4px;
  font-size: 13px;
}

.comment-label {
  color: #999;
  margin-right: 4px;
}

.comment-text {
  color: #666;
}

.flow-step-attachments {
  margin-top: 6px;
  padding: 6px 10px;
  background: #f5f7fa;
  border-radius: 4px;
  font-size: 13px;
}

.attachments-label {
  color: #999;
  margin-right: 4px;
}

.attachments-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 4px;
}

.attachment-item {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 4px 8px;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.2s;
}

.attachment-item:hover {
  border-color: #409eff;
  color: #409eff;
}

.attachment-item .file-icon {
  font-size: 16px;
  color: #909399;
}

.attachment-item:hover .file-icon {
  color: #409eff;
}

.attachment-item .file-name {
  font-size: 12px;
  max-width: 150px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.view-attachments {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  padding: 10px 0;
}

.no-attachments {
  color: #999;
  font-size: 14px;
  padding: 10px 0;
}

.flow-step-time {
  margin-top: 4px;
  font-size: 12px;
  color: #999;
}

.approver-tag {
  display: inline-block;
  padding: 2px 10px;
  background: #f0f2f5;
  border-radius: 4px;
  font-size: 12px;
  color: #666;
}

.node-arrow {
  margin-left: 8px;
  color: #c0c4cc;
}

/* 加签按钮样式 */
.add-sign-btn {
  cursor: pointer;
  transition: all 0.3s;
}

.add-sign-btn:hover {
  transform: scale(1.1);
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.4);
}

/* 加签弹出菜单 */
.sign-popover-menu {
  padding: 4px 0;
}

.sign-menu-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  cursor: pointer;
  border-radius: 4px;
  transition: background 0.2s;
}

.sign-menu-item:hover {
  background: #f5f7fa;
}

.sign-menu-item.danger:hover {
  background: #fef0f0;
}

/* 加签人员区域 */
.sign-users-area {
  margin-top: 6px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
}

.sign-label {
  font-size: 12px;
  color: #909399;
  margin-right: 4px;
}

/* 已替换提示 */
.replaced-hint {
  font-size: 12px;
  color: #67c23a;
  margin-left: 4px;
}

/* 跳过标签 */
.skip-tag {
  display: inline-block;
  padding: 0 6px;
  margin-left: 6px;
  background: #fef0f0;
  color: #f56c6c;
  font-size: 12px;
  border-radius: 4px;
}

/* 已跳过节点样式 */
.flow-step.skipped {
  opacity: 0.5;
}

.flow-step.skipped .flow-step-title {
  text-decoration: line-through;
}

.icon-skipped {
  background: #fef0f0 !important;
  border-color: #f56c6c !important;
  color: #f56c6c;
}
</style>
