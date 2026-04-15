package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hr.common.Result;
import com.hr.entity.HrTemplate;
import com.hr.mapper.HrTemplateMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/recruit/template")
public class TemplateController {

    @Autowired
    private HrTemplateMapper templateMapper;

    @Value("${file.upload-path:/app/uploads}")
    private String uploadPath;

    private static final Map<String, String> STEP_NAMES = Map.of(
        "invite", "1.面试邀约",
        "interview", "2.面试记录",
        "background", "3.背景调查",
        "offer", "4.入职OFFER",
        "onboarding", "5.入职办理"
    );

    /**
     * 获取模板列表
     */
    @GetMapping("/list")
    public Result<List<HrTemplate>> list() {
        List<HrTemplate> templates = templateMapper.selectList(null);
        return Result.success(templates);
    }

    /**
     * 上传模板
     */
    @PostMapping("/{stepCode}/upload")
    public Result<Void> upload(@PathVariable String stepCode, @RequestParam("file") MultipartFile file) {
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
    @GetMapping("/{stepCode}/download")
    public ResponseEntity<Resource> download(@PathVariable String stepCode) {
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
    @DeleteMapping("/{stepCode}")
    public Result<Void> delete(@PathVariable String stepCode) {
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

    /**
     * 获取单个模板信息
     */
    @GetMapping("/{stepCode}")
    public Result<HrTemplate> get(@PathVariable String stepCode) {
        LambdaQueryWrapper<HrTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HrTemplate::getStepCode, stepCode);
        HrTemplate template = templateMapper.selectOne(wrapper);
        return Result.success(template);
    }
}
