package com.hr.controller;

import cn.hutool.extra.qrcode.QrCodeUtil;
import cn.hutool.extra.qrcode.QrConfig;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hr.common.Result;
import com.hr.entity.HrApplicationForm;
import com.hr.entity.HrCandidate;
import com.hr.entity.HrInterviewInvite;
import com.hr.mapper.ApplicationFormMapper;
import com.hr.mapper.CandidateMapper;
import com.hr.mapper.InterviewInviteMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.awt.Color;
import java.io.IOException;

/**
 * 公开接口控制器（不需要登录认证）
 */
@RestController
@RequestMapping("/api/public")
public class PublicController {

    @Autowired
    private ApplicationFormMapper applicationFormMapper;
    
    @Autowired
    private CandidateMapper candidateMapper;
    
    @Autowired
    private InterviewInviteMapper interviewInviteMapper;
    
    @Value("${app.frontend-url:https://rlxz.ahzhongheng.com}")
    private String frontendUrl;

    /**
     * 提交应聘登记表
     * 自动创建候选人记录和面试邀约记录，显示在面试邀约列表中
     */
    @PostMapping("/application-form")
    public Result<Void> submitApplicationForm(@RequestBody HrApplicationForm form) {
        form.setStatus("pending");
        
        // 删除所有相同手机号的旧记录，确保只保留一条
        LambdaQueryWrapper<HrApplicationForm> formWrapper = new LambdaQueryWrapper<>();
        formWrapper.eq(HrApplicationForm::getPhone, form.getPhone());
        applicationFormMapper.delete(formWrapper);
        
        // 插入新记录
        applicationFormMapper.insert(form);
        
        // 检查是否已存在该手机号的候选人，存在则更新，不存在则创建
        LambdaQueryWrapper<HrCandidate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HrCandidate::getPhone, form.getPhone())
               .orderByDesc(HrCandidate::getId)
               .last("LIMIT 1");
        HrCandidate existingCandidate = candidateMapper.selectOne(wrapper);
        
        // 删除其他重复的候选人记录（只保留最新的一条）
        if (existingCandidate != null) {
            LambdaQueryWrapper<HrCandidate> deleteWrapper = new LambdaQueryWrapper<>();
            deleteWrapper.eq(HrCandidate::getPhone, form.getPhone())
                         .ne(HrCandidate::getId, existingCandidate.getId());
            candidateMapper.delete(deleteWrapper);
        }
        
        Long candidateId;
        if (existingCandidate != null) {
            // 已存在则更新候选人信息（不覆盖招聘渠道，保留HR设置的值）
            existingCandidate.setName(form.getName());
            existingCandidate.setGender(form.getGender());
            existingCandidate.setEducation(form.getEducation());
            existingCandidate.setApplyPosition(form.getApplyPosition());
            existingCandidate.setExpectedSalary(form.getExpectedSalary());
            candidateMapper.updateById(existingCandidate);
            candidateId = existingCandidate.getId();
        } else {
            // 创建新候选人
            HrCandidate candidate = new HrCandidate();
            candidate.setName(form.getName());
            candidate.setPhone(form.getPhone());
            candidate.setGender(form.getGender());
            candidate.setIdCard(form.getIdCard());
            candidate.setEducation(form.getEducation());
            candidate.setMajor(form.getMajor());
            candidate.setApplyPosition(form.getApplyPosition());
            candidate.setExpectedSalary(form.getExpectedSalary());
            candidate.setStatus("pending");
            candidate.setCurrentStep(1); // 面试邀约阶段
            candidateMapper.insert(candidate);
            candidateId = candidate.getId();
            
            // 创建面试邀约记录
            HrInterviewInvite invite = new HrInterviewInvite();
            invite.setCandidateId(candidateId);
            invite.setInterviewType("onsite");
            interviewInviteMapper.insert(invite);
        }
        
        // 关联应聘登记表到候选人
        form.setCandidateId(candidateId);
        applicationFormMapper.updateById(form);
        
        return Result.success();
    }
    
    /**
     * 获取应聘登记表二维码图片
     * 直接返回PNG图片
     */
    @GetMapping("/application-form/qrcode")
    public void getApplicationFormQrCode(HttpServletResponse response) throws IOException {
        String formUrl = frontendUrl + "/apply";
        
        QrConfig config = new QrConfig(300, 300);
        config.setBackColor(Color.WHITE);
        config.setForeColor(Color.BLACK);
        config.setMargin(2);
        
        response.setContentType("image/png");
        response.setHeader("Cache-Control", "max-age=86400"); // 缓存1天
        QrCodeUtil.generate(formUrl, config, "png", response.getOutputStream());
    }
    
    /**
     * 获取应聘登记表链接（用于生成二维码）
     */
    @GetMapping("/application-form/url")
    public Result<String> getApplicationFormUrl() {
        return Result.success(frontendUrl + "/apply");
    }
}
