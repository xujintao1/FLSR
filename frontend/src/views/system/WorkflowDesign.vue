<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <el-button @click="goBack" text><el-icon><ArrowLeft /></el-icon> 返回</el-button>
          <span class="title">{{ isEdit ? '编辑流程' : '新建流程' }} - {{ workflowForm.workflowName || '未命名' }}</span>
        </div>
      </template>

      <el-steps :active="activeStep" finish-status="success" align-center style="margin-bottom: 30px;">
        <el-step title="基本信息" description="填写流程基本信息" />
        <el-step title="表单设计" description="设计审批表单字段" />
        <el-step title="流程设计" description="配置审批节点" />
      </el-steps>

      <!-- 第一步：基本信息 -->
      <div v-show="activeStep === 0" class="step-content">
        <el-form ref="basicFormRef" :model="workflowForm" :rules="basicRules" label-width="120px" style="max-width: 600px; margin: 0 auto;">
          <el-form-item label="流程名称" prop="workflowName">
            <el-input v-model="workflowForm.workflowName" placeholder="请输入流程名称" />
          </el-form-item>
          <el-form-item label="流程编码">
            <el-input v-model="workflowForm.workflowCode" disabled placeholder="保存后自动生成">
              <template #append>
                <el-tooltip content="系统自动生成唯一编码，用于绑定业务流程">
                  <el-icon><InfoFilled /></el-icon>
                </el-tooltip>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item label="流程类型" prop="workflowType">
            <el-select v-model="workflowForm.workflowType" placeholder="请选择流程类型" style="width: 100%;">
              <el-option v-for="(label, value) in workflowTypeMap" :key="value" :label="label" :value="value" />
            </el-select>
          </el-form-item>
          <el-form-item label="业务类型" prop="businessType">
            <el-select v-model="workflowForm.businessType" placeholder="请选择业务类型" style="width: 100%;">
              <el-option label="候选人" value="candidate" />
              <el-option label="员工" value="employee" />
              <el-option label="请假" value="leave" />
              <el-option label="其他" value="other" />
            </el-select>
          </el-form-item>
          <el-form-item label="描述">
            <el-input v-model="workflowForm.description" type="textarea" :rows="3" placeholder="请输入流程描述" />
          </el-form-item>
          <el-form-item label="状态">
            <el-switch v-model="workflowForm.status" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </el-form>
      </div>

      <!-- 第二步：表单设计 -->
      <div v-show="activeStep === 1" class="step-content">
        <div class="form-design-container">
          <div class="field-palette">
            <h4>表单组件</h4>
            <el-scrollbar height="500px">
              <div v-for="group in fieldComponentGroups" :key="group.group" class="field-group">
                <div class="group-title">{{ group.group }}</div>
                <div class="field-list">
                  <div v-for="comp in group.items" :key="comp.type" class="field-item" 
                       draggable="true" @dragstart="onDragStart($event, comp)">
                    <el-icon><component :is="comp.icon" /></el-icon>
                    <span>{{ comp.label }}</span>
                  </div>
                </div>
              </div>
            </el-scrollbar>
          </div>
          
          <div class="form-canvas" @dragover.prevent @drop="onDrop">
            <div v-if="formFields.length === 0" class="empty-hint">
              <el-empty description="拖拽左侧组件到此处设计表单" />
            </div>
            <el-row :gutter="20" v-else>
              <el-col v-for="(field, index) in formFields" :key="index" :span="field.colSpan || 24">
                <div class="form-field-item" :class="{ active: selectedFieldIndex === index }" 
                     @click="selectField(index)">
                  <div class="field-header">
                    <span class="field-label">{{ field.fieldName || '未命名字段' }}</span>
                    <span class="field-type">{{ getFieldTypeLabel(field.fieldType) }}</span>
                    <div class="field-actions">
                      <el-button type="danger" text size="small" @click.stop="removeField(index)">
                        <el-icon><Delete /></el-icon>
                      </el-button>
                    </div>
                  </div>
                  <div class="field-preview">
                    <!-- 布局组件特殊预览 -->
                    <template v-if="field.fieldType === 'row'">
                      <div class="layout-preview row-preview">
                        <div v-for="c in (field.props?.cols || 2)" :key="c" class="row-col">列{{ c }}</div>
                      </div>
                    </template>
                    <template v-else-if="field.fieldType === 'card'">
                      <el-card shadow="hover" class="layout-preview">
                        <template #header>{{ field.props?.title || '卡片标题' }}</template>
                        <span class="preview-hint">卡片内容区域</span>
                      </el-card>
                    </template>
                    <template v-else-if="field.fieldType === 'collapse'">
                      <el-collapse class="layout-preview">
                        <el-collapse-item :title="field.props?.title || '折叠面板'" name="1">
                          <span class="preview-hint">折叠内容区域</span>
                        </el-collapse-item>
                      </el-collapse>
                    </template>
                    <template v-else-if="field.fieldType === 'tabs'">
                      <el-tabs class="layout-preview" type="border-card">
                        <el-tab-pane v-for="(tab, ti) in (field.props?.tabs || ['标签1'])" :key="ti" :label="tab">
                          <span class="preview-hint">{{ tab }}内容区域</span>
                        </el-tab-pane>
                      </el-tabs>
                    </template>
                    <template v-else-if="field.fieldType === 'desc'">
                      <el-alert :title="field.props?.content || '说明文字'" type="info" :closable="false" show-icon />
                    </template>
                    <template v-else-if="field.fieldType === 'divider'">
                      <el-divider content-position="left">{{ field.props?.title || '' }}</el-divider>
                    </template>
                    <template v-else>
                      <component :is="getFieldPreview(field)" v-bind="getFieldProps(field)" disabled />
                    </template>
                  </div>
                </div>
              </el-col>
            </el-row>
          </div>

          <div class="field-config" v-if="selectedFieldIndex !== null && formFields[selectedFieldIndex]">
            <h4>字段配置</h4>
            <el-scrollbar height="500px">
              <el-form label-width="80px" size="small">
                <!-- 基础配置 -->
                <el-divider content-position="left">基础设置</el-divider>
                <el-form-item label="字段名称">
                  <el-input v-model="formFields[selectedFieldIndex].fieldName" placeholder="显示名称" />
                </el-form-item>
                <el-form-item label="字段标识">
                  <el-input v-model="formFields[selectedFieldIndex].fieldKey" placeholder="字段key" />
                </el-form-item>
                <el-form-item label="占位提示" v-if="!['switch', 'rate', 'divider', 'desc'].includes(formFields[selectedFieldIndex].fieldType)">
                  <el-input v-model="formFields[selectedFieldIndex].placeholder" placeholder="请输入..." />
                </el-form-item>
                <el-form-item label="默认值" v-if="!['upload', 'image', 'table', 'divider', 'desc'].includes(formFields[selectedFieldIndex].fieldType)">
                  <el-input v-model="formFields[selectedFieldIndex].defaultValue" />
                </el-form-item>
                
                <!-- 布局配置 -->
                <el-divider content-position="left">布局设置</el-divider>
                <el-form-item label="列宽">
                  <el-radio-group v-model="formFields[selectedFieldIndex].colSpan" size="small">
                    <el-radio-button :label="24">整行</el-radio-button>
                    <el-radio-button :label="12">1/2</el-radio-button>
                    <el-radio-button :label="8">1/3</el-radio-button>
                    <el-radio-button :label="6">1/4</el-radio-button>
                  </el-radio-group>
                </el-form-item>
                <el-form-item label="必填" v-if="!['divider', 'desc'].includes(formFields[selectedFieldIndex].fieldType)">
                  <el-switch v-model="formFields[selectedFieldIndex].isRequired" :active-value="1" :inactive-value="0" />
                </el-form-item>
                
                <!-- 选项类组件配置 -->
                <template v-if="['select', 'radio', 'checkbox'].includes(formFields[selectedFieldIndex].fieldType)">
                  <el-divider content-position="left">选项设置</el-divider>
                  <el-form-item label="多选" v-if="formFields[selectedFieldIndex].fieldType === 'select'">
                    <el-switch v-model="formFields[selectedFieldIndex].props.multiple" />
                  </el-form-item>
                  <el-form-item label="选项列表">
                    <div class="options-editor">
                      <div v-for="(opt, oi) in getOptionsArray(selectedFieldIndex)" :key="oi" class="option-row">
                        <el-input v-model="opt.label" placeholder="显示文本" size="small" style="width: 100px;" />
                        <el-input v-model="opt.value" placeholder="值" size="small" style="width: 80px; margin-left: 5px;" />
                        <el-button type="danger" text size="small" @click="removeOption(selectedFieldIndex, oi)">
                          <el-icon><Delete /></el-icon>
                        </el-button>
                      </div>
                      <el-button type="primary" text size="small" @click="addOption(selectedFieldIndex)">
                        <el-icon><Plus /></el-icon> 添加选项
                      </el-button>
                    </div>
                  </el-form-item>
                </template>
                
                <!-- 数字/金额组件配置 -->
                <template v-if="['number', 'money'].includes(formFields[selectedFieldIndex].fieldType)">
                  <el-divider content-position="left">数值设置</el-divider>
                  <el-form-item label="最小值">
                    <el-input-number v-model="formFields[selectedFieldIndex].props.min" size="small" />
                  </el-form-item>
                  <el-form-item label="最大值">
                    <el-input-number v-model="formFields[selectedFieldIndex].props.max" size="small" />
                  </el-form-item>
                  <el-form-item label="小数位">
                    <el-input-number v-model="formFields[selectedFieldIndex].props.precision" :min="0" :max="4" size="small" />
                  </el-form-item>
                </template>

                <!-- 文本组件配置 -->
                <template v-if="['input', 'textarea', 'phone', 'email', 'idcard'].includes(formFields[selectedFieldIndex].fieldType)">
                  <el-divider content-position="left">文本设置</el-divider>
                  <el-form-item label="最大长度">
                    <el-input-number v-model="formFields[selectedFieldIndex].props.maxLength" :min="1" size="small" />
                  </el-form-item>
                  <el-form-item label="行数" v-if="formFields[selectedFieldIndex].fieldType === 'textarea'">
                    <el-input-number v-model="formFields[selectedFieldIndex].props.rows" :min="2" :max="10" size="small" />
                  </el-form-item>
                </template>

                <!-- 日期组件配置 -->
                <template v-if="['date', 'datetime', 'daterange'].includes(formFields[selectedFieldIndex].fieldType)">
                  <el-divider content-position="left">日期设置</el-divider>
                  <el-form-item label="日期格式">
                    <el-select v-model="formFields[selectedFieldIndex].props.format" size="small" style="width: 100%;">
                      <el-option label="YYYY-MM-DD" value="YYYY-MM-DD" />
                      <el-option label="YYYY/MM/DD" value="YYYY/MM/DD" />
                      <el-option label="YYYY年MM月DD日" value="YYYY年MM月DD日" />
                    </el-select>
                  </el-form-item>
                </template>

                <!-- 上传组件配置 -->
                <template v-if="['upload', 'image'].includes(formFields[selectedFieldIndex].fieldType)">
                  <el-divider content-position="left">上传设置</el-divider>
                  <el-form-item label="最大数量">
                    <el-input-number v-model="formFields[selectedFieldIndex].props.limit" :min="1" :max="20" size="small" />
                  </el-form-item>
                  <el-form-item label="文件类型" v-if="formFields[selectedFieldIndex].fieldType === 'upload'">
                    <el-select v-model="formFields[selectedFieldIndex].props.accept" size="small" style="width: 100%;">
                      <el-option label="全部文件" value="" />
                      <el-option label="图片文件" value="image/*" />
                      <el-option label="文档文件" value=".doc,.docx,.pdf,.xls,.xlsx" />
                      <el-option label="压缩文件" value=".zip,.rar,.7z" />
                    </el-select>
                  </el-form-item>
                </template>

                <!-- 评分组件配置 -->
                <template v-if="formFields[selectedFieldIndex].fieldType === 'rate'">
                  <el-divider content-position="left">评分设置</el-divider>
                  <el-form-item label="最大分值">
                    <el-input-number v-model="formFields[selectedFieldIndex].props.max" :min="3" :max="10" size="small" />
                  </el-form-item>
                </template>

                <!-- 业务组件配置 -->
                <template v-if="['user', 'dept', 'position'].includes(formFields[selectedFieldIndex].fieldType)">
                  <el-divider content-position="left">选择设置</el-divider>
                  <el-form-item label="多选">
                    <el-switch v-model="formFields[selectedFieldIndex].props.multiple" />
                  </el-form-item>
                </template>

                <!-- 说明文字/分割线配置 -->
                <template v-if="formFields[selectedFieldIndex].fieldType === 'desc'">
                  <el-divider content-position="left">内容设置</el-divider>
                  <el-form-item label="说明内容">
                    <el-input v-model="formFields[selectedFieldIndex].props.content" type="textarea" :rows="3" placeholder="输入说明文字" />
                  </el-form-item>
                </template>
                <template v-if="formFields[selectedFieldIndex].fieldType === 'divider'">
                  <el-divider content-position="left">分割线设置</el-divider>
                  <el-form-item label="标题">
                    <el-input v-model="formFields[selectedFieldIndex].props.title" placeholder="可选标题" />
                  </el-form-item>
                </template>

                <!-- 布局组件配置 -->
                <template v-if="formFields[selectedFieldIndex].fieldType === 'row'">
                  <el-divider content-position="left">栅格设置</el-divider>
                  <el-form-item label="列数">
                    <el-radio-group v-model="formFields[selectedFieldIndex].props.cols" size="small">
                      <el-radio-button :label="2">2列</el-radio-button>
                      <el-radio-button :label="3">3列</el-radio-button>
                      <el-radio-button :label="4">4列</el-radio-button>
                    </el-radio-group>
                  </el-form-item>
                  <el-form-item label="列间距">
                    <el-input-number v-model="formFields[selectedFieldIndex].props.gutter" :min="0" :max="40" :step="5" size="small" />
                  </el-form-item>
                </template>
                <template v-if="formFields[selectedFieldIndex].fieldType === 'card'">
                  <el-divider content-position="left">卡片设置</el-divider>
                  <el-form-item label="卡片标题">
                    <el-input v-model="formFields[selectedFieldIndex].props.title" placeholder="输入卡片标题" />
                  </el-form-item>
                  <el-form-item label="显示边框">
                    <el-switch v-model="formFields[selectedFieldIndex].props.bordered" />
                  </el-form-item>
                </template>
                <template v-if="formFields[selectedFieldIndex].fieldType === 'collapse'">
                  <el-divider content-position="left">折叠面板设置</el-divider>
                  <el-form-item label="面板标题">
                    <el-input v-model="formFields[selectedFieldIndex].props.title" placeholder="输入面板标题" />
                  </el-form-item>
                  <el-form-item label="默认展开">
                    <el-switch v-model="formFields[selectedFieldIndex].props.expanded" />
                  </el-form-item>
                </template>
                <template v-if="formFields[selectedFieldIndex].fieldType === 'tabs'">
                  <el-divider content-position="left">标签页设置</el-divider>
                  <el-form-item label="标签列表">
                    <div class="options-editor">
                      <div v-for="(tab, ti) in formFields[selectedFieldIndex].props.tabs || []" :key="ti" class="option-row">
                        <el-input v-model="formFields[selectedFieldIndex].props.tabs[ti]" placeholder="标签名称" size="small" style="width: 150px;" />
                        <el-button type="danger" text size="small" @click="formFields[selectedFieldIndex].props.tabs.splice(ti, 1)">
                          <el-icon><Delete /></el-icon>
                        </el-button>
                      </div>
                      <el-button type="primary" text size="small" @click="formFields[selectedFieldIndex].props.tabs.push('新标签')">
                        <el-icon><Plus /></el-icon> 添加标签
                      </el-button>
                    </div>
                  </el-form-item>
                </template>
              </el-form>
            </el-scrollbar>
          </div>
        </div>
      </div>

      <!-- 第三步：流程设计 -->
      <div v-show="activeStep === 2" class="step-content">
        <div class="flow-design-container">
          <div class="flow-toolbar">
            <el-button type="primary" size="small" @click="addNode">
              <el-icon><Plus /></el-icon> 添加审批节点
            </el-button>
          </div>

          <div class="flow-canvas">
            <div class="flow-start">
              <div class="flow-node start-node">
                <el-icon><User /></el-icon>
                <span>发起人</span>
              </div>
              <div class="flow-line"></div>
            </div>

            <div v-for="(node, index) in flowNodes" :key="index" class="flow-node-wrapper">
              <div class="flow-node approve-node" :class="{ active: selectedNodeIndex === index }" 
                   @click="selectNode(index)">
                <div class="node-header">
                  <span class="node-title">{{ node.nodeName || '审批节点' + (index + 1) }}</span>
                  <el-button type="danger" text size="small" @click.stop="removeNode(index)">
                    <el-icon><Delete /></el-icon>
                  </el-button>
                </div>
                <div class="node-content">
                  <el-tag size="small" type="info">{{ approverTypeMap[node.approverType] }}</el-tag>
                  <span class="approver-names">{{ node.approverNames || '未配置' }}</span>
                </div>
              </div>
              <div class="flow-line"></div>
            </div>

            <div class="flow-end">
              <div class="flow-node end-node">
                <el-icon><CircleCheck /></el-icon>
                <span>结束</span>
              </div>
            </div>
          </div>

          <div class="node-config" v-if="selectedNodeIndex !== null && flowNodes[selectedNodeIndex]">
            <h4>节点配置</h4>
            <el-form label-width="100px" size="small">
              <el-form-item label="节点名称">
                <el-input v-model="flowNodes[selectedNodeIndex].nodeName" placeholder="请输入节点名称" />
              </el-form-item>
              <el-form-item label="节点类型">
                <el-select v-model="flowNodes[selectedNodeIndex].nodeType" style="width: 100%;">
                  <el-option label="审批" value="approve" />
                  <el-option label="通知" value="notify" />
                </el-select>
              </el-form-item>
              <el-form-item label="审批人类型">
                <el-select v-model="flowNodes[selectedNodeIndex].approverType" style="width: 100%;" 
                           @change="onApproverTypeChange(flowNodes[selectedNodeIndex])">
                  <el-option label="指定用户" value="user" />
                  <el-option label="指定角色" value="role" />
                  <el-option label="部门负责人" value="dept" />
                  <el-option label="直属领导" value="leader" />
                </el-select>
              </el-form-item>
              <el-form-item label="审批人" v-if="flowNodes[selectedNodeIndex].approverType === 'user'">
                <el-select v-model="flowNodes[selectedNodeIndex].approverIdList" multiple style="width: 100%;"
                           @change="onApproverChange(flowNodes[selectedNodeIndex])">
                  <el-option v-for="u in userList" :key="u.id" :label="u.realName" :value="u.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="审批角色" v-if="flowNodes[selectedNodeIndex].approverType === 'role'">
                <el-select v-model="flowNodes[selectedNodeIndex].approverIdList" multiple style="width: 100%;"
                           @change="onApproverChange(flowNodes[selectedNodeIndex])">
                  <el-option v-for="r in roleList" :key="r.id" :label="r.roleName" :value="r.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="必须审批">
                <el-switch v-model="flowNodes[selectedNodeIndex].isRequired" :active-value="1" :inactive-value="0" />
              </el-form-item>
            </el-form>
          </div>
        </div>
      </div>

      <!-- 底部按钮 -->
      <div class="step-footer">
        <el-button v-if="activeStep > 0" @click="prevStep">上一步</el-button>
        <el-button v-if="activeStep < 2" type="primary" @click="nextStep">下一步</el-button>
        <el-button v-if="activeStep === 2" type="success" @click="saveWorkflow" :loading="saving">
          保存流程
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { 
  ArrowLeft, Plus, Delete, User, CircleCheck, Edit, Document, Calendar, Upload, 
  List, Switch, InfoFilled, Money, Phone, Message, Postcard, ArrowDown, Select, 
  Finished, Star, Clock, OfficeBuilding, Position, Picture, EditPen, Location, 
  Grid, Minus, Files, FolderOpened, Collection
} from '@element-plus/icons-vue'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()

const isEdit = computed(() => !!route.query.id)
const activeStep = ref(0)
const saving = ref(false)
const basicFormRef = ref()

const workflowTypeMap = {
  entry: '入职审批',
  regular: '转正审批',
  leave: '离职审批',
  leave_request: '请假审批',
  transfer: '调岗审批',
  custom: '自定义'
}

const approverTypeMap = {
  user: '指定用户',
  role: '指定角色',
  dept: '部门负责人',
  leader: '直属领导'
}

const workflowForm = reactive({
  id: null,
  workflowName: '',
  workflowCode: '',
  workflowType: '',
  businessType: '',
  description: '',
  status: 1
})

const basicRules = {
  workflowName: [{ required: true, message: '请输入流程名称', trigger: 'blur' }],
  workflowType: [{ required: true, message: '请选择流程类型', trigger: 'change' }]
}

const fieldComponentGroups = [
  {
    group: '布局组件',
    items: [
      { type: 'row', label: '栅格行', icon: 'Grid', defaultProps: { gutter: 20, cols: 2 }, isLayout: true },
      { type: 'card', label: '卡片容器', icon: 'Files', defaultProps: { title: '分组标题' }, isLayout: true },
      { type: 'collapse', label: '折叠面板', icon: 'FolderOpened', defaultProps: { title: '折叠区域', expanded: true }, isLayout: true },
      { type: 'tabs', label: '标签页', icon: 'Collection', defaultProps: { tabs: ['标签1', '标签2'] }, isLayout: true },
      { type: 'divider', label: '分割线', icon: 'Minus', defaultProps: { title: '' } },
      { type: 'desc', label: '说明文字', icon: 'InfoFilled', defaultProps: { content: '这里是说明文字' } }
    ]
  },
  {
    group: '基础组件',
    items: [
      { type: 'input', label: '单行文本', icon: 'Edit', defaultProps: { maxLength: 100 } },
      { type: 'textarea', label: '多行文本', icon: 'Document', defaultProps: { maxLength: 500, rows: 3 } },
      { type: 'number', label: '数字输入', icon: 'Edit', defaultProps: { min: 0, precision: 0 } },
      { type: 'money', label: '金额', icon: 'Money', defaultProps: { min: 0, precision: 2, prefix: '¥' } },
      { type: 'phone', label: '手机号码', icon: 'Phone', defaultProps: { maxLength: 11 } },
      { type: 'email', label: '邮箱', icon: 'Message', defaultProps: {} },
      { type: 'idcard', label: '身份证号', icon: 'Postcard', defaultProps: { maxLength: 18 } }
    ]
  },
  {
    group: '选择组件',
    items: [
      { type: 'select', label: '下拉选择', icon: 'ArrowDown', defaultProps: { multiple: false } },
      { type: 'radio', label: '单选框组', icon: 'Select', defaultProps: {} },
      { type: 'checkbox', label: '多选框组', icon: 'Finished', defaultProps: {} },
      { type: 'switch', label: '开关', icon: 'Switch', defaultProps: {} },
      { type: 'rate', label: '评分', icon: 'Star', defaultProps: { max: 5 } }
    ]
  },
  {
    group: '日期时间',
    items: [
      { type: 'date', label: '日期', icon: 'Calendar', defaultProps: { format: 'YYYY-MM-DD' } },
      { type: 'datetime', label: '日期时间', icon: 'Calendar', defaultProps: { format: 'YYYY-MM-DD HH:mm' } },
      { type: 'daterange', label: '日期范围', icon: 'Calendar', defaultProps: { format: 'YYYY-MM-DD' } },
      { type: 'time', label: '时间', icon: 'Clock', defaultProps: { format: 'HH:mm' } },
      { type: 'timerange', label: '时间范围', icon: 'Clock', defaultProps: {} }
    ]
  },
  {
    group: '业务组件',
    items: [
      { type: 'user', label: '员工选择', icon: 'User', defaultProps: { multiple: false } },
      { type: 'dept', label: '部门选择', icon: 'OfficeBuilding', defaultProps: { multiple: false } },
      { type: 'position', label: '岗位选择', icon: 'Position', defaultProps: { multiple: false } }
    ]
  },
  {
    group: '高级组件',
    items: [
      { type: 'upload', label: '附件上传', icon: 'Upload', defaultProps: { limit: 5, accept: '' } },
      { type: 'image', label: '图片上传', icon: 'Picture', defaultProps: { limit: 9, accept: 'image/*' } },
      { type: 'richtext', label: '富文本', icon: 'EditPen', defaultProps: {} },
      { type: 'address', label: '地址', icon: 'Location', defaultProps: {} },
      { type: 'table', label: '明细表格', icon: 'Grid', defaultProps: { columns: [] } },
      { type: 'desc', label: '说明文字', icon: 'InfoFilled', defaultProps: { content: '' } },
      { type: 'divider', label: '分割线', icon: 'Minus', defaultProps: { title: '' } }
    ]
  }
]

// 扁平化组件列表用于查找
const fieldComponents = fieldComponentGroups.flatMap(g => g.items)

const formFields = ref([])
const selectedFieldIndex = ref(null)
const flowNodes = ref([])
const selectedNodeIndex = ref(null)
const userList = ref([])
const roleList = ref([])

const goBack = () => {
  router.push('/system/workflow')
}

const prevStep = () => {
  if (activeStep.value > 0) activeStep.value--
}

const nextStep = async () => {
  if (activeStep.value === 0) {
    const valid = await basicFormRef.value.validate().catch(() => false)
    if (!valid) return
  }
  if (activeStep.value < 2) activeStep.value++
}

const onDragStart = (event, comp) => {
  event.dataTransfer.setData('fieldType', comp.type)
  event.dataTransfer.setData('fieldProps', JSON.stringify(comp.defaultProps || {}))
}

const onDrop = (event) => {
  const fieldType = event.dataTransfer.getData('fieldType')
  const defaultProps = JSON.parse(event.dataTransfer.getData('fieldProps') || '{}')
  if (fieldType) {
    const comp = fieldComponents.find(c => c.type === fieldType)
    formFields.value.push({
      fieldName: comp?.label || '',
      fieldKey: 'field_' + Date.now(),
      fieldType: fieldType,
      placeholder: '',
      defaultValue: '',
      options: '',
      isRequired: 0,
      colSpan: 24,
      status: 1,
      props: { ...defaultProps }
    })
    selectedFieldIndex.value = formFields.value.length - 1
  }
}

const selectField = (index) => {
  selectedFieldIndex.value = index
}

const removeField = (index) => {
  formFields.value.splice(index, 1)
  if (selectedFieldIndex.value === index) {
    selectedFieldIndex.value = null
  } else if (selectedFieldIndex.value > index) {
    selectedFieldIndex.value--
  }
}

const getFieldTypeLabel = (type) => {
  const comp = fieldComponents.find(c => c.type === type)
  return comp ? comp.label : type
}

const getFieldPreview = (field) => {
  const map = {
    input: 'el-input',
    textarea: 'el-input',
    number: 'el-input-number',
    money: 'el-input-number',
    phone: 'el-input',
    email: 'el-input',
    idcard: 'el-input',
    select: 'el-select',
    radio: 'el-radio-group',
    checkbox: 'el-checkbox-group',
    date: 'el-date-picker',
    datetime: 'el-date-picker',
    daterange: 'el-date-picker',
    time: 'el-time-picker',
    timerange: 'el-time-picker',
    upload: 'el-button',
    image: 'el-button',
    switch: 'el-switch',
    rate: 'el-rate',
    user: 'el-select',
    dept: 'el-select',
    position: 'el-select',
    richtext: 'el-input',
    address: 'el-input',
    table: 'el-button',
    desc: 'el-text',
    divider: 'el-divider',
    row: 'el-tag',
    card: 'el-tag',
    collapse: 'el-tag',
    tabs: 'el-tag'
  }
  return map[field.fieldType] || 'el-input'
}

const getFieldProps = (field) => {
  const props = { placeholder: field.placeholder || '请输入', style: { width: '100%' } }
  if (field.fieldType === 'textarea' || field.fieldType === 'richtext') props.type = 'textarea'
  if (field.fieldType === 'datetime') props.type = 'datetime'
  if (field.fieldType === 'daterange') props.type = 'daterange'
  if (field.fieldType === 'timerange') props.isRange = true
  if (['upload', 'image', 'table'].includes(field.fieldType)) {
    props.type = 'primary'
    props.plain = true
  }
  if (field.fieldType === 'desc') {
    props.type = 'info'
  }
  if (field.fieldType === 'divider') {
    props.contentPosition = 'left'
  }
  // 布局组件预览
  if (['row', 'card', 'collapse', 'tabs'].includes(field.fieldType)) {
    props.type = 'warning'
    props.effect = 'plain'
  }
  return props
}

// 判断是否为布局组件
const isLayoutComponent = (type) => {
  return ['row', 'card', 'collapse', 'tabs'].includes(type)
}

// 选项编辑相关
const getOptionsArray = (index) => {
  const field = formFields.value[index]
  if (!field) return []
  try {
    if (!field.optionsArray) {
      field.optionsArray = field.options ? JSON.parse(field.options) : []
    }
    return field.optionsArray
  } catch {
    field.optionsArray = []
    return []
  }
}

const addOption = (index) => {
  const field = formFields.value[index]
  if (!field.optionsArray) field.optionsArray = []
  field.optionsArray.push({ label: '选项' + (field.optionsArray.length + 1), value: String(field.optionsArray.length + 1) })
  field.options = JSON.stringify(field.optionsArray)
}

const removeOption = (index, optIndex) => {
  const field = formFields.value[index]
  if (field.optionsArray) {
    field.optionsArray.splice(optIndex, 1)
    field.options = JSON.stringify(field.optionsArray)
  }
}

const addNode = () => {
  flowNodes.value.push({
    nodeName: '审批节点' + (flowNodes.value.length + 1),
    nodeType: 'approve',
    approverType: 'user',
    approverIds: '',
    approverNames: '',
    approverIdList: [],
    isRequired: 1,
    status: 1
  })
  selectedNodeIndex.value = flowNodes.value.length - 1
}

const selectNode = (index) => {
  selectedNodeIndex.value = index
}

const removeNode = (index) => {
  flowNodes.value.splice(index, 1)
  if (selectedNodeIndex.value === index) {
    selectedNodeIndex.value = null
  } else if (selectedNodeIndex.value > index) {
    selectedNodeIndex.value--
  }
}

const onApproverTypeChange = (node) => {
  node.approverIdList = []
  node.approverIds = ''
  node.approverNames = ''
}

const onApproverChange = (node) => {
  node.approverIds = node.approverIdList.join(',')
  if (node.approverType === 'user') {
    node.approverNames = node.approverIdList.map(id => userList.value.find(u => u.id === id)?.realName).filter(Boolean).join(',')
  } else if (node.approverType === 'role') {
    node.approverNames = node.approverIdList.map(id => roleList.value.find(r => r.id === id)?.roleName).filter(Boolean).join(',')
  }
}

const loadUsersAndRoles = async () => {
  try {
    const [userRes, roleRes] = await Promise.all([
      request.get('/system/user/list'),
      request.get('/system/role/list')
    ])
    userList.value = userRes.data || []
    roleList.value = roleRes.data || []
  } catch (e) {
    console.error('加载用户和角色失败', e)
  }
}

const loadWorkflow = async () => {
  if (!route.query.id) return
  
  try {
    const res = await request.get(`/system/workflow/${route.query.id}`)
    const data = res.data
    Object.assign(workflowForm, {
      id: data.id,
      workflowName: data.workflowName,
      workflowCode: data.workflowCode,
      workflowType: data.workflowType,
      businessType: data.businessType,
      description: data.description,
      status: data.status
    })
    
    // 加载表单字段
    const fieldsRes = await request.get(`/system/workflow/${data.id}/fields`)
    formFields.value = fieldsRes.data || []
    
    // 加载流程节点
    flowNodes.value = (data.nodes || []).map(n => ({
      ...n,
      approverIdList: n.approverIds ? n.approverIds.split(',').map(id => parseInt(id)) : []
    }))
  } catch (e) {
    console.error('加载流程失败', e)
    ElMessage.error('加载流程失败')
  }
}

const saveWorkflow = async () => {
  saving.value = true
  try {
    // 保存基本信息
    if (workflowForm.id) {
      await request.put('/system/workflow', workflowForm)
    } else {
      const res = await request.post('/system/workflow', workflowForm)
      if (res.data?.id) {
        workflowForm.id = res.data.id
        workflowForm.workflowCode = res.data.workflowCode
      }
    }

    if (workflowForm.id) {
      // 保存表单字段
      await request.post(`/system/workflow/${workflowForm.id}/fields`, formFields.value)
      
      // 保存流程节点
      const nodesToSave = flowNodes.value.map(n => ({
        nodeName: n.nodeName,
        nodeType: n.nodeType,
        approverType: n.approverType,
        approverIds: n.approverIds,
        approverNames: n.approverNames,
        isRequired: n.isRequired,
        status: n.status
      }))
      await request.post(`/system/workflow/${workflowForm.id}/nodes`, nodesToSave)
    }
    
    ElMessage.success('保存成功')
    router.push('/system/workflow')
  } catch (e) {
    console.error('保存失败', e)
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadUsersAndRoles()
  loadWorkflow()
})
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  gap: 15px;
}

.card-header .title {
  font-size: 16px;
  font-weight: bold;
}

.step-content {
  min-height: 400px;
  padding: 20px 0;
}

.step-footer {
  display: flex;
  justify-content: center;
  gap: 10px;
  padding-top: 20px;
  border-top: 1px solid #eee;
}

/* 表单设计样式 */
.form-design-container {
  display: flex;
  gap: 20px;
  min-height: 500px;
}

.field-palette {
  width: 180px;
  background: #f5f7fa;
  border-radius: 8px;
  padding: 15px;
}

.field-palette h4 {
  margin: 0 0 15px 0;
  font-size: 14px;
  color: #333;
}

.field-group {
  margin-bottom: 15px;
}

.group-title {
  font-size: 12px;
  color: #909399;
  margin-bottom: 8px;
  padding-left: 5px;
  border-left: 3px solid #409eff;
}

.field-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.field-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  background: #fff;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  cursor: move;
  font-size: 13px;
  transition: all 0.2s;
}

.field-item:hover {
  border-color: #409eff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.2);
}

.form-canvas {
  flex: 1;
  background: #fafafa;
  border: 2px dashed #dcdfe6;
  border-radius: 8px;
  padding: 20px;
  min-height: 400px;
}

.empty-hint {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.form-field-item {
  background: #fff;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  padding: 10px;
  margin-bottom: 10px;
  cursor: pointer;
  transition: all 0.2s;
}

.form-field-item:hover,
.form-field-item.active {
  border-color: #409eff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.2);
}

.field-header {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
}

.field-label {
  font-weight: bold;
  color: #333;
}

.field-type {
  margin-left: 10px;
  font-size: 12px;
  color: #909399;
}

.field-actions {
  margin-left: auto;
}

.field-preview {
  pointer-events: none;
}

.field-config {
  width: 280px;
  background: #f5f7fa;
  border-radius: 8px;
  padding: 15px;
}

.field-config h4 {
  margin: 0 0 15px 0;
  font-size: 14px;
  color: #333;
}

.options-editor {
  width: 100%;
}

.option-row {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
}

/* 布局组件预览样式 */
.layout-preview {
  width: 100%;
}

.row-preview {
  display: flex;
  gap: 10px;
}

.row-col {
  flex: 1;
  height: 40px;
  background: #f0f9eb;
  border: 1px dashed #67c23a;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #67c23a;
}

.preview-hint {
  color: #909399;
  font-size: 12px;
}

.layout-preview :deep(.el-card__header) {
  padding: 10px 15px;
  font-size: 13px;
}

.layout-preview :deep(.el-card__body) {
  padding: 15px;
}

.layout-preview :deep(.el-collapse-item__header) {
  font-size: 13px;
}

.layout-preview :deep(.el-tabs__item) {
  font-size: 12px;
}

/* 流程设计样式 */
.flow-design-container {
  display: flex;
  gap: 20px;
}

.flow-toolbar {
  margin-bottom: 15px;
}

.flow-canvas {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 20px;
  background: #fafafa;
  border-radius: 8px;
  min-height: 400px;
}

.flow-node {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 160px;
  padding: 15px;
  background: #fff;
  border: 2px solid #dcdfe6;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.flow-node.start-node {
  background: #e6f7ff;
  border-color: #91d5ff;
}

.flow-node.end-node {
  background: #f6ffed;
  border-color: #b7eb8f;
}

.flow-node.approve-node {
  min-height: 80px;
}

.flow-node.approve-node:hover,
.flow-node.approve-node.active {
  border-color: #409eff;
  box-shadow: 0 2px 12px rgba(64, 158, 255, 0.3);
}

.flow-node-wrapper {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.flow-line {
  width: 2px;
  height: 30px;
  background: #dcdfe6;
  position: relative;
}

.flow-line::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: -4px;
  border: 5px solid transparent;
  border-top-color: #dcdfe6;
}

.node-header {
  display: flex;
  align-items: center;
  width: 100%;
  margin-bottom: 8px;
}

.node-title {
  flex: 1;
  font-weight: bold;
  font-size: 13px;
}

.node-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  font-size: 12px;
}

.approver-names {
  color: #606266;
  max-width: 140px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.node-config {
  width: 300px;
  background: #f5f7fa;
  border-radius: 8px;
  padding: 15px;
}

.node-config h4 {
  margin: 0 0 15px 0;
  font-size: 14px;
  color: #333;
}
</style>
