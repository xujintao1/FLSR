package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.HrCandidate;
import com.hr.entity.HrBackgroundCheck;
import com.hr.entity.HrInterview;
import com.hr.entity.HrOffer;
import com.hr.entity.HrInterviewInvite;
import com.hr.entity.HrRecruitSource;
import com.hr.entity.HrInviter;
import com.hr.entity.HrBank;
import com.hr.mapper.CandidateMapper;
import com.hr.mapper.BankMapper;
import com.hr.mapper.HandlerMapper;
import com.hr.entity.HrHandler;
import com.hr.mapper.InviterMapper;
import com.hr.mapper.InterviewInviteMapper;
import com.hr.mapper.RecruitSourceMapper;
import com.hr.mapper.SysDeptMapper;
import com.hr.mapper.SysUserMapper;
import com.hr.service.BackgroundCheckService;
import com.hr.service.InterviewService;
import com.hr.service.OfferService;
import com.hr.entity.HrApplicationForm;
import com.hr.entity.HrBackgroundCheck;
import com.hr.mapper.ApplicationFormMapper;
import com.hr.mapper.HrOfferMapper;
import com.hr.mapper.HrTemplateMapper;
import com.hr.mapper.HrBackgroundCheckMapper;
import com.hr.entity.HrTemplate;
import com.hr.service.OfferTemplateService;
import com.hr.service.ApplicationFormTemplateService;
import com.hr.service.BackgroundCheckTemplateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

@RestController
@RequestMapping("/api/recruit")
public class RecruitController {

    @Autowired
    private CandidateMapper candidateMapper;
    
    @Autowired
    private SysDeptMapper deptMapper;
    
    @Autowired
    private InterviewInviteMapper interviewInviteMapper;
    
    @Autowired
    private SysUserMapper userMapper;
    
    @Autowired
    private RecruitSourceMapper recruitSourceMapper;
    
    @Autowired
    private InviterMapper inviterMapper;
    
    @Autowired
    private BankMapper bankMapper;
    
    @Autowired
    private HandlerMapper handlerMapper;
    
    @Autowired
    private InterviewService interviewService;
    
    @Autowired
    private BackgroundCheckService backgroundCheckService;
    
    @Autowired
    private OfferService offerService;
    
    @Autowired
    private HrOfferMapper offerMapper;
    
    @Autowired
    private ApplicationFormMapper applicationFormMapper;
    
    @Autowired
    private OfferTemplateService offerTemplateService;
    
    @Autowired
    private HrTemplateMapper templateMapper;
    
    @Autowired
    private com.hr.mapper.HrEmployeeMapper employeeMapper;
    
    @Autowired
    private ApplicationFormTemplateService applicationFormTemplateService;
    
    @Autowired
    private HrBackgroundCheckMapper backgroundCheckMapper;
    
    @Autowired
    private BackgroundCheckTemplateService backgroundCheckTemplateService;
    
    @Autowired
    private com.hr.service.HrOaWorkflowService hrOaWorkflowService;
    
    @Value("${file.upload-path:/app/uploads}")
    private String uploadPath;
    
    private static final Map<String, String> STEP_NAMES = Map.of(
        "application", "0.应聘登记表",
        "invite", "1.面试邀约",
        "interview", "2.面试记录",
        "background", "3.背景调查",
        "offer", "4.入职OFFER",
        "onboarding", "5.入职办理"
    );

    /**
     * 分页查询候选人列表
     */
    @GetMapping("/candidate/list")
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer currentStep,
            @RequestParam(required = false) String inviteStatus,
            @RequestParam(required = false) Boolean pendingOnly) {
        
        Page<HrCandidate> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<HrCandidate> wrapper = new LambdaQueryWrapper<>();
        
        if (StringUtils.hasText(name)) {
            wrapper.like(HrCandidate::getName, name)
                   .or().like(HrCandidate::getPhone, name);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(HrCandidate::getStatus, status);
        }
        // 步骤2-9的筛选逻辑
        if (currentStep != null && currentStep >= 2 && currentStep <= 9) {
            if (Boolean.TRUE.equals(pendingOnly)) {
                // 待办：只显示当前步骤的候选人
                wrapper.eq(HrCandidate::getCurrentStep, currentStep);
            } else {
                // 全部：显示当前步骤及已处理过的（currentStep >= step）
                wrapper.ge(HrCandidate::getCurrentStep, currentStep);
                // 排除未通过和已离职的（除非是步骤9离职办理）
                if (currentStep != 9) {
                    wrapper.notIn(HrCandidate::getStatus, "rejected", "left");
                }
            }
        } else if (currentStep != null && currentStep == 1) {
            // 标签页筛选
            if ("pending".equals(inviteStatus)) {
                // 待面试：current_step=1 且 status=pending
                wrapper.eq(HrCandidate::getCurrentStep, 1).eq(HrCandidate::getStatus, "pending");
            } else if ("interviewed".equals(inviteStatus)) {
                // 已面试：current_step>1
                wrapper.gt(HrCandidate::getCurrentStep, 1).ne(HrCandidate::getStatus, "rejected");
            } else if ("rejected".equals(inviteStatus)) {
                // 已淘汰
                wrapper.eq(HrCandidate::getStatus, "rejected");
            } else {
                // 全部：查询有邀约记录的候选人ID
                wrapper.inSql(HrCandidate::getId, "SELECT DISTINCT candidate_id FROM hr_interview_invite");
            }
        }
        wrapper.orderByDesc(HrCandidate::getCreateTime);
        
        Page<HrCandidate> result = candidateMapper.selectPage(pageParam, wrapper);
        
        // 调试日志：打印查询结果
        System.out.println("[RecruitController] 候选人查询结果: total=" + result.getTotal() + ", records=" + result.getRecords().size());
        result.getRecords().forEach(c -> {
            System.out.println("[RecruitController] 候选人: id=" + c.getId() + ", name=" + c.getName() + ", status=" + c.getStatus() + ", phone=" + c.getPhone());
        });
        
        // 填充部门名称、项目名称和邀约信息
        result.getRecords().forEach(c -> {
            // 填充部门名称
            if (c.getApplyDeptId() != null) {
                var dept = deptMapper.selectById(c.getApplyDeptId());
                if (dept != null) {
                    c.setDeptName(dept.getDeptName());
                }
            }
            // 填充项目名称（使用保存的projectId）
            if (c.getProjectId() != null) {
                var project = deptMapper.selectById(c.getProjectId());
                if (project != null) {
                    c.setProjectName(project.getDeptName());
                }
            }
            // 步骤3时填充背景调查信息
            if (currentStep != null && currentStep == 3) {
                var bg = backgroundCheckMapper.selectByCandidateId(c.getId());
                if (bg != null) {
                    c.setBgResult(bg.getResult());
                    // 背景调查通过时，访谈记录也视为通过
                    c.setHasInterviewRecord("passed".equals(bg.getResult()));
                }
            }
            // 步骤4时填充Offer信息
            if (currentStep != null && currentStep == 4) {
                var offer = offerMapper.selectByCandidateId(c.getId());
                if (offer != null) {
                    c.setOfferBankName(offer.getBankName());
                    c.setOfferHandlerInfo(offer.getHandlerInfo());
                    c.setOfferHandleDate(offer.getHandleDate());
                }
            }
            // 步骤1时填充邀约信息
            if (currentStep != null && currentStep == 1) {
                LambdaQueryWrapper<HrInterviewInvite> inviteWrapper = new LambdaQueryWrapper<>();
                inviteWrapper.eq(HrInterviewInvite::getCandidateId, c.getId())
                        .orderByDesc(HrInterviewInvite::getCreateTime)
                        .last("LIMIT 1");
                var invite = interviewInviteMapper.selectOne(inviteWrapper);
                if (invite != null) {
                    c.setInviteId(invite.getId());
                    c.setInterviewTime(invite.getInterviewTime());
                    c.setInterviewType(invite.getInterviewType());
                    c.setInterviewAddress(invite.getInterviewAddress());
                    c.setInviterId(invite.getInviterId());
                    c.setContactRemark(invite.getContactRemark());
                    // 填充邀约人姓名：优先使用手输名称
                    if (StringUtils.hasText(invite.getInviterName())) {
                        c.setInviterName(invite.getInviterName());
                    } else if (invite.getInviterId() != null) {
                        var inviter = userMapper.selectById(invite.getInviterId());
                        if (inviter != null) {
                            c.setInviterName(inviter.getRealName());
                        }
                    }
                }
                // 根据手机号查询应聘登记表
                if (StringUtils.hasText(c.getPhone())) {
                    LambdaQueryWrapper<HrApplicationForm> formWrapper = new LambdaQueryWrapper<>();
                    formWrapper.eq(HrApplicationForm::getPhone, c.getPhone())
                            .orderByDesc(HrApplicationForm::getId)
                            .last("LIMIT 1");
                    var form = applicationFormMapper.selectOne(formWrapper);
                    c.setApplicationForm(form);
                }
            }
        });
        
        Map<String, Object> data = new HashMap<>();
        data.put("list", result.getRecords());
        data.put("total", result.getTotal());
        
        // 步骤1时统计待面试数量
        if (currentStep != null && currentStep == 1) {
            LambdaQueryWrapper<HrCandidate> pendingWrapper = new LambdaQueryWrapper<>();
            pendingWrapper.eq(HrCandidate::getCurrentStep, 1).eq(HrCandidate::getStatus, "pending");
            data.put("pendingCount", candidateMapper.selectCount(pendingWrapper));
        }
        
        // 统计各步骤待办数量
        Map<String, Long> stepPendingCounts = new HashMap<>();
        for (int step = 1; step <= 9; step++) {
            LambdaQueryWrapper<HrCandidate> countWrapper = new LambdaQueryWrapper<>();
            countWrapper.eq(HrCandidate::getCurrentStep, step);
            if (step != 9) {
                countWrapper.notIn(HrCandidate::getStatus, "rejected", "left");
            }
            stepPendingCounts.put(String.valueOf(step), candidateMapper.selectCount(countWrapper));
        }
        data.put("stepPendingCounts", stepPendingCounts);
        
        return Result.success(data);
    }

    /**
     * 获取候选人详情
     */
    @GetMapping("/candidate/{id}")
    public Result<HrCandidate> getById(@PathVariable Long id) {
        HrCandidate candidate = candidateMapper.selectById(id);
        if (candidate != null) {
            // 填充部门名称
            if (candidate.getApplyDeptId() != null) {
                var dept = deptMapper.selectById(candidate.getApplyDeptId());
                if (dept != null) {
                    candidate.setDeptName(dept.getDeptName());
                }
            }
            // 填充项目名称（使用保存的projectId）
            if (candidate.getProjectId() != null) {
                var project = deptMapper.selectById(candidate.getProjectId());
                if (project != null) {
                    candidate.setProjectName(project.getDeptName());
                }
            }
        }
        return Result.success(candidate);
    }

    /**
     * 新增候选人
     */
    @PostMapping("/candidate")
    public Result<Void> add(@RequestBody HrCandidate candidate) {
        candidate.setStatus("pending");
        candidate.setCurrentStep(1);
        candidateMapper.insert(candidate);
        return Result.success();
    }
    
    /**
     * 新增候选人（含面试邀约信息）
     */
    @PostMapping("/candidate/with-invite")
    public Result<Void> addWithInvite(@RequestBody Map<String, Object> data) {
        // 创建候选人
        HrCandidate candidate = new HrCandidate();
        candidate.setApplyDeptId(data.get("applyDeptId") != null ? Long.valueOf(data.get("applyDeptId").toString()) : null);
        candidate.setApplyPosition((String) data.get("applyPosition"));
        candidate.setName((String) data.get("name"));
        candidate.setPhone((String) data.get("phone"));
        candidate.setSource((String) data.get("source"));
        candidate.setStatus("pending");
        candidate.setCurrentStep(1);
        candidateMapper.insert(candidate);
        
        // 创建面试邀约
        HrInterviewInvite invite = new HrInterviewInvite();
        invite.setCandidateId(candidate.getId());
        String interviewTimeStr = (String) data.get("interviewTime");
        if (StringUtils.hasText(interviewTimeStr)) {
            invite.setInterviewTime(java.time.LocalDateTime.parse(interviewTimeStr, 
                java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        // 邀约人（手输名称）
        Object inviterValue = data.get("inviterId");
        if (inviterValue != null && StringUtils.hasText(inviterValue.toString())) {
            invite.setInviterName(inviterValue.toString());
        }
        invite.setInterviewType("onsite");
        invite.setContactStatus("pending");
        interviewInviteMapper.insert(invite);
        
        return Result.success();
    }
    
    /**
     * 新增候选人（含应聘登记表）
     * 用于HR手动录入应聘登记表时创建候选人
     */
    @PostMapping("/candidate/with-application")
    public Result<Void> addWithApplication(@RequestBody Map<String, Object> data) {
        @SuppressWarnings("unchecked")
        Map<String, Object> appFormData = (Map<String, Object>) data.get("applicationForm");
        if (appFormData == null) {
            return Result.error("应聘登记表数据不能为空");
        }
        
        String name = (String) appFormData.get("name");
        String phone = (String) appFormData.get("phone");
        String applyPosition = (String) appFormData.get("applyPosition");
        
        if (!StringUtils.hasText(name) || !StringUtils.hasText(phone)) {
            return Result.error("姓名和联系电话不能为空");
        }
        
        // 创建候选人
        HrCandidate candidate = new HrCandidate();
        candidate.setName(name);
        candidate.setPhone(phone);
        candidate.setApplyPosition(applyPosition);
        candidate.setSource((String) data.get("source"));
        candidate.setStatus("pending");
        candidate.setCurrentStep(1);
        // 从应聘登记表填充更多字段
        candidate.setGender((String) appFormData.get("gender"));
        candidate.setIdCard((String) appFormData.get("idCard"));
        candidate.setEducation((String) appFormData.get("education"));
        candidate.setMajor((String) appFormData.get("major"));
        candidate.setExpectedSalary((String) appFormData.get("expectedSalary"));
        candidateMapper.insert(candidate);
        
        // 创建应聘登记表
        HrApplicationForm appForm = new HrApplicationForm();
        appForm.setCandidateId(candidate.getId());
        appForm.setName(name);
        appForm.setPhone(phone);
        appForm.setApplyPosition(applyPosition);
        appForm.setGender((String) appFormData.get("gender"));
        appForm.setBirthDate((String) appFormData.get("birthDate"));
        appForm.setMaritalStatus((String) appFormData.get("maritalStatus"));
        appForm.setEthnicity((String) appFormData.get("ethnicity"));
        appForm.setEducation((String) appFormData.get("education"));
        appForm.setMajor((String) appFormData.get("major"));
        appForm.setHeight((String) appFormData.get("height"));
        appForm.setWeight((String) appFormData.get("weight"));
        appForm.setPoliticalStatus((String) appFormData.get("politicalStatus"));
        appForm.setNativePlace((String) appFormData.get("nativePlace"));
        appForm.setIdCard((String) appFormData.get("idCard"));
        appForm.setDomicile((String) appFormData.get("domicile"));
        appForm.setCurrentAddress((String) appFormData.get("currentAddress"));
        appForm.setEmergencyContact((String) appFormData.get("emergencyContact"));
        appForm.setEmergencyRelation((String) appFormData.get("emergencyRelation"));
        appForm.setEmergencyPhone((String) appFormData.get("emergencyPhone"));
        appForm.setEducationHistory((String) appFormData.get("educationHistory"));
        appForm.setWorkHistory((String) appFormData.get("workHistory"));
        appForm.setFamilyMembers((String) appFormData.get("familyMembers"));
        appForm.setForeignLanguage((String) appFormData.get("foreignLanguage"));
        appForm.setComputerSkills((String) appFormData.get("computerSkills"));
        appForm.setHasRelativeInCompany((String) appFormData.get("hasRelativeInCompany"));
        appForm.setRelativeName((String) appFormData.get("relativeName"));
        appForm.setRelativePosition((String) appFormData.get("relativePosition"));
        appForm.setHasInfectiousDisease((String) appFormData.get("hasInfectiousDisease"));
        appForm.setHasMajorIllness((String) appFormData.get("hasMajorIllness"));
        appForm.setCanOvertime((String) appFormData.get("canOvertime"));
        appForm.setCanBusinessTrip((String) appFormData.get("canBusinessTrip"));
        appForm.setCanRelocate((String) appFormData.get("canRelocate"));
        appForm.setExpectedSalary((String) appFormData.get("expectedSalary"));
        appForm.setExpectedStartDate((String) appFormData.get("expectedStartDate"));
        appForm.setSignature((String) appFormData.get("signature"));
        appForm.setSignDate((String) appFormData.get("signDate"));
        appForm.setStatus("processed");
        applicationFormMapper.insert(appForm);
        
        // 创建面试邀约
        HrInterviewInvite invite = new HrInterviewInvite();
        invite.setCandidateId(candidate.getId());
        String interviewTimeStr = (String) data.get("interviewTime");
        if (StringUtils.hasText(interviewTimeStr)) {
            try {
                invite.setInterviewTime(java.time.LocalDateTime.parse(interviewTimeStr, 
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            } catch (Exception e) {
                // 时间格式错误，忽略
            }
        }
        String inviterName = (String) data.get("inviterName");
        if (StringUtils.hasText(inviterName)) {
            invite.setInviterName(inviterName);
        }
        invite.setInterviewType("onsite");
        invite.setContactStatus("pending");
        interviewInviteMapper.insert(invite);
        
        return Result.success();
    }

    /**
     * 更新候选人
     */
    @PutMapping("/candidate")
    public Result<Void> update(@RequestBody HrCandidate candidate) {
        candidateMapper.updateById(candidate);
        return Result.success();
    }
    
    /**
     * 更新候选人（含面试邀约信息）
     */
    @PutMapping("/candidate/with-invite")
    public Result<Void> updateWithInvite(@RequestBody Map<String, Object> data) {
        Long candidateId = Long.valueOf(data.get("id").toString());
        
        // 更新候选人
        HrCandidate candidate = candidateMapper.selectById(candidateId);
        if (candidate == null) {
            return Result.error("候选人不存在");
        }
        candidate.setApplyDeptId(data.get("applyDeptId") != null ? Long.valueOf(data.get("applyDeptId").toString()) : null);
        candidate.setProjectId(data.get("projectId") != null ? Long.valueOf(data.get("projectId").toString()) : null);
        candidate.setApplyPosition((String) data.get("applyPosition"));
        candidate.setPhone((String) data.get("phone"));
        candidate.setSource((String) data.get("source"));
        // 如果是已淘汰状态，编辑后重新进入待面试状态
        if ("rejected".equals(candidate.getStatus())) {
            candidate.setStatus("pending");
            candidate.setCurrentStep(1);
        }
        candidateMapper.updateById(candidate);
        
        // 更新或创建面试邀约
        Object inviteIdObj = data.get("inviteId");
        HrInterviewInvite invite;
        if (inviteIdObj != null) {
            invite = interviewInviteMapper.selectById(Long.valueOf(inviteIdObj.toString()));
            if (invite == null) {
                invite = new HrInterviewInvite();
                invite.setCandidateId(candidateId);
            }
        } else {
            invite = new HrInterviewInvite();
            invite.setCandidateId(candidateId);
        }
        
        String interviewTimeStr = (String) data.get("interviewTime");
        if (StringUtils.hasText(interviewTimeStr)) {
            try {
                // 支持多种时间格式
                String normalizedTime = interviewTimeStr.replace("T", " ");
                invite.setInterviewTime(java.time.LocalDateTime.parse(normalizedTime, 
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            } catch (Exception e) {
                // 时间格式错误，忽略
            }
        }
        String inviterName = (String) data.get("inviterName");
        if (StringUtils.hasText(inviterName)) {
            invite.setInviterName(inviterName);
        }
        if (invite.getInterviewType() == null) {
            invite.setInterviewType("onsite");
        }
        if (invite.getContactStatus() == null) {
            invite.setContactStatus("pending");
        }
        
        if (invite.getId() != null) {
            interviewInviteMapper.updateById(invite);
        } else {
            interviewInviteMapper.insert(invite);
        }
        
        return Result.success();
    }

    /**
     * 删除候选人
     */
    @DeleteMapping("/candidate/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        candidateMapper.deleteById(id);
        return Result.success();
    }

    /**
     * 获取候选人流程历史记录
     */
    @GetMapping("/candidate/{id}/history")
    public Result<List<Map<String, Object>>> getCandidateHistory(@PathVariable Long id) {
        List<Map<String, Object>> historyList = new java.util.ArrayList<>();
        
        HrCandidate candidate = candidateMapper.selectById(id);
        if (candidate == null) {
            return Result.success(historyList);
        }
        
        // 1. 面试邀约记录
        LambdaQueryWrapper<HrInterviewInvite> inviteWrapper = new LambdaQueryWrapper<>();
        inviteWrapper.eq(HrInterviewInvite::getCandidateId, id).orderByAsc(HrInterviewInvite::getCreateTime);
        List<HrInterviewInvite> invites = interviewInviteMapper.selectList(inviteWrapper);
        for (HrInterviewInvite invite : invites) {
            Map<String, Object> item = new java.util.HashMap<>();
            item.put("stepName", "1.面试邀约");
            item.put("time", invite.getCreateTime() != null ? invite.getCreateTime().toString().replace("T", " ").substring(0, 16) : "");
            item.put("content", "面试时间: " + (invite.getInterviewTime() != null ? invite.getInterviewTime().toString().replace("T", " ").substring(0, 16) : "-") + ", 邀约人: " + (invite.getInviterName() != null ? invite.getInviterName() : "-"));
            item.put("type", "primary");
            item.put("hollow", false);
            item.put("hasDetail", true);
            item.put("detailType", "invite");
            Map<String, Object> data = new java.util.HashMap<>();
            data.put("interviewTime", invite.getInterviewTime() != null ? invite.getInterviewTime().toString().replace("T", " ").substring(0, 16) : "");
            data.put("inviterName", invite.getInviterName());
            data.put("location", "");
            data.put("source", candidate.getSource());
            item.put("data", data);
            historyList.add(item);
        }
        
        // 2. 入职OFFER记录
        LambdaQueryWrapper<HrOffer> offerWrapper = new LambdaQueryWrapper<>();
        offerWrapper.eq(HrOffer::getCandidateId, id);
        HrOffer offer = offerMapper.selectOne(offerWrapper);
        if (offer != null) {
            Map<String, Object> item = new java.util.HashMap<>();
            item.put("stepName", "4.入职OFFER");
            item.put("time", offer.getHandleDate() != null ? offer.getHandleDate() : "");
            item.put("content", "岗位: " + (offer.getPositionName() != null ? offer.getPositionName() : "-") + ", 办理人: " + (offer.getHandlerName() != null ? offer.getHandlerName() : "-"));
            item.put("type", "success");
            item.put("hollow", false);
            item.put("hasDetail", true);
            item.put("detailType", "offer");
            Map<String, Object> data = new java.util.HashMap<>();
            // 填充项目和部门名称
            if (offer.getProjectId() != null) {
                var project = deptMapper.selectById(offer.getProjectId());
                data.put("projectName", project != null ? project.getDeptName() : "");
            }
            if (offer.getDeptId() != null) {
                var dept = deptMapper.selectById(offer.getDeptId());
                data.put("deptName", dept != null ? dept.getDeptName() : "");
            }
            data.put("positionName", offer.getPositionName());
            data.put("bankName", offer.getBankName());
            data.put("handlerName", offer.getHandlerName());
            data.put("handlerPhone", offer.getHandlerPhone());
            data.put("handleDate", offer.getHandleDate());
            data.put("remark", offer.getRemark());
            item.put("data", data);
            historyList.add(item);
        }
        
        // 3. 当前状态
        Map<String, Object> currentItem = new java.util.HashMap<>();
        String statusText = getStatusText(candidate.getStatus());
        currentItem.put("stepName", statusText);
        currentItem.put("time", candidate.getUpdateTime() != null ? candidate.getUpdateTime().toString().replace("T", " ").substring(0, 16) : "");
        currentItem.put("content", "当前状态");
        currentItem.put("type", "warning");
        currentItem.put("hollow", true);
        currentItem.put("hasDetail", false);
        currentItem.put("data", new java.util.HashMap<>());
        historyList.add(currentItem);
        
        return Result.success(historyList);
    }
    
    private String getStatusText(String status) {
        if (status == null) return "-";
        switch (status) {
            case "pending": return "1.面试邀约";
            case "interviewing": return "2.面试记录";
            case "background": return "3.背景调查";
            case "offered": return "4.入职OFFER";
            case "onboarding": return "5.入职办理";
            case "hired": return "6.转正办理";
            case "regular": return "7.续签办理";
            case "transfer": return "8.调转办理";
            case "resigned": return "9.离职办理";
            case "rejected": return "10.未通过";
            case "left": return "11.已离职";
            default: return status;
        }
    }

    /**
     * 更新候选人状态
     */
    @PutMapping("/candidate/{id}/status")
    public Result<Void> updateStatus(
            @PathVariable Long id,
            @RequestParam String status,
            @RequestParam(required = false) Integer step) {
        HrCandidate fullCandidate = candidateMapper.selectById(id);
        
        HrCandidate candidate = new HrCandidate();
        candidate.setId(id);
        candidate.setStatus(status);
        if (step != null) {
            candidate.setCurrentStep(step);
        }
        candidateMapper.updateById(candidate);
        
        // 当状态变为hired（完成入职）时，创建员工记录到花名册
        if ("hired".equals(status) && fullCandidate != null) {
            createEmployeeFromCandidate(fullCandidate);
        }
        
        return Result.success();
    }
    
    /**
     * 从候选人创建员工记录（同步应聘登记表数据）
     */
    private void createEmployeeFromCandidate(HrCandidate candidate) {
        // 检查是否已存在员工记录
        if (candidate.getEmpId() != null) {
            return;
        }
        
        com.hr.entity.HrEmployee employee = new com.hr.entity.HrEmployee();
        employee.setName(candidate.getName());
        employee.setGender(candidate.getGender());
        employee.setIdCard(candidate.getIdCard());
        employee.setBirthday(candidate.getBirthday());
        employee.setPhone(candidate.getPhone());
        employee.setEmail(candidate.getEmail());
        employee.setEducation(candidate.getEducation());
        employee.setSchool(candidate.getSchool());
        employee.setMajor(candidate.getMajor());
        employee.setDeptId(candidate.getApplyDeptId());
        employee.setPosition(candidate.getApplyPosition());
        employee.setEntryDate(candidate.getEntryDate());
        employee.setContractStart(candidate.getEntryDate());
        employee.setContractEnd(candidate.getContractEndDate());
        employee.setStatus("active");
        
        // 从应聘登记表同步全部信息
        HrApplicationForm appForm = applicationFormMapper.selectOne(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<HrApplicationForm>()
                .eq(HrApplicationForm::getCandidateId, candidate.getId())
        );
        if (appForm != null) {
            // 基本信息
            if (appForm.getEthnicity() != null) employee.setEthnicity(appForm.getEthnicity());
            if (appForm.getMaritalStatus() != null) employee.setMaritalStatus(appForm.getMaritalStatus());
            if (appForm.getCurrentAddress() != null) employee.setAddress(appForm.getCurrentAddress());
            if (appForm.getDomicile() != null) employee.setIdCardAddress(appForm.getDomicile());
            if (appForm.getHeight() != null) employee.setHeight(appForm.getHeight());
            if (appForm.getWeight() != null) employee.setWeight(appForm.getWeight());
            if (appForm.getPoliticalStatus() != null) employee.setPoliticalStatus(appForm.getPoliticalStatus());
            if (appForm.getNativePlace() != null) employee.setNativePlace(appForm.getNativePlace());
            
            // 紧急联系人
            if (appForm.getEmergencyContact() != null) employee.setEmergencyContact(appForm.getEmergencyContact());
            if (appForm.getEmergencyPhone() != null) employee.setEmergencyPhone(appForm.getEmergencyPhone());
            if (appForm.getEmergencyRelation() != null) employee.setEmergencyRelation(appForm.getEmergencyRelation());
            
            // 教育/工作/家庭经历(JSON)
            if (appForm.getEducationHistory() != null) employee.setEducationHistory(appForm.getEducationHistory());
            if (appForm.getWorkHistory() != null) employee.setWorkHistory(appForm.getWorkHistory());
            if (appForm.getFamilyMembers() != null) employee.setFamilyMembers(appForm.getFamilyMembers());
            
            // 技能信息
            if (appForm.getForeignLanguage() != null) employee.setForeignLanguage(appForm.getForeignLanguage());
            if (appForm.getComputerSkills() != null) employee.setComputerSkills(appForm.getComputerSkills());
            
            // 亲属信息
            if (appForm.getHasRelativeInCompany() != null) employee.setHasRelativeInCompany(appForm.getHasRelativeInCompany());
            if (appForm.getRelativeName() != null) employee.setRelativeName(appForm.getRelativeName());
            if (appForm.getRelativePosition() != null) employee.setRelativePosition(appForm.getRelativePosition());
            
            // 健康信息
            if (appForm.getHasInfectiousDisease() != null) employee.setHasInfectiousDisease(appForm.getHasInfectiousDisease());
            if (appForm.getHasMajorIllness() != null) employee.setHasMajorIllness(appForm.getHasMajorIllness());
            
            // 工作意愿
            if (appForm.getCanOvertime() != null) employee.setCanOvertime(appForm.getCanOvertime());
            if (appForm.getCanBusinessTrip() != null) employee.setCanBusinessTrip(appForm.getCanBusinessTrip());
            if (appForm.getCanRelocate() != null) employee.setCanRelocate(appForm.getCanRelocate());
        }
        
        // 生成工号
        String empNo = generateEmpNo();
        employee.setEmpNo(empNo);
        
        employeeMapper.insert(employee);
        
        // 更新候选人的empId关联
        candidate.setEmpId(employee.getId());
        candidateMapper.updateById(candidate);
    }
    
    /**
     * 生成员工工号
     */
    private String generateEmpNo() {
        java.time.LocalDate today = java.time.LocalDate.now();
        String prefix = String.format("EMP%d%02d", today.getYear(), today.getMonthValue());
        
        // 查询当月最大工号
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.hr.entity.HrEmployee> wrapper = 
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.likeRight(com.hr.entity.HrEmployee::getEmpNo, prefix);
        wrapper.orderByDesc(com.hr.entity.HrEmployee::getEmpNo);
        wrapper.last("LIMIT 1");
        com.hr.entity.HrEmployee lastEmp = employeeMapper.selectOne(wrapper);
        
        int nextSeq = 1;
        if (lastEmp != null && lastEmp.getEmpNo() != null) {
            String lastNo = lastEmp.getEmpNo();
            if (lastNo.length() > prefix.length()) {
                try {
                    nextSeq = Integer.parseInt(lastNo.substring(prefix.length())) + 1;
                } catch (NumberFormatException e) {
                    nextSeq = 1;
                }
            }
        }
        
        return prefix + String.format("%04d", nextSeq);
    }

    /**
     * 推进到下一步
     */
    @PutMapping("/candidate/{id}/next-step")
    public Result<Void> nextStep(@PathVariable Long id) {
        HrCandidate candidate = candidateMapper.selectById(id);
        if (candidate != null && candidate.getCurrentStep() < 8) {
            candidate.setCurrentStep(candidate.getCurrentStep() + 1);
            // 根据步骤更新状态
            switch (candidate.getCurrentStep()) {
                case 2: candidate.setStatus("interviewing"); break;
                case 3: candidate.setStatus("background"); break;
                case 4: candidate.setStatus("offered"); break;
                case 5: candidate.setStatus("onboarding"); break;
                case 6: candidate.setStatus("hired"); break;
                case 7: candidate.setStatus("regular"); break;
                case 8: candidate.setStatus("transfer"); break;
                case 9: candidate.setStatus("resigned"); break;
            }
            candidateMapper.updateById(candidate);
        }
        return Result.success();
    }

    /**
     * 淘汰候选人
     */
    @PutMapping("/candidate/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @RequestParam(required = false) String reason) {
        HrCandidate candidate = new HrCandidate();
        candidate.setId(id);
        candidate.setStatus("rejected");
        if (StringUtils.hasText(reason)) {
            candidate.setRemark(reason);
        }
        candidateMapper.updateById(candidate);
        return Result.success();
    }
    
    /**
     * 离职
     */
    @PutMapping("/candidate/{id}/resign")
    public Result<Void> resign(@PathVariable Long id) {
        HrCandidate candidate = new HrCandidate();
        candidate.setId(id);
        candidate.setStatus("resigned");
        candidate.setCurrentStep(9); // 离职办理步骤
        candidateMapper.updateById(candidate);
        return Result.success();
    }

    /**
     * 获取流程步骤定义
     */
    @GetMapping("/steps")
    public Result<List<Map<String, Object>>> getSteps() {
        // 1-5: 顺序流程，6-9: 平级关系（已入职后可选择）
        List<Map<String, Object>> steps = List.of(
            Map.of("step", 1, "name", "面试邀约", "icon", "Phone"),
            Map.of("step", 2, "name", "面试记录", "icon", "Document"),
            Map.of("step", 3, "name", "背景调查", "icon", "Search"),
            Map.of("step", 4, "name", "入职Offer", "icon", "Ticket"),
            Map.of("step", 5, "name", "入职办理", "icon", "UserFilled"),
            Map.of("step", 6, "name", "转正办理", "icon", "Medal"),
            Map.of("step", 7, "name", "续签办理", "icon", "Document"),
            Map.of("step", 8, "name", "调转办理", "icon", "Sort"),
            Map.of("step", 9, "name", "离职办理", "icon", "SwitchButton")
        );
        return Result.success(steps);
    }
    
    // ==================== 面试邀约接口 ====================
    
    /**
     * 分页查询面试邀约列表（带候选人、部门、邀约人信息）
     * 排序：招聘岗位部门 -> 招聘岗位 -> 姓名 -> 面试日期 -> 邀约人
     */
    @GetMapping("/invite/list")
    public Result<Map<String, Object>> inviteList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        
        int offset = (page - 1) * size;
        List<HrInterviewInvite> list = interviewInviteMapper.selectInviteListWithDetails(offset, size);
        long total = interviewInviteMapper.countInviteList();
        
        Map<String, Object> data = new HashMap<>();
        data.put("list", list);
        data.put("total", total);
        
        return Result.success(data);
    }
    
    /**
     * 新增面试邀约
     */
    @PostMapping("/invite")
    public Result<Void> addInvite(@RequestBody HrInterviewInvite invite) {
        interviewInviteMapper.insert(invite);
        return Result.success();
    }
    
    /**
     * 更新面试邀约
     */
    @PutMapping("/invite")
    public Result<Void> updateInvite(@RequestBody HrInterviewInvite invite) {
        interviewInviteMapper.updateById(invite);
        return Result.success();
    }
    
    /**
     * 删除面试邀约
     */
    @DeleteMapping("/invite/{id}")
    public Result<Void> deleteInvite(@PathVariable Long id) {
        interviewInviteMapper.deleteById(id);
        return Result.success();
    }
    
    /**
     * 获取面试邀约详情
     */
    @GetMapping("/invite/{id}")
    public Result<HrInterviewInvite> getInviteById(@PathVariable Long id) {
        return Result.success(interviewInviteMapper.selectById(id));
    }
    
    /**
     * 根据候选人ID获取面试邀约
     */
    @GetMapping("/invite/candidate/{candidateId}")
    public Result<HrInterviewInvite> getInviteByCandidateId(@PathVariable Long candidateId) {
        LambdaQueryWrapper<HrInterviewInvite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HrInterviewInvite::getCandidateId, candidateId)
               .orderByDesc(HrInterviewInvite::getCreateTime)
               .last("LIMIT 1");
        return Result.success(interviewInviteMapper.selectOne(wrapper));
    }
    
    // ==================== 渠道来源管理 ====================
    
    /**
     * 获取渠道来源列表
     */
    @GetMapping("/source/list")
    public Result<List<HrRecruitSource>> sourceList() {
        LambdaQueryWrapper<HrRecruitSource> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(HrRecruitSource::getSort);
        return Result.success(recruitSourceMapper.selectList(wrapper));
    }
    
    /**
     * 新增渠道来源
     */
    @PostMapping("/source")
    public Result<HrRecruitSource> addSource(@RequestBody HrRecruitSource source) {
        // 获取最大排序号
        LambdaQueryWrapper<HrRecruitSource> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(HrRecruitSource::getSort).last("LIMIT 1");
        HrRecruitSource last = recruitSourceMapper.selectOne(wrapper);
        source.setSort(last != null ? last.getSort() + 1 : 1);
        recruitSourceMapper.insert(source);
        return Result.success(source);
    }
    
    /**
     * 删除渠道来源
     */
    @DeleteMapping("/source/{id}")
    public Result<Void> deleteSource(@PathVariable Long id) {
        recruitSourceMapper.deleteById(id);
        return Result.success();
    }
    
    // ==================== 邀约人管理 ====================
    
    /**
     * 获取邀约人列表
     */
    @GetMapping("/inviter/list")
    public Result<List<HrInviter>> inviterList() {
        LambdaQueryWrapper<HrInviter> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(HrInviter::getSort);
        return Result.success(inviterMapper.selectList(wrapper));
    }
    
    /**
     * 新增邀约人
     */
    @PostMapping("/inviter")
    public Result<HrInviter> addInviter(@RequestBody HrInviter inviter) {
        LambdaQueryWrapper<HrInviter> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(HrInviter::getSort).last("LIMIT 1");
        HrInviter last = inviterMapper.selectOne(wrapper);
        inviter.setSort(last != null ? last.getSort() + 1 : 1);
        inviterMapper.insert(inviter);
        return Result.success(inviter);
    }
    
    /**
     * 删除邀约人
     */
    @DeleteMapping("/inviter/{id}")
    public Result<Void> deleteInviter(@PathVariable Long id) {
        inviterMapper.deleteById(id);
        return Result.success();
    }
    
    // ==================== 银行管理 ====================
    
    /**
     * 获取银行列表
     */
    @GetMapping("/bank/list")
    public Result<List<HrBank>> bankList() {
        LambdaQueryWrapper<HrBank> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(HrBank::getSort);
        return Result.success(bankMapper.selectList(wrapper));
    }
    
    /**
     * 新增银行
     */
    @PostMapping("/bank")
    public Result<HrBank> addBank(@RequestBody HrBank bank) {
        LambdaQueryWrapper<HrBank> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(HrBank::getSort).last("LIMIT 1");
        HrBank last = bankMapper.selectOne(wrapper);
        bank.setSort(last != null ? last.getSort() + 1 : 1);
        bankMapper.insert(bank);
        return Result.success(bank);
    }
    
    /**
     * 删除银行
     */
    @DeleteMapping("/bank/{id}")
    public Result<Void> deleteBank(@PathVariable Long id) {
        bankMapper.deleteById(id);
        return Result.success();
    }
    
    // ==================== 办理人管理接口 ====================
    
    /**
     * 获取办理人列表
     */
    @GetMapping("/handler/list")
    public Result<List<HrHandler>> handlerList() {
        LambdaQueryWrapper<HrHandler> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(HrHandler::getSort);
        return Result.success(handlerMapper.selectList(wrapper));
    }
    
    /**
     * 新增办理人
     */
    @PostMapping("/handler")
    public Result<HrHandler> addHandler(@RequestBody HrHandler handler) {
        LambdaQueryWrapper<HrHandler> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(HrHandler::getSort).last("LIMIT 1");
        HrHandler last = handlerMapper.selectOne(wrapper);
        handler.setSort(last != null ? last.getSort() + 1 : 1);
        handlerMapper.insert(handler);
        return Result.success(handler);
    }
    
    /**
     * 删除办理人
     */
    @DeleteMapping("/handler/{id}")
    public Result<Void> deleteHandler(@PathVariable Long id) {
        handlerMapper.deleteById(id);
        return Result.success();
    }
    
    // ==================== 面试评价接口 ====================
    
    /**
     * 根据候选人ID获取面试评价
     */
    @GetMapping("/interview/{candidateId}")
    public Result<HrInterview> getInterviewByCandidateId(@PathVariable Long candidateId) {
        return Result.success(interviewService.getByCandidateId(candidateId));
    }
    
    /**
     * 保存面试评价
     */
    @PostMapping("/interview")
    public Result<Void> saveInterview(@RequestBody HrInterview interview) {
        interviewService.saveOrUpdateByCandidateId(interview);
        return Result.success();
    }
    
    /**
     * 提交面试记录审批
     */
    @PostMapping("/interview/submit-approval")
    public Result<?> submitInterviewApproval(@RequestBody Map<String, Object> params) {
        Long candidateId = Long.valueOf(params.get("candidateId").toString());
        String employeeNo = (String) params.getOrDefault("employeeNo", "");
        String employeeName = (String) params.getOrDefault("employeeName", "");
        String departmentName = (String) params.getOrDefault("departmentName", "");
        
        Map<String, Object> result = hrOaWorkflowService.startInterviewApproval(candidateId, employeeNo, employeeName, departmentName);
        
        if (Boolean.TRUE.equals(result.get("success"))) {
            return Result.success(result);
        } else {
            return Result.error((String) result.get("message"));
        }
    }
    
    // ==================== 背景调查接口 ====================
    
    /**
     * 根据候选人ID获取背景调查
     */
    @GetMapping("/background/{candidateId}")
    public Result<HrBackgroundCheck> getBackgroundByCandidateId(@PathVariable Long candidateId) {
        return Result.success(backgroundCheckService.getByCandidateId(candidateId));
    }
    
    /**
     * 保存背景调查
     */
    @PostMapping("/background")
    public Result<Void> saveBackground(@RequestBody HrBackgroundCheck check) {
        backgroundCheckService.saveOrUpdateByCandidateId(check);
        return Result.success();
    }
    
    /**
     * 根据候选人ID生成背景调查报告
     */
    @PostMapping("/background-check/generate/{candidateId}")
    public ResponseEntity<?> generateBackgroundCheckByCandidate(@PathVariable Long candidateId) {
        try {
            // 获取候选人信息
            HrCandidate candidate = candidateMapper.selectById(candidateId);
            if (candidate == null) {
                return ResponseEntity.badRequest().body(Result.error("候选人不存在"));
            }
            
            // 获取背景调查数据
            HrBackgroundCheck bgCheck = backgroundCheckMapper.selectByCandidateId(candidateId);
            
            // 构建模板数据
            Map<String, String> data = new java.util.HashMap<>();
            data.put("姓名", candidate.getName() != null ? candidate.getName() : "");
            data.put("性别", candidate.getGender() != null ? candidate.getGender() : "");
            data.put("联系电话", candidate.getPhone() != null ? candidate.getPhone() : "");
            data.put("身份证号", candidate.getIdCard() != null ? candidate.getIdCard() : "");
            data.put("应聘岗位", candidate.getApplyPosition() != null ? candidate.getApplyPosition() : "");
            
            if (bgCheck != null) {
                data.put("调查结论", bgCheck.getResult() != null ? ("passed".equals(bgCheck.getResult()) ? "通过" : "未通过") : "");
                data.put("访谈记录", bgCheck.getInterviewRecords() != null ? bgCheck.getInterviewRecords() : "");
                data.put("学历核查", bgCheck.getEducationCheck() != null ? bgCheck.getEducationCheck() : "");
                data.put("业务水平", bgCheck.getBusinessLevel() != null ? bgCheck.getBusinessLevel() : "");
                data.put("团队协作", bgCheck.getTeamwork() != null ? bgCheck.getTeamwork() : "");
                data.put("性格特点", bgCheck.getPersonality() != null ? bgCheck.getPersonality() : "");
                data.put("违规记录", bgCheck.getViolations() != null ? bgCheck.getViolations() : "");
            }
            
            // 填充部门和项目名称
            if (candidate.getApplyDeptId() != null) {
                var dept = deptMapper.selectById(candidate.getApplyDeptId());
                if (dept != null) {
                    data.put("招聘部门", dept.getDeptName());
                }
            }
            if (candidate.getProjectId() != null) {
                var project = deptMapper.selectById(candidate.getProjectId());
                if (project != null) {
                    data.put("项目名称", project.getDeptName());
                }
            }
            
            return generateBackgroundCheck(data);
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                .body(Result.error("生成背景调查报告失败: " + e.getMessage()));
        }
    }
    
    /**
     * 生成背景调查报告
     */
    @PostMapping("/background-check/generate")
    public ResponseEntity<?> generateBackgroundCheck(@RequestBody Map<String, String> data) {
        try {
            if (backgroundCheckTemplateService.excelTemplateExists()) {
                byte[] excelBytes = backgroundCheckTemplateService.generateExcel(data);
                String filename = "背景调查报告_" + data.getOrDefault("姓名", "文档") + ".xlsx";
                String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8.toString()).replace("+", "%20");
                
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
                headers.setContentDispositionFormData("attachment", encodedFilename);
                headers.set("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFilename);
                
                return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelBytes);
            } else if (backgroundCheckTemplateService.wordTemplateExists()) {
                byte[] wordBytes = backgroundCheckTemplateService.generateWord(data);
                String filename = "背景调查报告_" + data.getOrDefault("姓名", "文档") + ".docx";
                String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8.toString()).replace("+", "%20");
                
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"));
                headers.setContentDispositionFormData("attachment", encodedFilename);
                headers.set("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFilename);
                
                return ResponseEntity.ok()
                    .headers(headers)
                    .body(wordBytes);
            } else {
                return ResponseEntity.badRequest()
                    .body(Result.error("背景调查模板不存在，请先在模板管理中上传"));
            }
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                .body(Result.error("生成背景调查报告失败: " + e.getMessage()));
        }
    }
    
    // ==================== 入职办理模板生成接口 ====================
    
    /**
     * 检查合同编号是否已存在
     */
    @GetMapping("/onboarding/check-contract-no")
    public Result<Boolean> checkContractNo(@RequestParam String contractNo) {
        if (!StringUtils.hasText(contractNo)) {
            return Result.success(false);
        }
        // 查询是否存在相同的合同编号
        LambdaQueryWrapper<HrCandidate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HrCandidate::getContractNo, contractNo);
        long count = candidateMapper.selectCount(wrapper);
        return Result.success(count > 0);
    }
    
    /**
     * 生成唯一合同编号
     */
    @GetMapping("/onboarding/generate-contract-no")
    public Result<String> generateContractNo() {
        // 格式：ZHRL + 年月日 + 4位序号
        java.time.LocalDate today = java.time.LocalDate.now();
        String dateStr = String.format("%d%02d%02d", today.getYear(), today.getMonthValue(), today.getDayOfMonth());
        String prefix = "ZHRL" + dateStr;
        
        // 查询当天最大序号
        LambdaQueryWrapper<HrCandidate> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(HrCandidate::getContractNo, prefix);
        wrapper.orderByDesc(HrCandidate::getContractNo);
        wrapper.last("LIMIT 1");
        HrCandidate lastCandidate = candidateMapper.selectOne(wrapper);
        
        int nextSeq = 1;
        if (lastCandidate != null && lastCandidate.getContractNo() != null) {
            String lastNo = lastCandidate.getContractNo();
            if (lastNo.length() > prefix.length()) {
                try {
                    nextSeq = Integer.parseInt(lastNo.substring(prefix.length())) + 1;
                } catch (NumberFormatException e) {
                    nextSeq = 1;
                }
            }
        }
        
        String contractNo = prefix + String.format("%04d", nextSeq);
        return Result.success(contractNo);
    }
    
    /**
     * 生成劳动合同书
     */
    @PostMapping("/onboarding/generate")
    public ResponseEntity<?> generateOnboardingContract(@RequestBody Map<String, String> data) {
        try {
            // 使用OfferTemplateService来处理onboarding模板
            byte[] wordBytes = offerTemplateService.generateOnboardingWord(data);
            String filename = "劳动合同书_" + data.getOrDefault("姓名", "文档") + ".docx";
            String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8.toString()).replace("+", "%20");
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"));
            headers.setContentDispositionFormData("attachment", encodedFilename);
            headers.set("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFilename);
            
            return ResponseEntity.ok()
                .headers(headers)
                .body(wordBytes);
        } catch (FileNotFoundException e) {
            return ResponseEntity.badRequest()
                .body(Result.error("入职办理模板不存在，请先在模板管理中上传"));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                .body(Result.error("生成劳动合同书失败: " + e.getMessage()));
        }
    }
    
    // ==================== 入职Offer接口 ====================
    
    /**
     * 根据候选人ID获取Offer
     */
    @GetMapping("/offer/{candidateId}")
    public Result<HrOffer> getOfferByCandidateId(@PathVariable Long candidateId) {
        return Result.success(offerService.getByCandidateId(candidateId));
    }
    
    /**
     * 保存Offer
     */
    @PostMapping("/offer")
    public Result<Void> saveOffer(@RequestBody HrOffer offer) {
        offerService.saveOrUpdateByCandidateId(offer);
        return Result.success();
    }
    
    // ==================== 私有方法 ====================
    
    /**
     * 查找一级部门（项目名称）
     * 递归向上查找直到找到parentId为0或null的部门
     */
    private com.hr.entity.SysDept findRootDept(com.hr.entity.SysDept dept) {
        if (dept == null) {
            return null;
        }
        // 如果parentId为0或null，说明是一级部门
        if (dept.getParentId() == null || dept.getParentId() == 0) {
            return dept;
        }
        // 递归查找父级部门
        var parentDept = deptMapper.selectById(dept.getParentId());
        return findRootDept(parentDept);
    }
    
    /**
     * 根据手机号查询应聘登记表
     */
    @GetMapping("/application-form/by-phone")
    public Result<HrApplicationForm> getApplicationFormByPhone(@RequestParam String phone) {
        LambdaQueryWrapper<HrApplicationForm> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HrApplicationForm::getPhone, phone)
               .orderByDesc(HrApplicationForm::getId)
               .last("LIMIT 1");
        HrApplicationForm form = applicationFormMapper.selectOne(wrapper);
        return Result.success(form);
    }
    
    /**
     * 根据候选人ID查询应聘登记表
     */
    @GetMapping("/application-form/by-candidate/{candidateId}")
    public Result<HrApplicationForm> getApplicationFormByCandidate(@PathVariable Long candidateId) {
        // 先获取候选人信息
        HrCandidate candidate = candidateMapper.selectById(candidateId);
        if (candidate == null) {
            return Result.error("候选人不存在");
        }
        // 根据手机号查询应聘登记表
        if (!StringUtils.hasText(candidate.getPhone())) {
            return Result.success(null);
        }
        LambdaQueryWrapper<HrApplicationForm> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HrApplicationForm::getPhone, candidate.getPhone())
               .orderByDesc(HrApplicationForm::getId)
               .last("LIMIT 1");
        HrApplicationForm form = applicationFormMapper.selectOne(wrapper);
        return Result.success(form);
    }
    
    /**
     * 更新应聘登记表的应聘岗位
     */
    @PutMapping("/application-form/update-position")
    public Result<Void> updateApplicationFormPosition(@RequestBody Map<String, String> data) {
        String phone = data.get("phone");
        String applyPosition = data.get("applyPosition");
        if (!StringUtils.hasText(phone)) {
            return Result.error("手机号不能为空");
        }
        LambdaQueryWrapper<HrApplicationForm> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HrApplicationForm::getPhone, phone)
               .orderByDesc(HrApplicationForm::getId)
               .last("LIMIT 1");
        HrApplicationForm form = applicationFormMapper.selectOne(wrapper);
        if (form != null) {
            form.setApplyPosition(applyPosition);
            applicationFormMapper.updateById(form);
        }
        return Result.success();
    }
    
    /**
     * 更新应聘登记表
     */
    @PutMapping("/application-form")
    public Result<Void> updateApplicationForm(@RequestBody HrApplicationForm formData) {
        String phone = formData.getPhone();
        if (!StringUtils.hasText(phone)) {
            return Result.error("手机号不能为空");
        }
        
        // 根据手机号查找现有的应聘登记表
        LambdaQueryWrapper<HrApplicationForm> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HrApplicationForm::getPhone, phone)
               .orderByDesc(HrApplicationForm::getId)
               .last("LIMIT 1");
        HrApplicationForm existingForm = applicationFormMapper.selectOne(wrapper);
        
        if (existingForm == null) {
            return Result.error("未找到该手机号的应聘登记表");
        }
        
        // 更新所有字段（除了ID和手机号）
        existingForm.setApplyPosition(formData.getApplyPosition());
        existingForm.setName(formData.getName());
        existingForm.setGender(formData.getGender());
        existingForm.setBirthDate(formData.getBirthDate());
        existingForm.setMaritalStatus(formData.getMaritalStatus());
        existingForm.setEthnicity(formData.getEthnicity());
        existingForm.setEducation(formData.getEducation());
        existingForm.setMajor(formData.getMajor());
        existingForm.setHeight(formData.getHeight());
        existingForm.setWeight(formData.getWeight());
        existingForm.setPoliticalStatus(formData.getPoliticalStatus());
        existingForm.setIdCard(formData.getIdCard());
        existingForm.setNativePlace(formData.getNativePlace());
        existingForm.setDomicile(formData.getDomicile());
        existingForm.setCurrentAddress(formData.getCurrentAddress());
        existingForm.setEmergencyContact(formData.getEmergencyContact());
        existingForm.setEmergencyRelation(formData.getEmergencyRelation());
        existingForm.setEmergencyPhone(formData.getEmergencyPhone());
        existingForm.setForeignLanguage(formData.getForeignLanguage());
        existingForm.setComputerSkills(formData.getComputerSkills());
        existingForm.setHasRelativeInCompany(formData.getHasRelativeInCompany());
        existingForm.setRelativeName(formData.getRelativeName());
        existingForm.setRelativePosition(formData.getRelativePosition());
        existingForm.setHasInfectiousDisease(formData.getHasInfectiousDisease());
        existingForm.setHasMajorIllness(formData.getHasMajorIllness());
        existingForm.setCanOvertime(formData.getCanOvertime());
        existingForm.setCanBusinessTrip(formData.getCanBusinessTrip());
        existingForm.setCanRelocate(formData.getCanRelocate());
        existingForm.setExpectedSalary(formData.getExpectedSalary());
        existingForm.setExpectedStartDate(formData.getExpectedStartDate());
        existingForm.setEducationHistory(formData.getEducationHistory());
        existingForm.setWorkHistory(formData.getWorkHistory());
        existingForm.setFamilyMembers(formData.getFamilyMembers());
        // 签名和签名日期不更新，保持原有数据
        
        applicationFormMapper.updateById(existingForm);
        return Result.success();
    }
    
    // ==================== Offer模板接口 ====================
    
    /**
     * 上传Offer模板
     */
    @PostMapping("/offer/template/upload")
    public Result<String> uploadOfferTemplate(@RequestParam("file") MultipartFile file) {
        try {
            String path = offerTemplateService.uploadTemplate(file);
            // 保存原始文件名
            offerTemplateService.setOriginalFilename(file.getOriginalFilename());
            return Result.success(path);
        } catch (Exception e) {
            return Result.error("模板上传失败: " + e.getMessage());
        }
    }
    
    /**
     * 检查模板是否存在
     */
    @GetMapping("/offer/template/exists")
    public Result<Boolean> checkTemplateExists() {
        return Result.success(offerTemplateService.templateExists());
    }
    
    /**
     * 获取模板信息
     */
    @GetMapping("/offer/template/info")
    public Result<Map<String, Object>> getTemplateInfo() {
        return Result.success(offerTemplateService.getTemplateInfo());
    }
    
    /**
     * 下载模板文件
     */
    @GetMapping("/offer/template/download")
    public ResponseEntity<byte[]> downloadTemplate() {
        try {
            byte[] bytes = offerTemplateService.getTemplateBytes();
            String filename = offerTemplateService.getOriginalFilename();
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", 
                new String(filename.getBytes("UTF-8"), "ISO-8859-1"));
            
            return ResponseEntity.ok()
                .headers(headers)
                .body(bytes);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    /**
     * 获取支持的占位符列表
     */
    @GetMapping("/offer/template/placeholders")
    public Result<String[]> getPlaceholders() {
        return Result.success(offerTemplateService.getSupportedPlaceholders());
    }
    
    /**
     * 导出入职OFFER（使用模板管理中的模板）
     */
    @PostMapping("/offer/generate")
    public ResponseEntity<byte[]> generateOffer(@RequestBody Map<String, String> data) {
        try {
            byte[] wordBytes = offerTemplateService.generateWord(data);
            String filename = "入职OFFER_" + data.getOrDefault("姓名", "文档") + ".docx";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            String encodedFilename = java.net.URLEncoder.encode(filename, "UTF-8").replace("+", "%20");
            headers.set("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFilename);
            
            return ResponseEntity.ok()
                .headers(headers)
                .body(wordBytes);
        } catch (FileNotFoundException e) {
            return ResponseEntity.badRequest()
                .body(("模板文件不存在，请在模板管理中上传入职OFFER模板").getBytes());
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(("导出失败: " + e.getMessage()).getBytes());
        }
    }
    
    /**
     * 生成Offer Word文档
     */
    @PostMapping("/offer/generate/word")
    public ResponseEntity<byte[]> generateOfferWord(@RequestBody Map<String, String> data) {
        try {
            byte[] wordBytes = offerTemplateService.generateWord(data);
            String filename = "入职OFFER_" + data.getOrDefault("姓名", "文档") + ".docx";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", 
                new String(filename.getBytes("UTF-8"), "ISO-8859-1"));
            
            return ResponseEntity.ok()
                .headers(headers)
                .body(wordBytes);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    /**
     * 生成Offer PDF文档 - 下载Word格式（需要手动转换为PDF）
     */
    @PostMapping("/offer/generate/pdf")
    public ResponseEntity<byte[]> generateOfferPdf(@RequestBody Map<String, String> data) {
        try {
            byte[] wordBytes = offerTemplateService.generateWord(data);
            String filename = "入职OFFER_" + data.getOrDefault("姓名", "文档") + ".docx";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", 
                new String(filename.getBytes("UTF-8"), "ISO-8859-1"));
            
            return ResponseEntity.ok()
                .headers(headers)
                .body(wordBytes);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    // ==================== 应聘登记表导出 API ====================
    
    /**
     * 生成应聘登记表（自动检测模板类型）
     */
    @PostMapping("/application-form/generate")
    public ResponseEntity<?> generateApplicationForm(@RequestBody Map<String, String> data) {
        try {
            // 优先检测Excel模板，其次Word模板
            if (applicationFormTemplateService.excelTemplateExists()) {
                byte[] excelBytes = applicationFormTemplateService.generateExcel(data);
                String filename = "应聘登记表_" + data.getOrDefault("姓名", "文档") + ".xlsx";
                String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8.toString()).replace("+", "%20");
                
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
                headers.set("Content-Disposition", "attachment; filename=\"" + encodedFilename + "\"; filename*=UTF-8''" + encodedFilename);
                
                return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelBytes);
            } else if (applicationFormTemplateService.wordTemplateExists()) {
                byte[] wordBytes = applicationFormTemplateService.generateWord(data);
                String filename = "应聘登记表_" + data.getOrDefault("姓名", "文档") + ".docx";
                String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8.toString()).replace("+", "%20");
                
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
                headers.set("Content-Disposition", "attachment; filename=\"" + encodedFilename + "\"; filename*=UTF-8''" + encodedFilename);
                
                return ResponseEntity.ok()
                    .headers(headers)
                    .body(wordBytes);
            } else {
                return ResponseEntity.badRequest()
                    .body(Result.error("应聘登记表模板不存在，请先在模板管理中上传"));
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Result.error("生成失败: " + e.getMessage()));
        }
    }
    
    /**
     * 生成应聘登记表Word文档
     */
    @PostMapping("/application-form/generate/word")
    public ResponseEntity<?> generateApplicationFormWord(@RequestBody Map<String, String> data) {
        try {
            // 检查模板是否存在
            if (!applicationFormTemplateService.wordTemplateExists()) {
                return ResponseEntity.badRequest()
                    .body(Result.error("应聘登记表Word模板不存在，请先在模板管理中上传"));
            }
            
            byte[] wordBytes = applicationFormTemplateService.generateWord(data);
            String filename = "应聘登记表_" + data.getOrDefault("姓名", "文档") + ".docx";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", 
                new String(filename.getBytes("UTF-8"), "ISO-8859-1"));
            
            return ResponseEntity.ok()
                .headers(headers)
                .body(wordBytes);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Result.error("生成失败: " + e.getMessage()));
        }
    }
    
    /**
     * 生成应聘登记表Excel文档
     */
    @PostMapping("/application-form/generate/excel")
    public ResponseEntity<?> generateApplicationFormExcel(@RequestBody Map<String, String> data) {
        try {
            // 检查模板是否存在
            if (!applicationFormTemplateService.excelTemplateExists()) {
                return ResponseEntity.badRequest()
                    .body(Result.error("应聘登记表Excel模板不存在，请先在模板管理中上传"));
            }
            
            byte[] excelBytes = applicationFormTemplateService.generateExcel(data);
            String filename = "应聘登记表_" + data.getOrDefault("姓名", "文档") + ".xlsx";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", 
                new String(filename.getBytes("UTF-8"), "ISO-8859-1"));
            
            return ResponseEntity.ok()
                .headers(headers)
                .body(excelBytes);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Result.error("生成失败: " + e.getMessage()));
        }
    }
    
    // ==================== 模板管理 API ====================
    
    /**
     * 获取模板列表
     */
    @GetMapping("/template/list")
    public Result<List<HrTemplate>> templateList() {
        List<HrTemplate> templates = templateMapper.selectList(null);
        return Result.success(templates);
    }

    /**
     * 上传模板
     */
    @PostMapping("/template/{stepCode}/upload")
    public Result<Void> uploadTemplate(@PathVariable String stepCode, @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error("请选择要上传的文件");
        }
        
        String originalName = file.getOriginalFilename();
        if (originalName == null || (!originalName.endsWith(".docx") && !originalName.endsWith(".xlsx"))) {
            return Result.error("只支持.docx和.xlsx格式的模板文件");
        }
        
        String stepName = STEP_NAMES.get(stepCode);
        if (stepName == null) {
            return Result.error("无效的步骤代码");
        }

        try {
            // 创建模板目录
            String templateDir = uploadPath + "/templates";
            File dir = new File(templateDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // 保存文件
            String fileType = originalName.endsWith(".docx") ? "docx" : "xlsx";
            String savedFileName = stepCode + "_template." + fileType;
            String filePath = templateDir + "/" + savedFileName;
            file.transferTo(new File(filePath));

            // 更新或新增数据库记录
            LambdaQueryWrapper<HrTemplate> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(HrTemplate::getStepCode, stepCode);
            HrTemplate existing = templateMapper.selectOne(wrapper);

            if (existing != null) {
                existing.setTemplateName(originalName);
                existing.setTemplatePath(filePath);
                existing.setFileType(fileType);
                existing.setUpdateTime(LocalDateTime.now());
                templateMapper.updateById(existing);
            } else {
                HrTemplate template = new HrTemplate();
                template.setStepCode(stepCode);
                template.setStepName(stepName);
                template.setTemplateName(originalName);
                template.setTemplatePath(filePath);
                template.setFileType(fileType);
                template.setCreateTime(LocalDateTime.now());
                template.setUpdateTime(LocalDateTime.now());
                templateMapper.insert(template);
            }

            return Result.success();
        } catch (IOException e) {
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 下载模板
     */
    @GetMapping("/template/{stepCode}/download")
    public ResponseEntity<Resource> downloadTemplate(@PathVariable String stepCode) {
        LambdaQueryWrapper<HrTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HrTemplate::getStepCode, stepCode);
        HrTemplate template = templateMapper.selectOne(wrapper);

        if (template == null || template.getTemplatePath() == null) {
            return ResponseEntity.notFound().build();
        }

        File file = new File(template.getTemplatePath());
        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }

        try {
            Resource resource = new FileSystemResource(file);
            String contentType = template.getFileType().equals("docx") 
                ? "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            
            String encodedName = URLEncoder.encode(template.getTemplateName(), StandardCharsets.UTF_8)
                .replace("+", "%20");

            return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedName)
                .body(resource);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 删除模板
     */
    @DeleteMapping("/template/{stepCode}")
    public Result<Void> deleteTemplate(@PathVariable String stepCode) {
        LambdaQueryWrapper<HrTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HrTemplate::getStepCode, stepCode);
        HrTemplate template = templateMapper.selectOne(wrapper);

        if (template != null) {
            // 删除文件
            if (template.getTemplatePath() != null) {
                File file = new File(template.getTemplatePath());
                if (file.exists()) {
                    file.delete();
                }
            }
            // 删除数据库记录
            templateMapper.deleteById(template.getId());
        }

        return Result.success();
    }
}
