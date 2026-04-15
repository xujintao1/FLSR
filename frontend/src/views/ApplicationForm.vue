<template>
  <div class="application-form-container">
    <!-- 预览模式 -->
    <template v-if="isPreview">
      
      <!-- 预览表格 -->
      <div class="preview-table-container">
        <div 
          class="preview-table-wrapper"
          ref="tableWrapperRef"
          @touchstart="onTouchStart"
          @touchmove="onTouchMove"
          @touchend="onTouchEnd"
        >
          <div class="table-zoom-wrapper" :style="{ transform: `scale(${zoomScale})`, transformOrigin: 'top left' }">
            <table class="reg-table">
          <tr>
            <td colspan="10" class="table-title">应聘登记表</td>
          </tr>
          <tr>
            <td colspan="10" class="notice-cell">
              <span class="notice-label">应聘职位：</span>{{ form.applyPosition }}
            </td>
          </tr>
          <tr>
            <td colspan="10" class="notice-cell notice-warn"><strong>特别说明：</strong>请您真实、准确填报材料，如后续发现存在不诚信行为，我司有权暂销录用意向或解除劳动合同，一切责任或损失由本人承担。</td>
          </tr>
          <!-- 基本信息第一行 -->
          <tr>
            <td class="label-cell">姓名</td>
            <td class="value-cell">{{ form.name }}</td>
            <td class="label-cell">性别</td>
            <td class="value-cell">{{ form.gender }}</td>
            <td class="label-cell">出生年月</td>
            <td class="value-cell">{{ form.birthDate }}</td>
            <td class="label-cell">婚姻状况</td>
            <td class="value-cell">{{ form.maritalStatus }}</td>
            <td class="label-cell">民族</td>
            <td class="value-cell">{{ form.ethnicity }}</td>
          </tr>
          <!-- 基本信息第二行 -->
          <tr>
            <td class="label-cell">最高学历</td>
            <td class="value-cell">{{ form.education }}</td>
            <td class="label-cell">专业</td>
            <td class="value-cell">{{ form.major }}</td>
            <td class="label-cell">身高(cm)</td>
            <td class="value-cell">{{ form.height }}</td>
            <td class="label-cell">体重(kg)</td>
            <td class="value-cell" colspan="3">{{ form.weight }}</td>
          </tr>
          <!-- 基本信息第三行 -->
          <tr>
            <td class="label-cell">籍贯</td>
            <td class="value-cell">{{ form.nativePlace }}</td>
            <td class="label-cell">政治面貌</td>
            <td class="value-cell">{{ form.politicalStatus }}</td>
            <td class="label-cell">联系电话</td>
            <td class="value-cell">{{ form.phone }}</td>
            <td class="label-cell">身份证号</td>
            <td class="value-cell" colspan="3">{{ form.idCard }}</td>
          </tr>
          <!-- 户口所在地 -->
          <tr>
            <td class="label-cell">户口所在地</td>
            <td class="value-cell" colspan="9">{{ form.domicile }}</td>
          </tr>
          <!-- 现住地址 -->
          <tr>
            <td class="label-cell">现住地址</td>
            <td class="value-cell" colspan="9">{{ form.currentAddress }}</td>
          </tr>
          <!-- 紧急联系人 -->
          <tr>
            <td class="label-cell">紧急联系人</td>
            <td class="value-cell" colspan="2">{{ form.emergencyContact }}</td>
            <td class="label-cell">与联系人关系</td>
            <td class="value-cell" colspan="2">{{ form.emergencyRelation }}</td>
            <td class="label-cell">紧急联系人<br/>联系方式</td>
            <td class="value-cell" colspan="3">{{ form.emergencyPhone }}</td>
          </tr>
          <!-- 教育经历 -->
          <tr>
            <td class="label-cell section-label" :rowspan="educationList.length + 1">教<br/>育<br/>经<br/>历</td>
            <td class="header-cell" colspan="2">教育起止日期</td>
            <td class="header-cell" colspan="3">毕业学校</td>
            <td class="header-cell" colspan="2">所学专业</td>
            <td class="header-cell" colspan="2">学历</td>
          </tr>
          <tr v-for="(edu, idx) in educationList" :key="'edu'+idx">
            <td class="value-cell" colspan="2">{{ edu.period }}</td>
            <td class="value-cell" colspan="3">{{ edu.school }}</td>
            <td class="value-cell" colspan="2">{{ edu.major }}</td>
            <td class="value-cell" colspan="2">{{ edu.degree }}</td>
          </tr>
          <!-- 工作经历 -->
          <tr>
            <td class="label-cell section-label" :rowspan="workList.length + 1">工<br/>作<br/>经<br/>历</td>
            <td class="header-cell" colspan="2">工作起止日期</td>
            <td class="header-cell" colspan="2">工作单位</td>
            <td class="header-cell" colspan="2">部门及职位</td>
            <td class="header-cell" colspan="3">工作证明人及联系方式</td>
          </tr>
          <tr v-for="(work, idx) in workList" :key="'work'+idx">
            <td class="value-cell" colspan="2">{{ work.period }}</td>
            <td class="value-cell" colspan="2">{{ work.company }}</td>
            <td class="value-cell" colspan="2">{{ work.position }}</td>
            <td class="value-cell" colspan="3">{{ work.reference }}</td>
          </tr>
          <!-- 家庭关系 -->
          <tr>
            <td class="label-cell section-label" :rowspan="familyList.length + 1">家<br/>庭<br/>关<br/>系</td>
            <td class="header-cell" colspan="2">成员姓名</td>
            <td class="header-cell" colspan="2">关系</td>
            <td class="header-cell" colspan="3">工作单位及职务</td>
            <td class="header-cell" colspan="2">联系电话</td>
          </tr>
          <tr v-for="(member, idx) in familyList" :key="'family'+idx">
            <td class="value-cell" colspan="2">{{ member.name }}</td>
            <td class="value-cell" colspan="2">{{ member.relation }}</td>
            <td class="value-cell" colspan="3">{{ member.work }}</td>
            <td class="value-cell" colspan="2">{{ member.phone }}</td>
          </tr>
          <!-- 工作技能 -->
          <tr>
            <td colspan="10" class="info-cell"><span class="info-label">主要工作技能：</span>1、外语：{{ form.foreignLanguage || '-' }}&nbsp;&nbsp;2、电脑软件：{{ computerSkillsList.join('、') || '-' }}</td>
          </tr>
          <!-- 其他信息 -->
          <tr>
            <td colspan="10" class="info-cell"><span class="info-label">是否有亲属在公司任职：</span>{{ form.hasRelativeInCompany }}<template v-if="form.hasRelativeInCompany === '有'">（姓名：{{ form.relativeName }}，任职：{{ form.relativePosition }}）</template></td>
          </tr>
          <tr>
            <td class="label-cell">是否有传染病</td>
            <td class="value-cell">{{ form.hasInfectiousDisease }}</td>
            <td class="label-cell">重大疾病</td>
            <td class="value-cell">{{ form.hasMajorIllness }}</td>
            <td class="label-cell">能否加班</td>
            <td class="value-cell">{{ form.canOvertime }}</td>
            <td class="label-cell">能否出差</td>
            <td class="value-cell">{{ form.canBusinessTrip }}</td>
            <td class="label-cell">能否调岗</td>
            <td class="value-cell">{{ form.canRelocate }}</td>
          </tr>
          <tr>
            <td class="label-cell">期望薪资</td>
            <td class="value-cell" colspan="4">{{ form.expectedSalary }}</td>
            <td class="label-cell">预计到岗时间</td>
            <td class="value-cell" colspan="4">{{ form.expectedStartDate }}</td>
          </tr>
          <!-- 承诺 -->
          <tr>
            <td colspan="10" class="promise-cell">
              <div class="promise-title">本人承诺：</div>
              <div class="promise-content">
                1、上述所填写内容无任何虚假信息；<br/>
                2、过往履历中无违反法律、法规或所在单位规章制度的行为；<br/>
                3、如存在违背以上情况，愿意承担全部责任，直至辞退并无经济补偿；<br/>
                4、同意公司在事先征求本人同意的情况下，对本人过往经历进行核查。
              </div>
            </td>
          </tr>
          <!-- 签名 -->
          <tr>
            <td class="label-cell">签名</td>
            <td class="value-cell" colspan="4">
              <img v-if="signatureImage" :src="signatureImage" class="signature-preview-img" />
              <span v-else>未签名</span>
            </td>
            <td class="label-cell">日期</td>
            <td class="value-cell" colspan="4">{{ form.signDate }}</td>
          </tr>
            </table>
          </div>
        </div>
      </div>
      <!-- 底部操作按钮 -->
      <div class="preview-footer">
        <el-button @click="goBackToEdit" :icon="ArrowLeft">返回修改</el-button>
        <el-button type="primary" @click="confirmSubmit" :loading="submitting">确认提交</el-button>
      </div>
    </template>

    <!-- 填写模式 -->
    <template v-else>
    <!-- 头部 -->
    <div class="form-header">
      <div class="company-logo">
        <img src="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'%3E%3Crect fill='%23409EFF' width='100' height='100' rx='10'/%3E%3Ctext x='50' y='60' font-size='40' fill='white' text-anchor='middle' font-weight='bold'%3E中恒%3C/text%3E%3C/svg%3E" alt="中恒集团" class="logo-img" />
        <span class="company-name">中恒集团</span>
      </div>
      <h1 class="form-title">应聘登记表</h1>
    </div>

    <!-- 提示信息 -->
    <div class="form-notice">
      <p><strong>特别说明：</strong>请您真实、准确填报材料，如后续发现存在不诚信行为，我司有权暂销录用意向或解除劳动合同，一切责任或损失由您本人承担。</p>
    </div>

    <!-- 表单内容 -->
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="main-form">
      <!-- 应聘职位 -->
      <div class="form-section">
        <div class="section-title">应聘职位</div>
        <el-form-item prop="applyPosition">
          <el-input v-model="form.applyPosition" placeholder="请输入应聘职位" />
        </el-form-item>
      </div>

      <!-- 基本信息 -->
      <div class="form-section">
        <div class="section-title">基本信息</div>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="12">
            <el-form-item label="姓名" prop="name">
              <el-input v-model="form.name" placeholder="请输入姓名" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="性别" prop="gender">
              <el-radio-group v-model="form.gender">
                <el-radio label="男">男</el-radio>
                <el-radio label="女">女</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="12">
            <el-form-item label="出生年月" prop="birthDate">
              <el-date-picker v-model="form.birthDate" type="month" placeholder="选择出生年月" format="YYYY-MM" value-format="YYYY-MM" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="婚姻状况" prop="maritalStatus">
              <el-select v-model="form.maritalStatus" placeholder="请选择" style="width: 100%">
                <el-option label="未婚" value="未婚" />
                <el-option label="已婚" value="已婚" />
                <el-option label="离异" value="离异" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="12">
            <el-form-item label="民族" prop="ethnicity">
              <el-input v-model="form.ethnicity" placeholder="请输入民族" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="最高学历" prop="education">
              <el-select v-model="form.education" placeholder="请选择" style="width: 100%">
                <el-option label="初中及以下" value="初中及以下" />
                <el-option label="高中/中专" value="高中/中专" />
                <el-option label="大专" value="大专" />
                <el-option label="本科" value="本科" />
                <el-option label="硕士" value="硕士" />
                <el-option label="博士" value="博士" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="12">
            <el-form-item label="专业" prop="major">
              <el-input v-model="form.major" placeholder="请输入专业" />
            </el-form-item>
          </el-col>
          <el-col :xs="12" :sm="6">
            <el-form-item label="身高(cm)">
              <el-input v-model="form.height" placeholder="请输入" />
            </el-form-item>
          </el-col>
          <el-col :xs="12" :sm="6">
            <el-form-item label="体重(kg)">
              <el-input v-model="form.weight" placeholder="请输入" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="12">
            <el-form-item label="政治面貌">
              <el-select v-model="form.politicalStatus" placeholder="请选择" style="width: 100%">
                <el-option label="群众" value="群众" />
                <el-option label="党员" value="党员" />
                <el-option label="团员" value="团员" />
                <el-option label="其他" value="其他" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="联系电话" prop="phone">
              <el-input v-model="form.phone" placeholder="请输入联系电话" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="12">
            <el-form-item label="身份证号码" prop="idCard">
              <el-input v-model="form.idCard" placeholder="请输入身份证号码" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="籍贯">
              <el-input v-model="form.nativePlace" placeholder="请输入籍贯" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="户口所在地">
          <el-input v-model="form.domicile" placeholder="请输入户口所在地" />
        </el-form-item>
        <el-form-item label="现住地址">
          <el-input v-model="form.currentAddress" placeholder="请输入现住地址" />
        </el-form-item>
      </div>

      <!-- 紧急联系人 -->
      <div class="form-section">
        <div class="section-title">紧急联系人</div>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="8">
            <el-form-item label="联系人姓名">
              <el-input v-model="form.emergencyContact" placeholder="请输入姓名" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-form-item label="与联系人关系">
              <el-input v-model="form.emergencyRelation" placeholder="如：父母、配偶" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-form-item label="联系方式">
              <el-input v-model="form.emergencyPhone" placeholder="请输入联系电话" />
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 教育经历 -->
      <div class="form-section">
        <div class="section-title">
          <span>教育经历</span>
          <el-button type="primary" link @click="addEducation">+ 添加</el-button>
        </div>
        <div v-for="(edu, index) in educationList" :key="index" class="list-item">
          <div class="list-item-header" v-if="educationList.length > 1">
            <span class="item-index">第 {{ index + 1 }} 条</span>
            <el-button type="danger" link size="small" @click="removeEducation(index)">删除</el-button>
          </div>
          <el-row :gutter="12">
            <el-col :xs="24" :sm="12">
              <el-form-item label="教育起止日期">
                <el-input v-model="edu.period" placeholder="如：2018.09-2022.06" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="毕业学校">
                <el-input v-model="edu.school" placeholder="请输入学校名称" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="所学专业">
                <el-input v-model="edu.major" placeholder="请输入专业" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="学历">
                <el-input v-model="edu.degree" placeholder="如：本科" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- 工作经历 -->
      <div class="form-section">
        <div class="section-title">
          <span>工作经历</span>
          <el-button type="primary" link @click="addWork">+ 添加</el-button>
        </div>
        <div v-for="(work, index) in workList" :key="index" class="list-item">
          <div class="list-item-header" v-if="workList.length > 1">
            <span class="item-index">第 {{ index + 1 }} 条</span>
            <el-button type="danger" link size="small" @click="removeWork(index)">删除</el-button>
          </div>
          <el-row :gutter="12">
            <el-col :xs="24" :sm="12">
              <el-form-item label="工作起止日期">
                <el-input v-model="work.period" placeholder="如：2020.07-2023.06" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="工作单位">
                <el-input v-model="work.company" placeholder="请输入公司名称" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="部门及职位">
                <el-input v-model="work.position" placeholder="如：技术部/工程师" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="证明人及联系方式">
                <el-input v-model="work.reference" placeholder="姓名/电话" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- 家庭关系 -->
      <div class="form-section">
        <div class="section-title">
          <span>家庭关系</span>
          <el-button type="primary" link @click="addFamily">+ 添加</el-button>
        </div>
        <div v-for="(member, index) in familyList" :key="index" class="list-item">
          <div class="list-item-header" v-if="familyList.length > 1">
            <span class="item-index">第 {{ index + 1 }} 位</span>
            <el-button type="danger" link size="small" @click="removeFamily(index)">删除</el-button>
          </div>
          <el-row :gutter="12">
            <el-col :xs="12" :sm="6">
              <el-form-item label="成员姓名">
                <el-input v-model="member.name" placeholder="请输入姓名" />
              </el-form-item>
            </el-col>
            <el-col :xs="12" :sm="6">
              <el-form-item label="关系">
                <el-input v-model="member.relation" placeholder="如：父亲" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="6">
              <el-form-item label="工作单位及职务">
                <el-input v-model="member.work" placeholder="请输入" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="6">
              <el-form-item label="联系电话">
                <el-input v-model="member.phone" placeholder="请输入电话" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- 主要工作技能 -->
      <div class="form-section">
        <div class="section-title">主要工作技能</div>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="12">
            <el-form-item label="外语水平">
              <el-radio-group v-model="form.foreignLanguage">
                <el-radio label="熟练">熟练</el-radio>
                <el-radio label="一般">一般</el-radio>
                <el-radio label="不会">不会</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="电脑软件">
              <el-checkbox-group v-model="computerSkillsList" class="mobile-checkbox-group">
                <el-checkbox label="Word">Word</el-checkbox>
                <el-checkbox label="Excel">Excel</el-checkbox>
                <el-checkbox label="PPT">PPT</el-checkbox>
                <el-checkbox label="AutoCAD">AutoCAD</el-checkbox>
              </el-checkbox-group>
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 其他信息 -->
      <div class="form-section">
        <div class="section-title">其他信息</div>
        <el-form-item label="是否有亲属在我们公司任职">
          <div class="relative-wrapper">
            <el-radio-group v-model="form.hasRelativeInCompany" @change="onRelativeChange">
              <el-radio label="无">无</el-radio>
              <el-radio label="有">有</el-radio>
            </el-radio-group>
            <div v-if="form.hasRelativeInCompany === '有'" class="relative-inputs">
              <div class="relative-input-item">
                <span>姓名：</span>
                <el-input v-model="form.relativeName" placeholder="姓名" />
              </div>
              <div class="relative-input-item">
                <span>任职：</span>
                <el-input v-model="form.relativePosition" placeholder="职位" />
              </div>
            </div>
          </div>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="12">
            <el-form-item label="是否有传染病">
              <el-radio-group v-model="form.hasInfectiousDisease">
                <el-radio label="有">有</el-radio>
                <el-radio label="没有">没有</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="最近两年是否有重大疾病">
              <el-radio-group v-model="form.hasMajorIllness">
                <el-radio label="有">有</el-radio>
                <el-radio label="没有">没有</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="8">
            <el-form-item label="能否接受加班">
              <el-radio-group v-model="form.canOvertime">
                <el-radio label="能">能</el-radio>
                <el-radio label="不能">不能</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-form-item label="能否接受出差">
              <el-radio-group v-model="form.canBusinessTrip">
                <el-radio label="能">能</el-radio>
                <el-radio label="不能">不能</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-form-item label="能否接受调岗">
              <el-radio-group v-model="form.canRelocate">
                <el-radio label="能">能</el-radio>
                <el-radio label="不能">不能</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :xs="24" :sm="12">
            <el-form-item label="期望薪资">
              <el-input v-model="form.expectedSalary" placeholder="请输入期望薪资" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="预计到岗时间">
              <el-date-picker v-model="form.expectedStartDate" type="date" placeholder="选择到岗日期" format="YYYY-MM-DD" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 本人承诺 -->
      <div class="form-section commitment-section">
        <div class="section-title">本人承诺</div>
        <div class="commitment-text">
          <p>1、上述所填写内容无任何虚假信息（包括但不限于：身份证明作假；学历信息不符；薪酬信息与本人提供的证明材料不符；工作经历、以往工作单位名称、职位、入职离职时间与事实不符等）；</p>
          <p>2、过往履历中无违反法律、法规或所在单位规章制度的行为；</p>
          <p>3、如存在违背以上情况，愿意承担全部责任，直至辞退并无经济补偿；</p>
          <p>4、同意公司在事先征求本人同意的情况下，对本人过往经历进行核查。</p>
        </div>
        <el-row :gutter="12" style="margin-top: 20px">
          <el-col :xs="24" :sm="12">
            <el-form-item label="手写签名">
              <div class="signature-container">
                <canvas 
                  ref="signatureCanvas" 
                  class="signature-canvas"
                  @mousedown="startDrawing"
                  @mousemove="draw"
                  @mouseup="stopDrawing"
                  @mouseleave="stopDrawing"
                  @touchstart.prevent="startDrawingTouch"
                  @touchmove.prevent="drawTouch"
                  @touchend="stopDrawing"
                ></canvas>
                <div class="signature-actions">
                  <el-button size="small" @click="clearSignature">清除</el-button>
                </div>
                <p v-if="!hasSignature" class="signature-hint">请在上方区域内手写签名</p>
              </div>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="日期">
              <el-date-picker v-model="form.signDate" type="date" placeholder="选择日期" format="YYYY-MM-DD" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 查看按钮 -->
      <div class="form-actions">
        <el-button type="primary" size="large" @click="previewForm" class="submit-btn">
          查看应聘登记表
        </el-button>
      </div>
    </el-form>
    </template>

    <!-- 提交成功弹窗 -->
    <el-dialog v-model="successVisible" title="提交成功" width="90%" :show-close="false" :close-on-click-modal="false" center>
      <div class="success-content">
        <el-icon class="success-icon" color="#67c23a" :size="60"><CircleCheck /></el-icon>
        <p class="success-text">您的应聘登记表已成功提交！</p>
        <p class="success-hint">我们会尽快审核您的信息，请保持电话畅通。</p>
      </div>
      <template #footer>
        <el-button type="primary" @click="closePage">返回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { CircleCheck, ArrowLeft, ZoomIn, ZoomOut } from '@element-plus/icons-vue'
import axios from 'axios'

const formRef = ref(null)
const submitting = ref(false)
const successVisible = ref(false)
const isPreview = ref(false)
const signatureImage = ref('')

// 缩放相关
const tableWrapperRef = ref(null)
const zoomScale = ref(0.37) // 默认37%缩放，让表格能在一页内显示
const minZoom = 0.3
const maxZoom = 2
let initialDistance = 0
let initialScale = 1

// 缩放控制函数
const zoomIn = () => {
  zoomScale.value = Math.min(maxZoom, zoomScale.value + 0.1)
}

const zoomOut = () => {
  zoomScale.value = Math.max(minZoom, zoomScale.value - 0.1)
}

const resetZoom = () => {
  zoomScale.value = 0.5
}

// 触摸缩放处理
const getDistance = (touches) => {
  return Math.hypot(
    touches[0].clientX - touches[1].clientX,
    touches[0].clientY - touches[1].clientY
  )
}

const onTouchStart = (e) => {
  if (e.touches.length === 2) {
    initialDistance = getDistance(e.touches)
    initialScale = zoomScale.value
  }
}

const onTouchMove = (e) => {
  if (e.touches.length === 2) {
    e.preventDefault()
    const currentDistance = getDistance(e.touches)
    const scale = (currentDistance / initialDistance) * initialScale
    zoomScale.value = Math.min(maxZoom, Math.max(minZoom, scale))
  }
}

const onTouchEnd = () => {
  initialDistance = 0
}

// 签名画布相关
const signatureCanvas = ref(null)
const isDrawing = ref(false)
const hasSignature = ref(false)
let ctx = null

// 表单数据
const form = reactive({
  applyPosition: '',
  name: '',
  gender: '',
  birthDate: '',
  maritalStatus: '',
  ethnicity: '',
  education: '',
  major: '',
  height: '',
  weight: '',
  politicalStatus: '',
  phone: '',
  idCard: '',
  nativePlace: '',
  domicile: '',
  currentAddress: '',
  emergencyContact: '',
  emergencyRelation: '',
  emergencyPhone: '',
  foreignLanguage: '',
  hasRelativeInCompany: '无',
  relativeName: '',
  relativePosition: '',
  hasInfectiousDisease: '没有',
  hasMajorIllness: '没有',
  canOvertime: '能',
  canBusinessTrip: '能',
  canRelocate: '能',
  expectedSalary: '',
  expectedStartDate: '',
  signature: '',
  signDate: ''
})

// 电脑技能列表
const computerSkillsList = ref([])

// 教育经历
const educationList = ref([{ period: '', school: '', major: '', degree: '' }])

// 工作经历
const workList = ref([{ period: '', company: '', position: '', reference: '' }])

// 家庭成员
const familyList = ref([{ name: '', relation: '', work: '', phone: '' }])

// 表单验证规则
const rules = {
  applyPosition: [{ required: true, message: '请输入应聘职位', trigger: 'blur' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  phone: [{ required: true, message: '请输入联系电话', trigger: 'blur' }],
  idCard: [{ required: true, message: '请输入身份证号码', trigger: 'blur' }]
}

// 添加教育经历
const addEducation = () => {
  educationList.value.push({ period: '', school: '', major: '', degree: '' })
}

// 删除教育经历
const removeEducation = (index) => {
  educationList.value.splice(index, 1)
}

// 添加工作经历
const addWork = () => {
  workList.value.push({ period: '', company: '', position: '', reference: '' })
}

// 删除工作经历
const removeWork = (index) => {
  workList.value.splice(index, 1)
}

// 添加家庭成员
const addFamily = () => {
  familyList.value.push({ name: '', relation: '', work: '', phone: '' })
}

// 删除家庭成员
const removeFamily = (index) => {
  familyList.value.splice(index, 1)
}

// 亲属变更
const onRelativeChange = (val) => {
  if (val === '无') {
    form.relativeName = ''
    form.relativePosition = ''
  }
}

// 预览表单
const previewForm = async () => {
  try {
    await formRef.value.validate()
    // 保存签名图片
    signatureImage.value = getSignatureData()
    isPreview.value = true
    // 滚动到顶部
    window.scrollTo(0, 0)
  } catch (error) {
    ElMessage.error('请填写必填项')
  }
}

// 返回编辑
const goBackToEdit = () => {
  isPreview.value = false
  // 重新初始化签名画布
  nextTick(() => {
    initSignatureCanvas()
    // 如果有签名图片，重新绘制到画布
    if (signatureImage.value) {
      const img = new Image()
      img.onload = () => {
        const canvas = signatureCanvas.value
        if (canvas && ctx) {
          ctx.drawImage(img, 0, 0)
          hasSignature.value = true
        }
      }
      img.src = signatureImage.value
    }
  })
}

// 确认提交
const confirmSubmit = async () => {
  try {
    submitting.value = true
    
    // 构建提交数据
    const submitData = {
      ...form,
      signature: signatureImage.value,
      computerSkills: computerSkillsList.value.join(','),
      educationHistory: JSON.stringify(educationList.value),
      workHistory: JSON.stringify(workList.value),
      familyMembers: JSON.stringify(familyList.value)
    }
    
    // 获取API基础URL
    const baseUrl = import.meta.env.VITE_API_BASE_URL || ''
    await axios.post(`${baseUrl}/api/public/application-form`, submitData)
    
    successVisible.value = true
  } catch (error) {
    if (error.response) {
      ElMessage.error(error.response.data?.msg || '提交失败，请稍后重试')
    } else if (error !== false) {
      ElMessage.error('请填写必填项')
    }
  } finally {
    submitting.value = false
  }
}

// 关闭页面
const closePage = () => {
  // 微信内置浏览器
  if (typeof WeixinJSBridge !== 'undefined') {
    WeixinJSBridge.call('closeWindow')
    return
  }
  // 尝试关闭窗口
  window.close()
  // 如果窗口没有关闭，则返回上一页或显示提示
  setTimeout(() => {
    if (!window.closed) {
      // 尝试返回上一页，如果没有历史记录则显示提示
      if (window.history.length > 1) {
        window.history.back()
      } else {
        ElMessage.success('您可以关闭此页面了')
      }
    }
  }, 100)
}

// 重置表单
const resetForm = () => {
  successVisible.value = false
  isPreview.value = false
  formRef.value.resetFields()
  Object.keys(form).forEach(key => {
    if (['hasRelativeInCompany'].includes(key)) {
      form[key] = '无'
    } else if (['hasInfectiousDisease', 'hasMajorIllness'].includes(key)) {
      form[key] = '没有'
    } else if (['canOvertime', 'canBusinessTrip', 'canRelocate'].includes(key)) {
      form[key] = '能'
    } else {
      form[key] = ''
    }
  })
  computerSkillsList.value = []
  educationList.value = [{ period: '', school: '', major: '', degree: '' }]
  workList.value = [{ period: '', company: '', position: '', reference: '' }]
  familyList.value = [{ name: '', relation: '', work: '', phone: '' }]
  
  // 清除签名
  clearSignature()
}

// 初始化签名画布
const initSignatureCanvas = () => {
  nextTick(() => {
    const canvas = signatureCanvas.value
    if (canvas) {
      const container = canvas.parentElement
      canvas.width = container.offsetWidth
      canvas.height = 160
      ctx = canvas.getContext('2d')
      ctx.strokeStyle = '#000'
      ctx.lineWidth = 2
      ctx.lineCap = 'round'
      ctx.lineJoin = 'round'
    }
  })
}

// 开始绘制（鼠标）
const startDrawing = (e) => {
  isDrawing.value = true
  const rect = signatureCanvas.value.getBoundingClientRect()
  ctx.beginPath()
  ctx.moveTo(e.clientX - rect.left, e.clientY - rect.top)
}

// 绘制（鼠标）
const draw = (e) => {
  if (!isDrawing.value) return
  hasSignature.value = true
  const rect = signatureCanvas.value.getBoundingClientRect()
  ctx.lineTo(e.clientX - rect.left, e.clientY - rect.top)
  ctx.stroke()
}

// 开始绘制（触摸）
const startDrawingTouch = (e) => {
  isDrawing.value = true
  const rect = signatureCanvas.value.getBoundingClientRect()
  const touch = e.touches[0]
  ctx.beginPath()
  ctx.moveTo(touch.clientX - rect.left, touch.clientY - rect.top)
}

// 绘制（触摸）
const drawTouch = (e) => {
  if (!isDrawing.value) return
  hasSignature.value = true
  const rect = signatureCanvas.value.getBoundingClientRect()
  const touch = e.touches[0]
  ctx.lineTo(touch.clientX - rect.left, touch.clientY - rect.top)
  ctx.stroke()
}

// 停止绘制
const stopDrawing = () => {
  isDrawing.value = false
}

// 清除签名
const clearSignature = () => {
  const canvas = signatureCanvas.value
  if (canvas && ctx) {
    ctx.clearRect(0, 0, canvas.width, canvas.height)
    hasSignature.value = false
    form.signature = ''
  }
}

// 获取签名数据
const getSignatureData = () => {
  if (!hasSignature.value) return ''
  return signatureCanvas.value.toDataURL('image/png')
}

// 设置默认签名日期
onMounted(() => {
  const today = new Date()
  form.signDate = today.toISOString().split('T')[0]
  initSignatureCanvas()
  
  // 监听窗口大小变化，重新初始化画布
  window.addEventListener('resize', initSignatureCanvas)
})
</script>

<style scoped>
.application-form-container {
  min-height: 100vh;
  background: #f5f7fa;
  padding: 16px;
  box-sizing: border-box;
}

.form-header {
  text-align: center;
  padding: 20px 0;
  background: #fff;
  border-radius: 8px;
  margin-bottom: 16px;
}

.company-logo {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  margin-bottom: 10px;
}

.logo-img {
  width: 40px;
  height: 40px;
}

.company-name {
  font-size: 18px;
  font-weight: bold;
  color: #409EFF;
}

.form-title {
  margin: 0;
  font-size: 24px;
  color: #303133;
}

.form-notice {
  background: #fdf6ec;
  border: 1px solid #faecd8;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 16px;
}

.form-notice p {
  margin: 0;
  font-size: 13px;
  color: #e6a23c;
  line-height: 1.6;
}

.main-form {
  background: #fff;
  border-radius: 8px;
  padding: 20px 16px;
}

.form-section {
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #ebeef5;
}

.form-section:last-of-type {
  border-bottom: none;
}

.section-title {
  font-size: 16px;
  font-weight: bold;
  color: #303133;
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.list-item {
  background: #fafafa;
  padding: 16px;
  border-radius: 8px;
  margin-bottom: 12px;
  border: 1px solid #ebeef5;
}

.list-item:last-child {
  margin-bottom: 0;
}

.list-item-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px dashed #dcdfe6;
}

.item-index {
  font-size: 13px;
  color: #909399;
  font-weight: 500;
}

.delete-col {
  display: flex;
  align-items: flex-end;
  padding-bottom: 8px;
}

.relative-wrapper {
  width: 100%;
}

.relative-inputs {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 12px;
}

.relative-input-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.relative-input-item span {
  white-space: nowrap;
  color: #606266;
}

.relative-input-item .el-input {
  width: 120px;
}

.mobile-checkbox-group {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.signature-container {
  width: 100%;
}

.signature-canvas {
  width: 100%;
  height: 160px;
  border: 1px solid #dcdfe6;
  border-radius: 6px;
  background: #fff;
  cursor: crosshair;
  touch-action: none;
}

.signature-actions {
  margin-top: 8px;
  display: flex;
  gap: 8px;
}

.signature-hint {
  margin: 8px 0 0 0;
  font-size: 12px;
  color: #909399;
  text-align: center;
}

.commitment-section .commitment-text {
  background: #f5f7fa;
  padding: 16px;
  border-radius: 6px;
  font-size: 13px;
  line-height: 1.8;
  color: #606266;
}

.commitment-section .commitment-text p {
  margin: 0 0 8px 0;
}

.commitment-section .commitment-text p:last-child {
  margin-bottom: 0;
}

.form-actions {
  text-align: center;
  padding-top: 20px;
}

.submit-btn {
  width: 100%;
  max-width: 300px;
  height: 44px;
  font-size: 16px;
}

.success-content {
  text-align: center;
  padding: 20px 0;
}

.success-icon {
  margin-bottom: 16px;
}

.success-text {
  font-size: 18px;
  color: #303133;
  margin: 0 0 8px 0;
}

.success-hint {
  font-size: 14px;
  color: #909399;
  margin: 0;
}

/* 预览模式样式 */
.preview-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: #fff;
  border-radius: 8px;
  margin-bottom: 12px;
  position: sticky;
  top: 0;
  z-index: 100;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

.preview-footer {
  display: flex;
  justify-content: center;
  gap: 20px;
  padding: 16px;
  background: #fff;
  border-radius: 8px;
  margin-top: 12px;
  box-shadow: 0 -2px 8px rgba(0,0,0,0.05);
}

.preview-table-container {
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
}

.zoom-controls {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-bottom: 1px solid #eee;
  position: sticky;
  top: 60px;
  z-index: 99;
}

.zoom-level {
  font-size: 14px;
  font-weight: 500;
  color: #606266;
  min-width: 50px;
  text-align: center;
}

.preview-table-wrapper {
  background: #fff;
  padding: 4px;
  overflow: auto;
  -webkit-overflow-scrolling: touch;
  max-height: calc(100vh - 140px);
  touch-action: pan-x pan-y pinch-zoom;
}

.table-zoom-wrapper {
  display: inline-block;
  min-width: 100%;
  transition: transform 0.1s ease-out;
}

.reg-table {
  width: 800px;
  min-width: 800px;
  border-collapse: collapse;
  border: 1px solid #000;
  background: #fff;
  font-size: 12px;
  table-layout: fixed;
}

/* 移动端预览表格 - 使用缩放代替字体缩小 */
@media (max-width: 768px) {
  .zoom-controls {
    gap: 6px;
    padding: 6px 8px;
  }
  .zoom-controls .el-button {
    padding: 4px 8px;
  }
  .zoom-level {
    font-size: 12px;
  }
  .preview-table-wrapper {
    max-height: calc(100vh - 130px);
  }
}

.reg-table td {
  border: 1px solid #000;
  padding: 6px 8px;
  vertical-align: middle;
}

.table-title {
  text-align: center;
  padding: 10px !important;
  background: #fff;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 4px;
}

.notice-cell {
  padding: 6px 10px !important;
  font-size: 12px;
}

.notice-label {
  font-weight: 600;
}

.notice-warn {
  font-size: 11px;
  color: #333;
  line-height: 1.5;
}

.label-cell {
  text-align: center;
  font-weight: 500;
  background: #f5f5f5;
  color: #333;
  font-size: 12px;
  min-width: 60px;
  white-space: nowrap;
}

.section-label {
  line-height: 1.8;
  vertical-align: middle !important;
  writing-mode: vertical-lr;
  text-align: center;
  letter-spacing: 3px;
  width: 30px !important;
  min-width: 30px !important;
  padding: 8px 4px !important;
}

.header-cell {
  text-align: center;
  font-weight: 500;
  background: #f5f5f5;
  font-size: 12px;
  white-space: nowrap;
}

.value-cell {
  color: #333;
  font-size: 12px;
  min-height: 28px;
  word-break: break-all;
}

.info-cell {
  padding: 8px 10px !important;
  font-size: 12px;
}

.info-label {
  font-weight: 600;
}

.promise-cell {
  padding: 10px !important;
}

.promise-title {
  font-weight: 600;
  margin-bottom: 6px;
  font-size: 12px;
}

.promise-content {
  font-size: 11px;
  line-height: 1.7;
  color: #333;
}

.signature-preview-img {
  max-width: 150px;
  max-height: 50px;
  display: block;
}

/* 移动端适配 */
@media (max-width: 768px) {
  .application-form-container {
    padding: 10px;
  }
  
  .form-header {
    padding: 16px 12px;
    margin-bottom: 12px;
  }
  
  .form-title {
    font-size: 20px;
  }
  
  .form-notice {
    padding: 10px 12px;
    margin-bottom: 12px;
  }
  
  .form-notice p {
    font-size: 12px;
  }
  
  .main-form {
    padding: 16px 12px;
  }
  
  .section-title {
    font-size: 15px;
    margin-bottom: 12px;
  }
  
  .list-item {
    padding: 12px;
  }
  
  .list-item-header {
    margin-bottom: 10px;
    padding-bottom: 6px;
  }
  
  .relative-inputs {
    flex-direction: column;
    gap: 8px;
  }
  
  .relative-input-item {
    width: 100%;
  }
  
  .relative-input-item .el-input {
    flex: 1;
    width: auto;
  }
  
  .commitment-section .commitment-text {
    padding: 12px;
    font-size: 12px;
    line-height: 1.7;
  }
  
  .submit-btn {
    width: 100%;
    max-width: none;
  }
}

:deep(.el-form-item) {
  margin-bottom: 16px;
}

:deep(.el-form-item__label) {
  font-size: 14px;
  color: #606266;
}

:deep(.el-input__inner) {
  height: 40px;
}

:deep(.el-radio) {
  margin-right: 20px;
}

:deep(.el-checkbox) {
  margin-right: 16px;
}
</style>
