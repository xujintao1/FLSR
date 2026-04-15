package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.AdminCertificate;
import com.hr.entity.CertificateImportHistory;
import com.hr.service.CertificateService;
import com.hr.service.CertificateImportHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.stream.Collectors;
import java.time.LocalDateTime;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/certificate")
public class CertificateController {

    @Autowired
    private CertificateService certificateService;

    @Autowired
    private CertificateImportHistoryService importHistoryService;

    @GetMapping("/page")
    public Result<?> getPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String companyName,
            @RequestParam(required = false) String creditCode) {
        return Result.success(certificateService.getPage(new Page<>(current, size), companyName, creditCode));
    }

    @GetMapping("/{id}")
    public Result<AdminCertificate> getById(@PathVariable Long id) {
        return Result.success(certificateService.getById(id));
    }

    @PostMapping
    public Result<?> create(@RequestBody AdminCertificate certificate) {
        return certificateService.save(certificate) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping
    public Result<?> update(@RequestBody AdminCertificate certificate) {
        return certificateService.updateById(certificate) ? Result.success() : Result.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        return certificateService.removeById(id) ? Result.success() : Result.error("删除失败");
    }

    @DeleteMapping("/batch")
    public Result<?> batchDelete(@RequestBody List<Long> ids) {
        return certificateService.removeByIds(ids) ? Result.success() : Result.error("批量删除失败");
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=certificate_template.xlsx");
            
            org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet("证照管理");
            
            String[] headers = {"公司名称*", "注册地址", "是否法人单位(1是/0否)", "法定代表人", "注册资本", 
                "经营期限", "成立时间(yyyy-MM-dd)", "营业执照日期(yyyy-MM-dd)", "统一社会信用代码*", 
                "经营范围", "股东出资(格式:姓名,金额,比例;姓名,金额,比例)", "董事", "监事", "经理", "负责人", "备注"};
            org.apache.poi.xssf.usermodel.XSSFRow headerRow = sheet.createRow(0);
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
    public void exportExcel(HttpServletResponse response,
                            @RequestParam(required = false) String companyName,
                            @RequestParam(required = false) String creditCode) {
        try {
            List<AdminCertificate> list = certificateService.getList(companyName, creditCode);
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=certificate.xlsx");
            
            org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet("证照管理");
            
            String[] headers = {"公司名称", "注册地址", "是否法人单位", "法定代表人", "注册资本", 
                "经营期限", "成立时间", "营业执照日期", "统一社会信用代码", 
                "经营范围", "股东出资情况", "董事", "监事", "经理", "负责人", "备注"};
            org.apache.poi.xssf.usermodel.XSSFRow headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }
            
            int rowNum = 1;
            for (AdminCertificate cert : list) {
                org.apache.poi.xssf.usermodel.XSSFRow row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(cert.getCompanyName() != null ? cert.getCompanyName() : "");
                row.createCell(1).setCellValue(cert.getRegisteredAddress() != null ? cert.getRegisteredAddress() : "");
                row.createCell(2).setCellValue(cert.getIsLegalEntity() != null ? (cert.getIsLegalEntity() == 1 ? "是" : "否") : "");
                row.createCell(3).setCellValue(cert.getLegalRepresentative() != null ? cert.getLegalRepresentative() : "");
                row.createCell(4).setCellValue(cert.getRegisteredCapital() != null ? cert.getRegisteredCapital() : "");
                row.createCell(5).setCellValue(cert.getBusinessPeriod() != null ? cert.getBusinessPeriod() : "");
                row.createCell(6).setCellValue(cert.getEstablishDate() != null ? cert.getEstablishDate().toString() : "");
                row.createCell(7).setCellValue(cert.getLicenseDate() != null ? cert.getLicenseDate().toString() : "");
                row.createCell(8).setCellValue(cert.getCreditCode() != null ? cert.getCreditCode() : "");
                row.createCell(9).setCellValue(cert.getBusinessScope() != null ? cert.getBusinessScope() : "");
                row.createCell(10).setCellValue(cert.getShareholders() != null ? parseShareholdersToText(cert.getShareholders()) : "");
                row.createCell(11).setCellValue(cert.getDirectors() != null ? cert.getDirectors() : "");
                row.createCell(12).setCellValue(cert.getSupervisors() != null ? cert.getSupervisors() : "");
                row.createCell(13).setCellValue(cert.getManagers() != null ? cert.getManagers() : "");
                row.createCell(14).setCellValue(cert.getResponsiblePerson() != null ? cert.getResponsiblePerson() : "");
                row.createCell(15).setCellValue(cert.getRemark() != null ? cert.getRemark() : "");
            }
            
            workbook.write(response.getOutputStream());
            workbook.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @PostMapping("/import/validate")
    public Result<?> validateImport(@RequestParam("file") MultipartFile file) {
        try {
            org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook(file.getInputStream());
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.getSheetAt(0);
            
            List<String> errors = new ArrayList<>();
            List<Map<String, Object>> dataList = new ArrayList<>();
            
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                org.apache.poi.xssf.usermodel.XSSFRow row = sheet.getRow(i);
                if (row == null) continue;
                
                String companyName = getCellValue(row, 0);
                String creditCode = getCellValue(row, 8);
                
                if (companyName == null || companyName.trim().isEmpty()) {
                    errors.add("第" + (i + 1) + "行：公司名称不能为空");
                }
                if (creditCode == null || creditCode.trim().isEmpty()) {
                    errors.add("第" + (i + 1) + "行：统一社会信用代码不能为空");
                }
                
                Map<String, Object> data = new HashMap<>();
                data.put("row", i + 1);
                data.put("companyName", companyName);
                data.put("registeredAddress", getCellValue(row, 1));
                data.put("isLegalEntity", getIntValue(row, 2));
                data.put("legalRepresentative", getCellValue(row, 3));
                data.put("registeredCapital", getCellValue(row, 4));
                data.put("businessPeriod", getCellValue(row, 5));
                data.put("establishDate", getCellValue(row, 6));
                data.put("licenseDate", getCellValue(row, 7));
                data.put("creditCode", creditCode);
                data.put("businessScope", getCellValue(row, 9));
                data.put("shareholders", parseTextToShareholdersJson(getCellValue(row, 10)));
                data.put("directors", getCellValue(row, 11));
                data.put("supervisors", getCellValue(row, 12));
                data.put("managers", getCellValue(row, 13));
                data.put("responsiblePerson", getCellValue(row, 14));
                data.put("remark", getCellValue(row, 15));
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
    public Result<?> importExcel(@RequestBody Map<String, Object> params) {
        try {
            String fileName = (String) params.get("fileName");
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> dataList = (List<Map<String, Object>>) params.get("data");
            
            String batchNo = "CERT" + System.currentTimeMillis();
            List<Long> importedIds = new ArrayList<>();
            
            for (Map<String, Object> data : dataList) {
                AdminCertificate cert = new AdminCertificate();
                cert.setCompanyName((String) data.get("companyName"));
                cert.setRegisteredAddress((String) data.get("registeredAddress"));
                cert.setIsLegalEntity(data.get("isLegalEntity") != null ? ((Number) data.get("isLegalEntity")).intValue() : 0);
                cert.setLegalRepresentative((String) data.get("legalRepresentative"));
                cert.setRegisteredCapital((String) data.get("registeredCapital"));
                cert.setBusinessPeriod((String) data.get("businessPeriod"));
                String establishDateStr = (String) data.get("establishDate");
                if (establishDateStr != null && !establishDateStr.isEmpty()) {
                    try {
                        cert.setEstablishDate(LocalDate.parse(establishDateStr));
                    } catch (Exception e) {}
                }
                String licenseDateStr = (String) data.get("licenseDate");
                if (licenseDateStr != null && !licenseDateStr.isEmpty()) {
                    try {
                        cert.setLicenseDate(LocalDate.parse(licenseDateStr));
                    } catch (Exception e) {}
                }
                cert.setCreditCode((String) data.get("creditCode"));
                cert.setBusinessScope((String) data.get("businessScope"));
                cert.setShareholders((String) data.get("shareholders"));
                cert.setDirectors((String) data.get("directors"));
                cert.setSupervisors((String) data.get("supervisors"));
                cert.setManagers((String) data.get("managers"));
                cert.setResponsiblePerson((String) data.get("responsiblePerson"));
                cert.setRemark((String) data.get("remark"));
                
                certificateService.save(cert);
                importedIds.add(cert.getId());
            }
            
            CertificateImportHistory history = new CertificateImportHistory();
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
        LambdaQueryWrapper<CertificateImportHistory> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(CertificateImportHistory::getCreateTime);
        wrapper.last("LIMIT 20");
        return Result.success(importHistoryService.list(wrapper));
    }

    @PostMapping("/import/undo/{id}")
    public Result<?> undoImport(@PathVariable Long id) {
        try {
            CertificateImportHistory history = importHistoryService.getById(id);
            if (history == null) {
                return Result.error("导入记录不存在");
            }
            String[] ids = history.getImportIds().split(",");
            List<Long> idList = Arrays.stream(ids)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .collect(Collectors.toList());
            certificateService.removeByIds(idList);
            importHistoryService.removeById(id);
            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("撤销失败: " + e.getMessage());
        }
    }

    private String getCellValue(org.apache.poi.xssf.usermodel.XSSFRow row, int index) {
        org.apache.poi.xssf.usermodel.XSSFCell cell = row.getCell(index);
        if (cell == null) return "";
        if (cell.getCellType() == org.apache.poi.ss.usermodel.CellType.NUMERIC) {
            return String.valueOf((long) cell.getNumericCellValue());
        }
        return cell.getStringCellValue();
    }

    private Integer getIntValue(org.apache.poi.xssf.usermodel.XSSFRow row, int index) {
        org.apache.poi.xssf.usermodel.XSSFCell cell = row.getCell(index);
        if (cell == null) return 0;
        if (cell.getCellType() == org.apache.poi.ss.usermodel.CellType.NUMERIC) {
            return (int) cell.getNumericCellValue();
        }
        try {
            String val = cell.getStringCellValue();
            if ("是".equals(val) || "1".equals(val)) return 1;
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private String parseShareholdersToText(String json) {
        if (json == null || json.isEmpty()) return "";
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            List<Map<String, String>> list = mapper.readValue(json, new com.fasterxml.jackson.core.type.TypeReference<List<Map<String, String>>>() {});
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < list.size(); i++) {
                Map<String, String> item = list.get(i);
                if (i > 0) sb.append(";");
                sb.append(item.getOrDefault("name", "")).append(",")
                  .append(item.getOrDefault("investment", "")).append(",")
                  .append(item.getOrDefault("ratio", ""));
            }
            return sb.toString();
        } catch (Exception e) {
            return json;
        }
    }

    private String parseTextToShareholdersJson(String text) {
        if (text == null || text.isEmpty()) return "[]";
        try {
            List<Map<String, String>> list = new ArrayList<>();
            String[] items = text.split(";");
            for (String item : items) {
                String[] parts = item.split(",");
                if (parts.length >= 1 && !parts[0].trim().isEmpty()) {
                    Map<String, String> map = new HashMap<>();
                    map.put("name", parts[0].trim());
                    map.put("investment", parts.length > 1 ? parts[1].trim() : "");
                    map.put("ratio", parts.length > 2 ? parts[2].trim() : "");
                    list.add(map);
                }
            }
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            return mapper.writeValueAsString(list);
        } catch (Exception e) {
            return "[]";
        }
    }
}
