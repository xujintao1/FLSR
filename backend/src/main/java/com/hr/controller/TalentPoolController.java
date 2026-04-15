package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.HrCandidate;
import com.hr.entity.HrTalentPool;
import com.hr.mapper.CandidateMapper;
import com.hr.service.TalentPoolService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/recruit/talent")
public class TalentPoolController {

    @Value("${file.upload-path:/app/uploads}")
    private String uploadPath;
    
    @Autowired
    private TalentPoolService talentPoolService;
    
    @Autowired
    private CandidateMapper candidateMapper;

    /**
     * 分页查询人才库
     */
    @GetMapping("/page")
    public Result<?> page(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String education,
            @RequestParam(required = false) String expectedPosition) {
        Page<HrTalentPool> page = new Page<>(current, size);
        return Result.success(talentPoolService.pageTalents(page, keyword, status, education, expectedPosition));
    }

    /**
     * 获取详情
     */
    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        return Result.success(talentPoolService.getById(id));
    }

    /**
     * 新增人才
     */
    @PostMapping
    public Result<?> save(@RequestBody HrTalentPool talent) {
        talentPoolService.save(talent);
        return Result.success("添加成功");
    }

    /**
     * 更新人才信息
     */
    @PutMapping
    public Result<?> update(@RequestBody HrTalentPool talent) {
        talentPoolService.updateById(talent);
        return Result.success("更新成功");
    }

    /**
     * 删除人才
     */
    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        talentPoolService.removeById(id);
        return Result.success("删除成功");
    }

    /**
     * 更新联系时间
     */
    @PutMapping("/{id}/contact")
    public Result<?> updateContact(@PathVariable Long id) {
        HrTalentPool talent = talentPoolService.getById(id);
        if (talent != null) {
            talent.setLastContactTime(LocalDateTime.now());
            talent.setStatus("contacted");
            talentPoolService.updateById(talent);
        }
        return Result.success("已更新联系时间");
    }

    /**
     * 统计数据
     */
    @GetMapping("/statistics")
    public Result<?> statistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", talentPoolService.count());
        stats.put("available", talentPoolService.lambdaQuery().eq(HrTalentPool::getStatus, "available").count());
        stats.put("contacted", talentPoolService.lambdaQuery().eq(HrTalentPool::getStatus, "contacted").count());
        stats.put("interviewing", talentPoolService.lambdaQuery().eq(HrTalentPool::getStatus, "interviewing").count());
        stats.put("hired", talentPoolService.lambdaQuery().eq(HrTalentPool::getStatus, "hired").count());
        return Result.success(stats);
    }
    
    /**
     * 将候选人加入人才库
     */
    @PostMapping("/from-candidate/{candidateId}")
    public Result<?> addFromCandidate(@PathVariable Long candidateId, @RequestParam(required = false) String remark) {
        HrCandidate candidate = candidateMapper.selectById(candidateId);
        if (candidate == null) {
            return Result.error("候选人不存在");
        }
        
        // 检查是否已在人才库中
        LambdaQueryWrapper<HrTalentPool> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HrTalentPool::getCandidateId, candidateId);
        if (talentPoolService.count(wrapper) > 0) {
            return Result.error("该候选人已在人才库中");
        }
        
        // 创建人才库记录
        HrTalentPool talent = new HrTalentPool();
        talent.setCandidateId(candidateId);
        talent.setName(candidate.getName());
        talent.setPhone(candidate.getPhone());
        talent.setEmail(candidate.getEmail());
        talent.setGender(candidate.getGender());
        talent.setEducation(candidate.getEducation());
        talent.setMajor(candidate.getMajor());
        talent.setWorkYears(candidate.getWorkYears());
        talent.setExpectedPosition(candidate.getApplyPosition());
        talent.setExpectedSalary(candidate.getExpectedSalary());
        talent.setCurrentCompany(candidate.getCurrentCompany());
        talent.setCurrentPosition(candidate.getCurrentPosition());
        talent.setSource(candidate.getSource());
        talent.setResumeFile(candidate.getResumeUrl());
        talent.setRemark(remark != null ? remark : "从招聘流程转入");
        talent.setStatus("available");
        
        talentPoolService.save(talent);
        
        // 更新候选人状态为已入库
        candidate.setStatus("人才库");
        candidateMapper.updateById(candidate);
        
        return Result.success("已加入人才库");
    }
    
    /**
     * 上传附件
     */
    @PostMapping("/upload")
    public Result<?> uploadAttachment(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error("请选择要上传的文件");
        }
        
        try {
            // 创建上传目录
            String talentDir = uploadPath + "/talent";
            File dir = new File(talentDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            
            // 生成唯一文件名
            String originalName = file.getOriginalFilename();
            String ext = originalName != null && originalName.contains(".") 
                ? originalName.substring(originalName.lastIndexOf(".")) : "";
            String fileName = UUID.randomUUID().toString() + ext;
            
            // 保存文件
            File dest = new File(talentDir, fileName);
            file.transferTo(dest);
            
            // 返回文件信息
            Map<String, String> result = new HashMap<>();
            result.put("url", "/uploads/talent/" + fileName);
            result.put("name", originalName);
            
            return Result.success(result);
        } catch (IOException e) {
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }
}
