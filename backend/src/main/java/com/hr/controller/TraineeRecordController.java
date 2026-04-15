package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.TraineeRecord;
import com.hr.service.TraineeRecordService;
import com.hr.entity.TrainImportHistory;
import com.hr.service.TrainImportHistoryService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/train/trainee")
public class TraineeRecordController {

    @Autowired
    private TraineeRecordService traineeRecordService;
    
    @Autowired
    private TrainImportHistoryService importHistoryService;

    @GetMapping("/page")
    public Result<?> page(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String traineeName,
            @RequestParam(required = false) String mentorName) {
        LambdaQueryWrapper<TraineeRecord> wrapper = new LambdaQueryWrapper<>();
        if (traineeName != null && !traineeName.isEmpty()) {
            wrapper.like(TraineeRecord::getTraineeName, traineeName);
        }
        if (mentorName != null && !mentorName.isEmpty()) {
            wrapper.like(TraineeRecord::getMentorName, mentorName);
        }
        wrapper.orderByDesc(TraineeRecord::getCreateTime);
        Page<TraineeRecord> page = traineeRecordService.page(new Page<>(current, size), wrapper);
        return Result.success(page);
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        return Result.success(traineeRecordService.getById(id));
    }

    @PostMapping
    public Result<?> save(@RequestBody TraineeRecord entity) {
        entity.setCreateTime(LocalDateTime.now());
        traineeRecordService.save(entity);
        return Result.success();
    }

    @PutMapping
    public Result<?> update(@RequestBody TraineeRecord entity) {
        traineeRecordService.updateById(entity);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        traineeRecordService.removeById(id);
        return Result.success();
    }

    @DeleteMapping("/batch")
    public Result<?> batchDelete(@RequestBody List<Long> ids) {
        traineeRecordService.removeByIds(ids);
        return Result.success();
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=trainee_template.xlsx");
            
            XSSFWorkbook workbook = new XSSFWorkbook();
            XSSFSheet sheet = workbook.createSheet("管培生");
            
            String[] headers = {"沟通月份(yyyy-MM)", "管培生姓名*", "导师姓名", "备注"};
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
            @RequestParam(required = false) String traineeName,
            @RequestParam(required = false) String mentorName,
            HttpServletResponse response) throws IOException {
        LambdaQueryWrapper<TraineeRecord> wrapper = new LambdaQueryWrapper<>();
        if (traineeName != null && !traineeName.isEmpty()) {
            wrapper.like(TraineeRecord::getTraineeName, traineeName);
        }
        if (mentorName != null && !mentorName.isEmpty()) {
            wrapper.like(TraineeRecord::getMentorName, mentorName);
        }
        wrapper.orderByDesc(TraineeRecord::getCreateTime);
        List<TraineeRecord> list = traineeRecordService.list(wrapper);
        
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("管培生");
        
        String[] headers = {"沟通月份", "管培生姓名", "导师姓名", "备注"};
        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
        }
        
        int rowNum = 1;
        for (TraineeRecord item : list) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(item.getCommMonth() != null ? item.getCommMonth() : "");
            row.createCell(1).setCellValue(item.getTraineeName() != null ? item.getTraineeName() : "");
            row.createCell(2).setCellValue(item.getMentorName() != null ? item.getMentorName() : "");
            row.createCell(3).setCellValue(item.getRemark() != null ? item.getRemark() : "");
        }
        
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode("管培生.xlsx", "UTF-8"));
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
                
                String traineeName = getCellValue(row, 1);
                if (traineeName == null || traineeName.trim().isEmpty()) {
                    errors.add("第" + (i + 1) + "行：管培生姓名不能为空");
                }
                
                Map<String, Object> data = new HashMap<>();
                data.put("row", i + 1);
                data.put("commMonth", getCellValue(row, 0));
                data.put("traineeName", traineeName);
                data.put("mentorName", getCellValue(row, 2));
                data.put("remark", getCellValue(row, 3));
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
            
            String batchNo = "TRN" + System.currentTimeMillis();
            List<Long> importedIds = new ArrayList<>();
            
            for (Map<String, Object> data : dataList) {
                TraineeRecord item = new TraineeRecord();
                item.setCommMonth((String) data.get("commMonth"));
                item.setTraineeName((String) data.get("traineeName"));
                item.setMentorName((String) data.get("mentorName"));
                item.setRemark((String) data.get("remark"));
                item.setCreateTime(LocalDateTime.now());
                traineeRecordService.save(item);
                importedIds.add(item.getId());
            }
            
            TrainImportHistory history = new TrainImportHistory();
            history.setTrainType("trainee");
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
        wrapper.eq(TrainImportHistory::getTrainType, "trainee");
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
            traineeRecordService.removeByIds(idList);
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
}
