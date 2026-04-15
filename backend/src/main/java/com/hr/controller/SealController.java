package com.hr.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hr.common.Result;
import com.hr.entity.SealApplication;
import com.hr.entity.SealInfo;
import com.hr.entity.SysUser;
import com.hr.service.SealService;
import com.hr.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 印章管理控制器
 */
@RestController
@RequestMapping("/api/admin/seal")
@RequiredArgsConstructor
public class SealController {
    
    private final SealService sealService;
    
    // ==================== 印章管理 ====================
    
    /**
     * 分页查询印章列表
     */
    @GetMapping("/list")
    public Result<IPage<SealInfo>> listSeals(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        return Result.success(sealService.listSeals(page, size, keyword, status));
    }
    
    /**
     * 获取所有可用印章（下拉选项用）
     */
    @GetMapping("/all")
    public Result<List<SealInfo>> listAllSeals() {
        return Result.success(sealService.listAllSeals());
    }
    
    /**
     * 获取印章详情
     */
    @GetMapping("/{id}")
    public Result<SealInfo> getSealById(@PathVariable Long id) {
        return Result.success(sealService.getSealById(id));
    }
    
    /**
     * 添加印章
     */
    @PostMapping
    public Result<Void> addSeal(@RequestBody SealInfo seal) {
        sealService.addSeal(seal);
        return Result.success("添加成功", null);
    }
    
    /**
     * 更新印章
     */
    @PutMapping("/{id}")
    public Result<Void> updateSeal(@PathVariable Long id, @RequestBody SealInfo seal) {
        seal.setId(id);
        sealService.updateSeal(seal);
        return Result.success("更新成功", null);
    }
    
    /**
     * 删除印章
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteSeal(@PathVariable Long id) {
        sealService.deleteSeal(id);
        return Result.success("删除成功", null);
    }
    
    /**
     * 批量删除印章
     */
    @DeleteMapping("/batch")
    public Result<Void> batchDeleteSeals(@RequestBody List<Long> ids) {
        sealService.batchDeleteSeals(ids);
        return Result.success("批量删除成功", null);
    }
    
    /**
     * 导出印章列表
     */
    @GetMapping("/export")
    public ResponseEntity<byte[]> exportSeals(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        byte[] data = sealService.exportSeals(keyword, status);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("attachment", "seal_export.xlsx");
        return ResponseEntity.ok().headers(headers).body(data);
    }
    
    /**
     * 下载导入模板
     */
    @GetMapping("/template")
    public ResponseEntity<byte[]> downloadTemplate() {
        byte[] data = sealService.generateTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("attachment", "seal_template.xlsx");
        return ResponseEntity.ok().headers(headers).body(data);
    }
    
    /**
     * 校验导入数据
     */
    @PostMapping("/import/validate")
    public Result<Map<String, Object>> validateImport(@RequestParam("file") MultipartFile file) {
        return Result.success(sealService.validateImport(file));
    }
    
    /**
     * 确认导入
     */
    @PostMapping("/import")
    public Result<Void> confirmImport(@RequestBody Map<String, Object> data) {
        String fileName = (String) data.get("fileName");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> importData = (List<Map<String, Object>>) data.get("data");
        sealService.importSeals(fileName, importData);
        return Result.success("导入成功", null);
    }
    
    /**
     * 获取导入历史
     */
    @GetMapping("/import/history")
    public Result<List<Map<String, Object>>> getImportHistory() {
        return Result.success(sealService.getImportHistory());
    }
    
    /**
     * 撤销导入
     */
    @PostMapping("/import/undo/{batchId}")
    public Result<Void> undoImport(@PathVariable Long batchId) {
        sealService.undoImport(batchId);
        return Result.success("撤销成功", null);
    }
    
    // ==================== 用印申请 ====================
    
    /**
     * 分页查询用印申请
     */
    @GetMapping("/application/list")
    public Result<IPage<SealApplication>> listApplications(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long sealId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Boolean onlyMine,
            @RequestParam(required = false) String keyword) {
        Long applicantId = null;
        if (Boolean.TRUE.equals(onlyMine)) {
            SysUser currentUser = SecurityUtils.getCurrentUser();
            if (currentUser != null) {
                applicantId = currentUser.getId();
            }
        }
        return Result.success(sealService.listApplications(page, size, sealId, status, applicantId, keyword));
    }
    
    /**
     * 获取申请详情
     */
    @GetMapping("/application/{id}")
    public Result<SealApplication> getApplicationById(@PathVariable Long id) {
        return Result.success(sealService.getApplicationById(id));
    }
    
    /**
     * 提交用印申请
     */
    @PostMapping("/application")
    public Result<SealApplication> submitApplication(@RequestBody SealApplication application) {
        SysUser currentUser = SecurityUtils.getCurrentUser();
        if (currentUser != null) {
            application.setApplicantId(currentUser.getId());
            application.setApplicantName(currentUser.getRealName());
            application.setDeptName(currentUser.getDeptName());
        }
        return Result.success("提交成功", sealService.submitApplication(application));
    }
    
    /**
     * 取消申请
     */
    @DeleteMapping("/application/{id}")
    public Result<Void> cancelApplication(@PathVariable Long id) {
        sealService.cancelApplication(id);
        return Result.success("取消成功", null);
    }
    
    /**
     * 确认用印
     */
    @PostMapping("/application/{id}/confirm")
    public Result<Void> confirmUse(@PathVariable Long id) {
        sealService.confirmUse(id);
        return Result.success("确认成功", null);
    }
    
    /**
     * OA审批回调
     */
    @PostMapping("/callback/approval")
    public Result<Void> handleApprovalCallback(@RequestBody Map<String, Object> data) {
        String processId = (String) data.get("processId");
        Integer result = (Integer) data.get("result");
        if (processId != null && result != null) {
            sealService.handleApprovalCallback(processId, result);
        }
        return Result.success(null);
    }
}
