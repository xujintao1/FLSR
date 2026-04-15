package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.entity.SealApplication;
import com.hr.entity.SealInfo;
import com.hr.mapper.SealApplicationMapper;
import com.hr.mapper.SealInfoMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 印章管理服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SealService {
    
    private final SealInfoMapper sealInfoMapper;
    private final SealApplicationMapper applicationMapper;
    private final OaApiClient oaApiClient;
    
    private static final AtomicLong applicationCounter = new AtomicLong(System.currentTimeMillis());
    
    // ==================== 印章管理 ====================
    
    /**
     * 分页查询印章列表
     */
    public IPage<SealInfo> listSeals(int page, int size, String keyword, Integer status) {
        LambdaQueryWrapper<SealInfo> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(SealInfo::getSealName, keyword)
                    .or().like(SealInfo::getCompany, keyword)
                    .or().like(SealInfo::getKeeper, keyword));
        }
        if (status != null) {
            wrapper.eq(SealInfo::getStatus, status);
        }
        wrapper.orderByAsc(SealInfo::getCompany)
               .orderByAsc(SealInfo::getSealType);
        return sealInfoMapper.selectPage(new Page<>(page, size), wrapper);
    }
    
    /**
     * 获取所有可用印章
     */
    public List<SealInfo> listAllSeals() {
        LambdaQueryWrapper<SealInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SealInfo::getStatus, 1)
               .orderByAsc(SealInfo::getCompany)
               .orderByAsc(SealInfo::getSealType);
        return sealInfoMapper.selectList(wrapper);
    }
    
    /**
     * 获取印章详情
     */
    public SealInfo getSealById(Long id) {
        return sealInfoMapper.selectById(id);
    }
    
    /**
     * 添加印章
     */
    @Transactional
    public void addSeal(SealInfo seal) {
        seal.setStatus(1);
        sealInfoMapper.insert(seal);
    }
    
    /**
     * 更新印章
     */
    @Transactional
    public void updateSeal(SealInfo seal) {
        sealInfoMapper.updateById(seal);
    }
    
    /**
     * 删除印章
     */
    @Transactional
    public void deleteSeal(Long id) {
        // 检查是否有进行中的用印申请
        LambdaQueryWrapper<SealApplication> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SealApplication::getSealId, id)
               .in(SealApplication::getStatus, 0, 1); // 待审批或审批中
        Long count = applicationMapper.selectCount(wrapper);
        if (count > 0) {
            throw new RuntimeException("该印章有进行中的用印申请，无法删除");
        }
        sealInfoMapper.deleteById(id);
    }
    
    /**
     * 批量删除印章
     */
    @Transactional
    public void batchDeleteSeals(List<Long> ids) {
        for (Long id : ids) {
            deleteSeal(id);
        }
    }
    
    /**
     * 导出印章列表
     */
    public byte[] exportSeals(String keyword, Integer status) {
        LambdaQueryWrapper<SealInfo> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(SealInfo::getSealName, keyword)
                    .or().like(SealInfo::getCompany, keyword)
                    .or().like(SealInfo::getKeeper, keyword));
        }
        if (status != null) {
            wrapper.eq(SealInfo::getStatus, status);
        }
        List<SealInfo> list = sealInfoMapper.selectList(wrapper);
        
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("印章管理");
            String[] headers = {"印章名称", "印章类型", "所属公司", "保管人", "保管人电话", "存放位置", "状态", "备注"};
            
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }
            
            int rowNum = 1;
            for (SealInfo seal : list) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(seal.getSealName() != null ? seal.getSealName() : "");
                row.createCell(1).setCellValue(seal.getSealType() != null ? seal.getSealType() : "");
                row.createCell(2).setCellValue(seal.getCompany() != null ? seal.getCompany() : "");
                row.createCell(3).setCellValue(seal.getKeeper() != null ? seal.getKeeper() : "");
                row.createCell(4).setCellValue(seal.getKeeperPhone() != null ? seal.getKeeperPhone() : "");
                row.createCell(5).setCellValue(seal.getLocation() != null ? seal.getLocation() : "");
                row.createCell(6).setCellValue(seal.getStatus() == 1 ? "正常" : "停用");
                row.createCell(7).setCellValue(seal.getRemark() != null ? seal.getRemark() : "");
            }
            
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("导出失败: " + e.getMessage());
        }
    }
    
    /**
     * 生成导入模板
     */
    public byte[] generateTemplate() {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("印章导入模板");
            String[] headers = {"印章名称*", "印章类型*", "所属公司*", "保管人", "保管人电话", "存放位置", "备注"};
            
            Row headerRow = sheet.createRow(0);
            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);
            
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 4000);
            }
            
            // 添加示例数据
            Row exampleRow = sheet.createRow(1);
            exampleRow.createCell(0).setCellValue("公司公章");
            exampleRow.createCell(1).setCellValue("公章");
            exampleRow.createCell(2).setCellValue("XX有限公司");
            exampleRow.createCell(3).setCellValue("张三");
            exampleRow.createCell(4).setCellValue("13800000000");
            exampleRow.createCell(5).setCellValue("行政部保险柜");
            exampleRow.createCell(6).setCellValue("");
            
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("生成模板失败: " + e.getMessage());
        }
    }
    
    /**
     * 校验导入数据
     */
    public Map<String, Object> validateImport(MultipartFile file) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> dataList = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            int lastRow = sheet.getLastRowNum();
            
            for (int i = 1; i <= lastRow; i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                
                Map<String, Object> data = new HashMap<>();
                data.put("row", i + 1);
                data.put("sealName", getCellValue(row.getCell(0)));
                data.put("sealType", getCellValue(row.getCell(1)));
                data.put("company", getCellValue(row.getCell(2)));
                data.put("keeper", getCellValue(row.getCell(3)));
                data.put("keeperPhone", getCellValue(row.getCell(4)));
                data.put("location", getCellValue(row.getCell(5)));
                data.put("remark", getCellValue(row.getCell(6)));
                
                // 校验必填字段
                if (!StringUtils.hasText((String) data.get("sealName"))) {
                    errors.add("第" + (i + 1) + "行：印章名称不能为空");
                }
                if (!StringUtils.hasText((String) data.get("sealType"))) {
                    errors.add("第" + (i + 1) + "行：印章类型不能为空");
                }
                if (!StringUtils.hasText((String) data.get("company"))) {
                    errors.add("第" + (i + 1) + "行：所属公司不能为空");
                }
                
                dataList.add(data);
            }
        } catch (Exception e) {
            errors.add("文件解析失败: " + e.getMessage());
        }
        
        result.put("data", dataList);
        result.put("errors", errors);
        return result;
    }
    
    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        cell.setCellType(CellType.STRING);
        return cell.getStringCellValue().trim();
    }
    
    /**
     * 导入印章
     */
    @Transactional
    public void importSeals(String fileName, List<Map<String, Object>> dataList) {
        Long batchId = System.currentTimeMillis();
        for (Map<String, Object> data : dataList) {
            SealInfo seal = new SealInfo();
            seal.setSealName((String) data.get("sealName"));
            seal.setSealType((String) data.get("sealType"));
            seal.setCompany((String) data.get("company"));
            seal.setKeeper((String) data.get("keeper"));
            seal.setKeeperPhone((String) data.get("keeperPhone"));
            seal.setLocation((String) data.get("location"));
            seal.setRemark((String) data.get("remark"));
            seal.setStatus(1);
            seal.setImportBatchId(batchId);
            sealInfoMapper.insert(seal);
        }
        log.info("导入印章成功，文件: {}，数量: {}，批次: {}", fileName, dataList.size(), batchId);
    }
    
    /**
     * 获取导入历史
     */
    public List<Map<String, Object>> getImportHistory() {
        return sealInfoMapper.getImportHistory();
    }
    
    /**
     * 撤销导入
     */
    @Transactional
    public void undoImport(Long batchId) {
        LambdaQueryWrapper<SealInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SealInfo::getImportBatchId, batchId);
        sealInfoMapper.delete(wrapper);
        log.info("撤销导入成功，批次: {}", batchId);
    }
    
    // ==================== 用印申请 ====================
    
    /**
     * 分页查询用印申请
     */
    public IPage<SealApplication> listApplications(int page, int size, Long sealId, 
            Integer status, Long applicantId, String keyword) {
        LambdaQueryWrapper<SealApplication> wrapper = new LambdaQueryWrapper<>();
        if (sealId != null) {
            wrapper.eq(SealApplication::getSealId, sealId);
        }
        if (status != null) {
            wrapper.eq(SealApplication::getStatus, status);
        }
        if (applicantId != null) {
            wrapper.eq(SealApplication::getApplicantId, applicantId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(SealApplication::getApplicantName, keyword)
                    .or().like(SealApplication::getDocumentName, keyword)
                    .or().like(SealApplication::getApplyReason, keyword));
        }
        wrapper.orderByDesc(SealApplication::getCreateTime);
        
        Page<SealApplication> pageObj = new Page<>(page, size);
        IPage<SealApplication> result = applicationMapper.selectPage(pageObj, wrapper);
        
        // 填充印章信息
        result.getRecords().forEach(app -> {
            SealInfo seal = sealInfoMapper.selectById(app.getSealId());
            if (seal != null) {
                app.setSealName(seal.getSealName());
                app.setSealType(seal.getSealType());
            }
        });
        
        return result;
    }
    
    /**
     * 获取申请详情
     */
    public SealApplication getApplicationById(Long id) {
        SealApplication app = applicationMapper.selectById(id);
        if (app != null) {
            SealInfo seal = sealInfoMapper.selectById(app.getSealId());
            if (seal != null) {
                app.setSealName(seal.getSealName());
                app.setSealType(seal.getSealType());
            }
        }
        return app;
    }
    
    /**
     * 生成申请编号
     */
    private String generateApplicationNo() {
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return "YZ" + dateStr + String.format("%04d", applicationCounter.incrementAndGet() % 10000);
    }
    
    /**
     * 提交用印申请
     */
    @Transactional
    public SealApplication submitApplication(SealApplication application) {
        // 验证印章是否存在且可用
        SealInfo seal = sealInfoMapper.selectById(application.getSealId());
        if (seal == null) {
            throw new RuntimeException("印章不存在");
        }
        if (seal.getStatus() != 1) {
            throw new RuntimeException("印章已停用");
        }
        
        // 生成申请编号
        application.setApplicationNo(generateApplicationNo());
        application.setStatus(0); // 待审批
        applicationMapper.insert(application);
        
        // 提交到OA审批流程
        try {
            Map<String, Object> formData = new java.util.HashMap<>();
            formData.put("applicationNo", application.getApplicationNo());
            formData.put("sealName", seal.getSealName());
            formData.put("applyReason", application.getApplyReason());
            formData.put("documentName", application.getDocumentName() != null ? application.getDocumentName() : "");
            formData.put("useCount", application.getUseCount().toString());
            
            Map<String, Object> result = oaApiClient.startProcess(
                application.getId(),
                "SEAL_APPLICATION",
                "【用印申请】" + application.getApplicantName() + " - " + seal.getSealName(),
                null, // employeeNo
                application.getApplicantName(),
                application.getDeptName(),
                formData,
                "https://rlxz.ahzhongheng.com/api/admin/seal/callback/approval"
            );
            
            if (result != null && result.get("processInstanceId") != null) {
                String processId = result.get("processInstanceId").toString();
                application.setOaProcessId(processId);
                application.setStatus(1); // 审批中
                applicationMapper.updateById(application);
                log.info("用印申请 {} 已提交OA审批，流程ID: {}", application.getApplicationNo(), processId);
            }
        } catch (Exception e) {
            log.error("提交OA审批失败: {}", e.getMessage());
            // 审批提交失败，但申请已保存，可以手动重新提交
        }
        
        return application;
    }
    
    /**
     * 取消申请
     */
    @Transactional
    public void cancelApplication(Long id) {
        SealApplication app = applicationMapper.selectById(id);
        if (app == null) {
            throw new RuntimeException("申请不存在");
        }
        if (app.getStatus() != 0 && app.getStatus() != 1) {
            throw new RuntimeException("当前状态不允许取消");
        }
        
        // TODO: 取消OA流程
        
        applicationMapper.deleteById(id);
    }
    
    /**
     * 确认用印
     */
    @Transactional
    public void confirmUse(Long id) {
        SealApplication app = applicationMapper.selectById(id);
        if (app == null) {
            throw new RuntimeException("申请不存在");
        }
        if (app.getStatus() != 2) {
            throw new RuntimeException("只有审批通过的申请才能确认用印");
        }
        
        app.setStatus(4); // 已用印
        app.setUseTime(LocalDateTime.now());
        applicationMapper.updateById(app);
    }
    
    /**
     * OA审批回调
     */
    @Transactional
    public void handleApprovalCallback(String processId, int result) {
        LambdaQueryWrapper<SealApplication> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SealApplication::getOaProcessId, processId);
        SealApplication app = applicationMapper.selectOne(wrapper);
        
        if (app == null) {
            log.warn("未找到对应的用印申请，流程ID: {}", processId);
            return;
        }
        
        app.setStatus(result == 1 ? 2 : 3); // 1-通过 -> 2-已通过, 其他 -> 3-已拒绝
        app.setApproveTime(LocalDateTime.now());
        applicationMapper.updateById(app);
        
        log.info("用印申请 {} 审批完成，结果: {}", app.getApplicationNo(), result == 1 ? "通过" : "拒绝");
    }
}
