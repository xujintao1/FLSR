package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.AdminArchive;
import com.hr.entity.ArchiveImportHistory;
import com.hr.service.ArchiveService;
import com.hr.service.ArchiveImportHistoryService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/archive")
public class ArchiveController {

    @Autowired
    private ArchiveService archiveService;

    @Autowired
    private ArchiveImportHistoryService importHistoryService;

    @GetMapping("/page")
    public Result<?> getPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String archiveNo,
            @RequestParam(required = false) String archiveName,
            @RequestParam(required = false) String archiveType,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String keeper,
            @RequestParam(required = false) String status) {
        Page<AdminArchive> page = archiveService.getPage(current, size, archiveNo, archiveName, archiveType, department, keeper, status);
        return Result.success(page);
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        return Result.success(archiveService.getById(id));
    }

    @PostMapping
    public Result<?> save(@RequestBody AdminArchive archive) {
        archive.setStatus("正常");
        archiveService.save(archive);
        return Result.success();
    }

    @PutMapping
    public Result<?> update(@RequestBody AdminArchive archive) {
        archiveService.updateById(archive);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        archiveService.removeById(id);
        return Result.success();
    }

    @DeleteMapping("/batch")
    public Result<?> batchDelete(@RequestBody List<Long> ids) {
        return archiveService.removeByIds(ids) ? Result.success() : Result.error("批量删除失败");
    }

    @PostMapping("/borrow")
    public Result<?> borrow(@RequestBody java.util.Map<String, Object> params) {
        Long id = Long.valueOf(params.get("id").toString());
        String borrower = (String) params.get("borrower");
        AdminArchive archive = archiveService.getById(id);
        if (archive != null) {
            archive.setStatus("借出");
            archive.setKeeper(borrower);
            archiveService.updateById(archive);
        }
        return Result.success();
    }

    @PostMapping("/return")
    public Result<?> returnArchive(@RequestBody java.util.Map<String, Object> params) {
        Long id = Long.valueOf(params.get("id").toString());
        AdminArchive archive = archiveService.getById(id);
        if (archive != null) {
            archive.setStatus("正常");
            archiveService.updateById(archive);
        }
        return Result.success();
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=archive_template.xlsx");
            
            XSSFWorkbook workbook = new XSSFWorkbook();
            XSSFSheet sheet = workbook.createSheet("档案管理");
            
            String[] headers = {"档案类别", "档案名称", "档案编号(卷号)", "密级", "序号", "编号*", "题名*", "责任者", "日期(yyyy-MM-dd)", "页数", "备注"};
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
            @RequestParam(required = false) String archiveNo,
            @RequestParam(required = false) String archiveName,
            @RequestParam(required = false) String archiveType,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String keeper,
            @RequestParam(required = false) String status,
            HttpServletResponse response) throws IOException {
        List<AdminArchive> list = archiveService.getList(archiveNo, archiveName, archiveType, department, keeper, status);
        
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("档案列表");
        
        String[] headers = {"档案类别", "档案名称", "档案编号", "密级", "序号", "编号", "题名", "责任者", "日期", "页数", "备注"};
        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
        }
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        int rowNum = 1;
        for (AdminArchive archive : list) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(archive.getArchiveType() != null ? archive.getArchiveType() : "");
            row.createCell(1).setCellValue(archive.getArchiveName() != null ? archive.getArchiveName() : "");
            row.createCell(2).setCellValue(archive.getVolumeNo() != null ? archive.getVolumeNo() : "");
            row.createCell(3).setCellValue(archive.getSecurityLevel() != null ? archive.getSecurityLevel() : "");
            row.createCell(4).setCellValue(archive.getSerialNo() != null ? archive.getSerialNo() : "");
            row.createCell(5).setCellValue(archive.getArchiveNo() != null ? archive.getArchiveNo() : "");
            row.createCell(6).setCellValue(archive.getTitle() != null ? archive.getTitle() : "");
            row.createCell(7).setCellValue(archive.getResponsible() != null ? archive.getResponsible() : "");
            row.createCell(8).setCellValue(archive.getArchiveDate() != null ? archive.getArchiveDate().format(formatter) : "");
            row.createCell(9).setCellValue(archive.getPageCount() != null ? archive.getPageCount() : 0);
            row.createCell(10).setCellValue(archive.getRemark() != null ? archive.getRemark() : "");
        }
        
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
        
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode("档案列表.xlsx", "UTF-8"));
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
                
                String archiveNo = getXSSFCellValue(row, 5);
                String title = getXSSFCellValue(row, 6);
                
                if (archiveNo == null || archiveNo.trim().isEmpty()) {
                    errors.add("第" + (i + 1) + "行：编号不能为空");
                }
                if (title == null || title.trim().isEmpty()) {
                    errors.add("第" + (i + 1) + "行：题名不能为空");
                }
                
                Map<String, Object> data = new HashMap<>();
                data.put("row", i + 1);
                data.put("archiveType", getXSSFCellValue(row, 0));
                data.put("archiveName", getXSSFCellValue(row, 1));
                data.put("volumeNo", getXSSFCellValue(row, 2));
                data.put("securityLevel", getXSSFCellValue(row, 3));
                data.put("serialNo", getXSSFCellValue(row, 4));
                data.put("archiveNo", archiveNo);
                data.put("title", title);
                data.put("responsible", getXSSFCellValue(row, 7));
                data.put("archiveDate", getXSSFCellValue(row, 8));
                data.put("pageCount", getIntValue(row, 9));
                data.put("remark", getXSSFCellValue(row, 10));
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
            e.printStackTrace();
            return Result.error("校验失败: " + e.getMessage());
        }
    }

    @PostMapping("/import")
    public Result<?> importData(@RequestBody Map<String, Object> params) {
        try {
            String fileName = (String) params.get("fileName");
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> dataList = (List<Map<String, Object>>) params.get("data");
            
            String batchNo = "ARCH" + System.currentTimeMillis();
            List<Long> importedIds = new ArrayList<>();
            
            for (Map<String, Object> data : dataList) {
                AdminArchive archive = new AdminArchive();
                archive.setArchiveType((String) data.get("archiveType"));
                archive.setArchiveName((String) data.get("archiveName"));
                archive.setVolumeNo((String) data.get("volumeNo"));
                archive.setSecurityLevel((String) data.get("securityLevel"));
                archive.setSerialNo((String) data.get("serialNo"));
                archive.setArchiveNo((String) data.get("archiveNo"));
                archive.setTitle((String) data.get("title"));
                archive.setResponsible((String) data.get("responsible"));
                String archiveDateStr = (String) data.get("archiveDate");
                if (archiveDateStr != null && !archiveDateStr.isEmpty()) {
                    try {
                        archive.setArchiveDate(LocalDateTime.parse(archiveDateStr + "T00:00:00"));
                    } catch (Exception e) {}
                }
                archive.setPageCount(data.get("pageCount") != null ? ((Number) data.get("pageCount")).intValue() : null);
                archive.setRemark((String) data.get("remark"));
                archive.setStatus("正常");
                
                archiveService.save(archive);
                importedIds.add(archive.getId());
            }
            
            ArchiveImportHistory history = new ArchiveImportHistory();
            history.setBatchNo(batchNo);
            history.setFileName(fileName);
            history.setImportCount(dataList.size());
            history.setImportIds(importedIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
            history.setCreateTime(LocalDateTime.now());
            importHistoryService.save(history);
            
            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("导入失败: " + e.getMessage());
        }
    }

    @GetMapping("/import/history")
    public Result<?> getImportHistory() {
        LambdaQueryWrapper<ArchiveImportHistory> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(ArchiveImportHistory::getCreateTime);
        wrapper.last("LIMIT 20");
        return Result.success(importHistoryService.list(wrapper));
    }

    @PostMapping("/import/undo/{id}")
    public Result<?> undoImport(@PathVariable Long id) {
        try {
            ArchiveImportHistory history = importHistoryService.getById(id);
            if (history == null) {
                return Result.error("导入记录不存在");
            }
            String[] ids = history.getImportIds().split(",");
            List<Long> idList = Arrays.stream(ids)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .collect(Collectors.toList());
            archiveService.removeByIds(idList);
            importHistoryService.removeById(id);
            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("撤销失败: " + e.getMessage());
        }
    }

    private String getXSSFCellValue(XSSFRow row, int index) {
        XSSFCell cell = row.getCell(index);
        if (cell == null) return "";
        if (cell.getCellType() == CellType.NUMERIC) {
            if (DateUtil.isCellDateFormatted(cell)) {
                return cell.getLocalDateTimeCellValue().toLocalDate().toString();
            }
            return String.valueOf((long) cell.getNumericCellValue());
        }
        return cell.getStringCellValue();
    }

    private Integer getIntValue(XSSFRow row, int index) {
        XSSFCell cell = row.getCell(index);
        if (cell == null) return null;
        if (cell.getCellType() == CellType.NUMERIC) {
            return (int) cell.getNumericCellValue();
        }
        try {
            String val = cell.getStringCellValue();
            if (val != null && !val.isEmpty()) {
                return Integer.parseInt(val);
            }
        } catch (Exception e) {}
        return null;
    }

    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getLocalDateTimeCellValue().toLocalDate().toString();
                }
                return String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            default:
                return "";
        }
    }
}
