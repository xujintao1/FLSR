package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.ExternalTrain;
import com.hr.service.ExternalTrainService;
import com.hr.entity.TrainImportHistory;
import com.hr.service.TrainImportHistoryService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/train/external")
public class ExternalTrainController {

    @Autowired
    private ExternalTrainService externalTrainService;
    
    @Autowired
    private TrainImportHistoryService importHistoryService;

    @GetMapping("/page")
    public Result<?> page(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String projectName,
            @RequestParam(required = false) String trainName,
            @RequestParam(required = false) String status) {
        LambdaQueryWrapper<ExternalTrain> wrapper = new LambdaQueryWrapper<>();
        if (projectName != null && !projectName.isEmpty()) {
            wrapper.like(ExternalTrain::getProjectName, projectName);
        }
        if (trainName != null && !trainName.isEmpty()) {
            wrapper.like(ExternalTrain::getTrainName, trainName);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(ExternalTrain::getStatus, status);
        }
        wrapper.orderByDesc(ExternalTrain::getCreateTime);
        Page<ExternalTrain> page = externalTrainService.page(new Page<>(current, size), wrapper);
        return Result.success(page);
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        return Result.success(externalTrainService.getById(id));
    }

    @PostMapping
    public Result<?> save(@RequestBody ExternalTrain entity) {
        entity.setCreateTime(LocalDateTime.now());
        externalTrainService.save(entity);
        return Result.success();
    }

    @PutMapping
    public Result<?> update(@RequestBody ExternalTrain entity) {
        externalTrainService.updateById(entity);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        externalTrainService.removeById(id);
        return Result.success();
    }

    @DeleteMapping("/batch")
    public Result<?> batchDelete(@RequestBody List<Long> ids) {
        externalTrainService.removeByIds(ids);
        return Result.success();
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=external_train_template.xlsx");
            
            XSSFWorkbook workbook = new XSSFWorkbook();
            XSSFSheet sheet = workbook.createSheet("赴外培训");
            
            String[] headers = {"项目名称", "部门", "培训名称*", "培训日期(yyyy-MM-dd)", "培训机构", "培训天数", "费用", "状态(pending/uncertified/certified)", "备注"};
            XSSFRow headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }
            
            workbook.write(response.getOutputStream());
            workbook.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @GetMapping("/export")
    public void export(
            @RequestParam(required = false) String projectName,
            @RequestParam(required = false) String trainName,
            @RequestParam(required = false) String status,
            HttpServletResponse response) throws IOException {
        LambdaQueryWrapper<ExternalTrain> wrapper = new LambdaQueryWrapper<>();
        if (projectName != null && !projectName.isEmpty()) {
            wrapper.like(ExternalTrain::getProjectName, projectName);
        }
        if (trainName != null && !trainName.isEmpty()) {
            wrapper.like(ExternalTrain::getTrainName, trainName);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(ExternalTrain::getStatus, status);
        }
        wrapper.orderByDesc(ExternalTrain::getCreateTime);
        List<ExternalTrain> list = externalTrainService.list(wrapper);
        
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("赴外培训");
        
        String[] headers = {"项目名称", "部门", "培训名称", "培训日期", "培训机构", "培训天数", "费用", "状态", "备注"};
        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
        }
        
        int rowNum = 1;
        for (ExternalTrain item : list) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(item.getProjectName() != null ? item.getProjectName() : "");
            row.createCell(1).setCellValue(item.getDeptName() != null ? item.getDeptName() : "");
            row.createCell(2).setCellValue(item.getTrainName() != null ? item.getTrainName() : "");
            row.createCell(3).setCellValue(item.getTrainDate() != null ? item.getTrainDate().toString() : "");
            row.createCell(4).setCellValue(item.getTrainOrg() != null ? item.getTrainOrg() : "");
            row.createCell(5).setCellValue(item.getTrainDays() != null ? item.getTrainDays() : 0);
            row.createCell(6).setCellValue(item.getCost() != null ? item.getCost().doubleValue() : 0);
            row.createCell(7).setCellValue(item.getStatus() != null ? item.getStatus() : "");
            row.createCell(8).setCellValue(item.getRemark() != null ? item.getRemark() : "");
        }
        
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode("赴外培训.xlsx", "UTF-8"));
        workbook.write(response.getOutputStream());
        workbook.close();
    }

    @PostMapping("/import/validate")
    public Result<?> validateImport(@RequestParam("file") MultipartFile file) {
        try {
            XSSFWorkbook workbook = new XSSFWorkbook(file.getInputStream());
            XSSFSheet sheet = workbook.getSheetAt(0);
            
            List<String> errors = new ArrayList<>();
            List<Map<String, Object>> dataList = new ArrayList<>();
            
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                XSSFRow row = sheet.getRow(i);
                if (row == null) continue;
                
                String trainName = getCellValue(row, 2);
                if (trainName == null || trainName.trim().isEmpty()) {
                    errors.add("第" + (i + 1) + "行：培训名称不能为空");
                }
                
                Map<String, Object> data = new HashMap<>();
                data.put("row", i + 1);
                data.put("projectName", getCellValue(row, 0));
                data.put("deptName", getCellValue(row, 1));
                data.put("trainName", trainName);
                data.put("trainDate", getCellValue(row, 3));
                data.put("trainOrg", getCellValue(row, 4));
                data.put("trainDays", getIntValue(row, 5));
                data.put("cost", getDoubleValue(row, 6));
                data.put("status", getCellValue(row, 7));
                data.put("remark", getCellValue(row, 8));
                dataList.add(data);
            }
            workbook.close();
            
            Map<String, Object> result = new HashMap<>();
            result.put("total", dataList.size());
            result.put("errors", errors);
            result.put("data", dataList);
            result.put("valid", errors.isEmpty());
            
            return Result.success(result);
        } catch (Exception e) {
            return Result.error("校验失败: " + e.getMessage());
        }
    }

    @PostMapping("/import")
    public Result<?> importData(@RequestBody Map<String, Object> params) {
        try {
            String fileName = (String) params.get("fileName");
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> dataList = (List<Map<String, Object>>) params.get("data");
            
            String batchNo = "EXT" + System.currentTimeMillis();
            List<Long> importedIds = new ArrayList<>();
            
            for (Map<String, Object> data : dataList) {
                ExternalTrain item = new ExternalTrain();
                item.setProjectName((String) data.get("projectName"));
                item.setDeptName((String) data.get("deptName"));
                item.setTrainName((String) data.get("trainName"));
                String trainDateStr = (String) data.get("trainDate");
                if (trainDateStr != null && !trainDateStr.isEmpty()) {
                    try {
                        item.setTrainDate(LocalDate.parse(trainDateStr));
                    } catch (Exception e) {}
                }
                item.setTrainOrg((String) data.get("trainOrg"));
                Object trainDays = data.get("trainDays");
                if (trainDays != null) {
                    item.setTrainDays(((Number) trainDays).intValue());
                }
                Object cost = data.get("cost");
                if (cost != null) {
                    item.setCost(new BigDecimal(cost.toString()));
                }
                item.setStatus((String) data.get("status"));
                item.setRemark((String) data.get("remark"));
                item.setCreateTime(LocalDateTime.now());
                externalTrainService.save(item);
                importedIds.add(item.getId());
            }
            
            TrainImportHistory history = new TrainImportHistory();
            history.setTrainType("external");
            history.setBatchNo(batchNo);
            history.setFileName(fileName);
            history.setImportCount(dataList.size());
            history.setImportIds(importedIds.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
            history.setCreateTime(LocalDateTime.now());
            importHistoryService.save(history);
            
            return Result.success();
        } catch (Exception e) {
            return Result.error("导入失败: " + e.getMessage());
        }
    }

    @GetMapping("/import/history")
    public Result<?> getImportHistory() {
        LambdaQueryWrapper<TrainImportHistory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TrainImportHistory::getTrainType, "external");
        wrapper.orderByDesc(TrainImportHistory::getCreateTime);
        wrapper.last("LIMIT 20");
        return Result.success(importHistoryService.list(wrapper));
    }

    @PostMapping("/import/undo/{id}")
    public Result<?> undoImport(@PathVariable Long id) {
        try {
            TrainImportHistory history = importHistoryService.getById(id);
            if (history == null) {
                return Result.error("导入记录不存在");
            }
            String[] ids = history.getImportIds().split(",");
            List<Long> idList = Arrays.stream(ids)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .collect(java.util.stream.Collectors.toList());
            externalTrainService.removeByIds(idList);
            importHistoryService.removeById(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error("撤销失败: " + e.getMessage());
        }
    }

    private String getCellValue(XSSFRow row, int index) {
        XSSFCell cell = row.getCell(index);
        if (cell == null) return null;
        cell.setCellType(CellType.STRING);
        return cell.getStringCellValue();
    }

    private Integer getIntValue(XSSFRow row, int index) {
        XSSFCell cell = row.getCell(index);
        if (cell == null) return null;
        try {
            return (int) cell.getNumericCellValue();
        } catch (Exception e) {
            return null;
        }
    }

    private Double getDoubleValue(XSSFRow row, int index) {
        XSSFCell cell = row.getCell(index);
        if (cell == null) return null;
        try {
            return cell.getNumericCellValue();
        } catch (Exception e) {
            return null;
        }
    }
}
