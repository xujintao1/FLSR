package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.AdminWarehouseItem;
import com.hr.entity.WarehouseImportHistory;
import com.hr.service.WarehouseService;
import com.hr.service.WarehouseImportHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/warehouse")
public class WarehouseController {

    @Autowired
    private WarehouseService warehouseService;

    @Autowired
    private WarehouseImportHistoryService importHistoryService;

    @GetMapping("/page")
    public Result<?> getPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status) {
        LambdaQueryWrapper<AdminWarehouseItem> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(productName)) {
            wrapper.like(AdminWarehouseItem::getProductName, productName);
        }
        if (StringUtils.hasText(category)) {
            wrapper.eq(AdminWarehouseItem::getCategory, category);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(AdminWarehouseItem::getStatus, status);
        }
        wrapper.orderByDesc(AdminWarehouseItem::getCreateTime);
        return Result.success(warehouseService.page(new Page<>(current, size), wrapper));
    }

    @GetMapping("/{id}")
    public Result<AdminWarehouseItem> getById(@PathVariable Long id) {
        return Result.success(warehouseService.getById(id));
    }

    @PostMapping
    public Result<?> create(@RequestBody AdminWarehouseItem item) {
        if (item.getStatus() == null || item.getStatus().isEmpty()) {
            item.setStatus("使用中");
        }
        return warehouseService.save(item) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping
    public Result<?> update(@RequestBody AdminWarehouseItem item) {
        return warehouseService.updateById(item) ? Result.success() : Result.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        return warehouseService.removeById(id) ? Result.success() : Result.error("删除失败");
    }

    @DeleteMapping("/batch")
    public Result<?> batchDelete(@RequestBody java.util.List<Long> ids) {
        return warehouseService.removeByIds(ids) ? Result.success() : Result.error("批量删除失败");
    }

    @PostMapping("/inbound")
    public Result<?> inbound(@RequestBody java.util.Map<String, Object> params) {
        Long id = Long.valueOf(params.get("id").toString());
        Integer quantity = Integer.valueOf(params.get("quantity").toString());
        AdminWarehouseItem item = warehouseService.getById(id);
        if (item != null) {
            item.setStock((item.getStock() != null ? item.getStock() : 0) + quantity);
            item.setStatus("使用中");
            // 重新计算金额
            if (item.getPrice() != null) {
                item.setAmount(item.getPrice().multiply(new java.math.BigDecimal(item.getStock())));
            }
            warehouseService.updateById(item);
        }
        return Result.success();
    }

    @PostMapping("/outbound")
    public Result<?> outbound(@RequestBody java.util.Map<String, Object> params) {
        Long id = Long.valueOf(params.get("id").toString());
        Integer quantity = Integer.valueOf(params.get("quantity").toString());
        AdminWarehouseItem item = warehouseService.getById(id);
        if (item != null) {
            item.setStock(Math.max(0, (item.getStock() != null ? item.getStock() : 0) - quantity));
            item.setStatus("使用中");
            // 重新计算金额
            if (item.getPrice() != null) {
                item.setAmount(item.getPrice().multiply(new java.math.BigDecimal(item.getStock())));
            }
            warehouseService.updateById(item);
        }
        return Result.success();
    }

    @PostMapping("/transfer")
    public Result<?> transfer(@RequestBody java.util.Map<String, Object> params) {
        Long id = Long.valueOf(params.get("id").toString());
        String targetCategory = (String) params.get("targetCategory");
        AdminWarehouseItem item = warehouseService.getById(id);
        if (item != null) {
            item.setCategory(targetCategory);
            item.setStatus("使用中");
            warehouseService.updateById(item);
        }
        return Result.success();
    }

    @PostMapping("/scrap")
    public Result<?> scrap(@RequestBody java.util.Map<String, Object> params) {
        Long id = Long.valueOf(params.get("id").toString());
        AdminWarehouseItem item = warehouseService.getById(id);
        if (item != null) {
            item.setStatus("已报废");
            warehouseService.updateById(item);
        }
        return Result.success();
    }

    @PostMapping("/restore")
    public Result<?> restore(@RequestBody java.util.Map<String, Object> params) {
        Long id = Long.valueOf(params.get("id").toString());
        AdminWarehouseItem item = warehouseService.getById(id);
        if (item != null) {
            item.setStatus("使用中");
            warehouseService.updateById(item);
        }
        return Result.success();
    }

    @GetMapping("/template")
    public void downloadTemplate(javax.servlet.http.HttpServletResponse response) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=warehouse_template.xlsx");
            
            org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet("仓库产品");
            
            String[] headers = {"状态", "产品名称*", "库存数量", "产品编号", "产品规格", "产品分类", "单位", "单价", "金额", "备注"};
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
    public void exportExcel(javax.servlet.http.HttpServletResponse response,
                            @RequestParam(required = false) String productName,
                            @RequestParam(required = false) String category,
                            @RequestParam(required = false) String status) {
        try {
            LambdaQueryWrapper<AdminWarehouseItem> wrapper = new LambdaQueryWrapper<>();
            if (StringUtils.hasText(productName)) {
                wrapper.like(AdminWarehouseItem::getProductName, productName);
            }
            if (StringUtils.hasText(category)) {
                wrapper.eq(AdminWarehouseItem::getCategory, category);
            }
            if (StringUtils.hasText(status)) {
                wrapper.eq(AdminWarehouseItem::getStatus, status);
            }
            wrapper.orderByDesc(AdminWarehouseItem::getCreateTime);
            java.util.List<AdminWarehouseItem> list = warehouseService.list(wrapper);
            
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=warehouse.xlsx");
            
            org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet("仓库产品");
            
            String[] headers = {"状态", "产品名称", "库存数量", "产品编号", "产品规格", "产品分类", "单位", "单价", "金额", "备注"};
            org.apache.poi.xssf.usermodel.XSSFRow headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }
            
            int rowNum = 1;
            for (AdminWarehouseItem item : list) {
                org.apache.poi.xssf.usermodel.XSSFRow row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(item.getStatus() != null ? item.getStatus() : "使用中");
                row.createCell(1).setCellValue(item.getProductName() != null ? item.getProductName() : "");
                row.createCell(2).setCellValue(item.getStock() != null ? item.getStock() : 0);
                row.createCell(3).setCellValue(item.getProductCode() != null ? item.getProductCode() : "");
                row.createCell(4).setCellValue(item.getProductSpec() != null ? item.getProductSpec() : "");
                row.createCell(5).setCellValue(item.getCategory() != null ? item.getCategory() : "");
                row.createCell(6).setCellValue(item.getUnit() != null ? item.getUnit() : "");
                row.createCell(7).setCellValue(item.getPrice() != null ? item.getPrice().doubleValue() : 0);
                row.createCell(8).setCellValue(item.getAmount() != null ? item.getAmount().doubleValue() : 0);
                row.createCell(9).setCellValue(item.getRemark() != null ? item.getRemark() : "");
            }
            
            workbook.write(response.getOutputStream());
            workbook.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @PostMapping("/import/validate")
    public Result<?> validateImport(@RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        try {
            org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook(file.getInputStream());
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.getSheetAt(0);
            
            java.util.List<String> errors = new java.util.ArrayList<>();
            java.util.List<java.util.Map<String, Object>> dataList = new java.util.ArrayList<>();
            
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                org.apache.poi.xssf.usermodel.XSSFRow row = sheet.getRow(i);
                if (row == null) continue;
                
                String productName = getCellStringValue(row, 1);
                
                if (productName == null || productName.trim().isEmpty()) {
                    errors.add("第" + (i + 1) + "行：产品名称不能为空");
                }
                
                java.util.Map<String, Object> data = new java.util.HashMap<>();
                data.put("row", i + 1);
                data.put("status", getCellStringValue(row, 0));
                data.put("productName", productName);
                data.put("stock", getCellIntValue(row, 2));
                data.put("productCode", getCellStringValue(row, 3));
                data.put("productSpec", getCellStringValue(row, 4));
                data.put("category", getCellStringValue(row, 5));
                data.put("unit", getCellStringValue(row, 6));
                data.put("price", getCellDoubleValue(row, 7));
                data.put("amount", getCellDoubleValue(row, 8));
                data.put("remark", getCellStringValue(row, 9));
                dataList.add(data);
            }
            workbook.close();
            
            java.util.Map<String, Object> result = new java.util.HashMap<>();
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
    public Result<?> importExcel(@RequestBody java.util.Map<String, Object> params) {
        try {
            String fileName = (String) params.get("fileName");
            @SuppressWarnings("unchecked")
            java.util.List<java.util.Map<String, Object>> dataList = (java.util.List<java.util.Map<String, Object>>) params.get("data");
            
            String batchNo = "IMP" + System.currentTimeMillis();
            java.util.List<Long> importedIds = new java.util.ArrayList<>();
            
            for (java.util.Map<String, Object> data : dataList) {
                AdminWarehouseItem item = new AdminWarehouseItem();
                String status = (String) data.get("status");
                item.setStatus(status != null && !status.isEmpty() ? status : "使用中");
                item.setProductName((String) data.get("productName"));
                item.setStock(data.get("stock") != null ? ((Number) data.get("stock")).intValue() : 0);
                item.setProductCode((String) data.get("productCode"));
                item.setProductSpec((String) data.get("productSpec"));
                item.setCategory((String) data.get("category"));
                item.setUnit((String) data.get("unit"));
                item.setPrice(data.get("price") != null ? new java.math.BigDecimal(data.get("price").toString()) : null);
                item.setAmount(data.get("amount") != null ? new java.math.BigDecimal(data.get("amount").toString()) : null);
                item.setRemark((String) data.get("remark"));
                
                warehouseService.save(item);
                importedIds.add(item.getId());
            }
            
            // 保存导入历史
            WarehouseImportHistory history = new WarehouseImportHistory();
            history.setBatchNo(batchNo);
            history.setFileName(fileName);
            history.setImportCount(dataList.size());
            history.setImportIds(importedIds.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
            history.setCreateTime(java.time.LocalDateTime.now());
            importHistoryService.save(history);
            
            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("导入失败: " + e.getMessage());
        }
    }

    @GetMapping("/import/history")
    public Result<?> getImportHistory() {
        LambdaQueryWrapper<WarehouseImportHistory> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(WarehouseImportHistory::getCreateTime);
        wrapper.last("LIMIT 20");
        return Result.success(importHistoryService.list(wrapper));
    }

    @PostMapping("/import/undo/{id}")
    public Result<?> undoImport(@PathVariable Long id) {
        try {
            WarehouseImportHistory history = importHistoryService.getById(id);
            if (history == null) {
                return Result.error("导入记录不存在");
            }
            String[] ids = history.getImportIds().split(",");
            java.util.List<Long> idList = java.util.Arrays.stream(ids)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .collect(java.util.stream.Collectors.toList());
            warehouseService.removeByIds(idList);
            importHistoryService.removeById(id);
            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("撤销失败: " + e.getMessage());
        }
    }

    private String getCellStringValue(org.apache.poi.xssf.usermodel.XSSFRow row, int index) {
        org.apache.poi.xssf.usermodel.XSSFCell cell = row.getCell(index);
        if (cell == null) return "";
        if (cell.getCellType() == org.apache.poi.ss.usermodel.CellType.NUMERIC) {
            return String.valueOf((int) cell.getNumericCellValue());
        }
        return cell.getStringCellValue();
    }

    private Integer getCellIntValue(org.apache.poi.xssf.usermodel.XSSFRow row, int index) {
        org.apache.poi.xssf.usermodel.XSSFCell cell = row.getCell(index);
        if (cell == null) return 0;
        if (cell.getCellType() == org.apache.poi.ss.usermodel.CellType.NUMERIC) {
            return (int) cell.getNumericCellValue();
        }
        try {
            return Integer.parseInt(cell.getStringCellValue());
        } catch (Exception e) {
            return 0;
        }
    }

    private Double getCellDoubleValue(org.apache.poi.xssf.usermodel.XSSFRow row, int index) {
        org.apache.poi.xssf.usermodel.XSSFCell cell = row.getCell(index);
        if (cell == null) return 0.0;
        if (cell.getCellType() == org.apache.poi.ss.usermodel.CellType.NUMERIC) {
            return cell.getNumericCellValue();
        }
        try {
            return Double.parseDouble(cell.getStringCellValue());
        } catch (Exception e) {
            return 0.0;
        }
    }
}
