package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.FixedAsset;
import com.hr.entity.AssetImportHistory;
import com.hr.service.FixedAssetService;
import com.hr.service.AssetImportHistoryService;
import com.hr.util.QrCodeUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/asset")
public class FixedAssetController {

    @Autowired
    private FixedAssetService fixedAssetService;

    @Autowired
    private AssetImportHistoryService importHistoryService;

    @GetMapping("/page")
    public Result<?> getPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String assetCategory,
            @RequestParam(required = false) String assetNo,
            @RequestParam(required = false) String assetName,
            @RequestParam(required = false) String useDept,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String userName) {
        Page<FixedAsset> page = fixedAssetService.getPage(current, size, assetCategory, assetNo, assetName, useDept, location, userName);
        return Result.success(page);
    }

    @GetMapping("/list")
    public Result<?> getList() {
        return Result.success(fixedAssetService.list());
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        return Result.success(fixedAssetService.getById(id));
    }

    @PostMapping("/inbound")
    public Result<?> inbound(@RequestBody java.util.Map<String, Object> params) {
        Long id = Long.valueOf(params.get("id").toString());
        Integer quantity = Integer.valueOf(params.get("quantity").toString());
        FixedAsset asset = fixedAssetService.getById(id);
        if (asset != null) {
            Integer currentQty = asset.getAssetQuantity() != null ? asset.getAssetQuantity() : 0;
            asset.setAssetQuantity(currentQty + quantity);
            asset.setStatus("已入库");
            fixedAssetService.updateById(asset);
            return Result.success();
        }
        return Result.error("资产不存在");
    }

    @GetMapping("/scan/{id}")
    public Result<?> scanById(@PathVariable Long id) {
        return Result.success(fixedAssetService.getById(id));
    }

    @PostMapping
    public Result<?> save(@RequestBody FixedAsset asset) {
        // 新增时状态为"已入库"
        asset.setStatus("已入库");
        fixedAssetService.save(asset);
        // 保存后生成二维码（只包含资产ID，扫码后查询最新信息）
        try {
            String qrCode = QrCodeUtil.generateWithLabel(asset.getId(), asset.getAssetNo(), asset.getAssetName());
            if (qrCode != null) {
                asset.setQrCode(qrCode);
                fixedAssetService.updateById(asset);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return Result.success();
    }

    @PutMapping
    public Result<?> update(@RequestBody FixedAsset asset) {
        // 更新时保持原有二维码不变
        fixedAssetService.updateById(asset);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        fixedAssetService.removeById(id);
        return Result.success();
    }

    @DeleteMapping("/batch")
    public Result<?> batchDelete(@RequestBody java.util.List<Long> ids) {
        return fixedAssetService.removeByIds(ids) ? Result.success() : Result.error("批量删除失败");
    }

    @PostMapping("/outbound")
    public Result<?> outbound(@RequestBody java.util.Map<String, Object> params) {
        java.util.List<Long> ids = ((java.util.List<?>) params.get("ids")).stream()
            .map(id -> Long.valueOf(id.toString())).collect(java.util.stream.Collectors.toList());
        String useDept = (String) params.get("useDept");
        String useLocation = (String) params.get("useLocation");
        String useUser = (String) params.get("useUser");
        for (Long id : ids) {
            FixedAsset asset = fixedAssetService.getById(id);
            if (asset != null) {
                asset.setUseDept(useDept);
                asset.setLocation(useLocation);
                asset.setUserName(useUser);
                asset.setStatus("使用中");
                fixedAssetService.updateById(asset);
            }
        }
        return Result.success();
    }

    @PostMapping("/transfer")
    public Result<?> transfer(@RequestBody java.util.Map<String, Object> params) {
        java.util.List<Long> ids = ((java.util.List<?>) params.get("ids")).stream()
            .map(id -> Long.valueOf(id.toString())).collect(java.util.stream.Collectors.toList());
        String targetDept = (String) params.get("targetDept");
        String targetLocation = (String) params.get("targetLocation");
        String targetUser = (String) params.get("targetUser");
        for (Long id : ids) {
            FixedAsset asset = fixedAssetService.getById(id);
            if (asset != null) {
                asset.setUseDept(targetDept);
                asset.setLocation(targetLocation);
                asset.setUserName(targetUser);
                asset.setStatus("使用中");
                fixedAssetService.updateById(asset);
            }
        }
        return Result.success();
    }

    @PostMapping("/scrap")
    public Result<?> scrap(@RequestBody java.util.Map<String, Object> params) {
        java.util.List<Long> ids = ((java.util.List<?>) params.get("ids")).stream()
            .map(id -> Long.valueOf(id.toString())).collect(java.util.stream.Collectors.toList());
        for (Long id : ids) {
            FixedAsset asset = fixedAssetService.getById(id);
            if (asset != null) {
                asset.setStatus("已报废");
                fixedAssetService.updateById(asset);
            }
        }
        return Result.success();
    }

    @PostMapping("/restore")
    public Result<?> restore(@RequestBody java.util.Map<String, Object> params) {
        java.util.List<Long> ids = ((java.util.List<?>) params.get("ids")).stream()
            .map(id -> Long.valueOf(id.toString())).collect(java.util.stream.Collectors.toList());
        for (Long id : ids) {
            FixedAsset asset = fixedAssetService.getById(id);
            if (asset != null) {
                asset.setStatus("已入库");
                fixedAssetService.updateById(asset);
            }
        }
        return Result.success();
    }

    @GetMapping("/template")
    public void downloadTemplate(javax.servlet.http.HttpServletResponse response) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=asset_template.xlsx");
            
            org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet("固定资产");
            
            String[] headers = {"状态", "资产类别", "资产编号*", "资产名称*", "资产型号", "单位", "资产数量", "实盘数量", "使用部门", "所在位置", "使用人", "备注"};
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
                            @RequestParam(required = false) String assetCategory,
                            @RequestParam(required = false) String assetNo,
                            @RequestParam(required = false) String assetName,
                            @RequestParam(required = false) String useDept,
                            @RequestParam(required = false) String location,
                            @RequestParam(required = false) String userName) {
        try {
            java.util.List<FixedAsset> list = fixedAssetService.getList(assetCategory, assetNo, assetName, useDept, location, userName);
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=asset.xlsx");
            
            org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet("固定资产");
            
            String[] headers = {"状态", "资产类别", "资产编号", "资产名称", "资产型号", "单位", "资产数量", "实盘数量", "使用部门", "所在位置", "使用人", "备注"};
            org.apache.poi.xssf.usermodel.XSSFRow headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }
            
            int rowNum = 1;
            for (FixedAsset asset : list) {
                org.apache.poi.xssf.usermodel.XSSFRow row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(asset.getStatus() != null ? asset.getStatus() : "已入库");
                row.createCell(1).setCellValue(asset.getAssetCategory() != null ? asset.getAssetCategory() : "");
                row.createCell(2).setCellValue(asset.getAssetNo() != null ? asset.getAssetNo() : "");
                row.createCell(3).setCellValue(asset.getAssetName() != null ? asset.getAssetName() : "");
                row.createCell(4).setCellValue(asset.getAssetModel() != null ? asset.getAssetModel() : "");
                row.createCell(5).setCellValue(asset.getUnit() != null ? asset.getUnit() : "");
                row.createCell(6).setCellValue(asset.getAssetQuantity() != null ? asset.getAssetQuantity() : 0);
                row.createCell(7).setCellValue(asset.getActualQuantity() != null ? asset.getActualQuantity() : 0);
                row.createCell(8).setCellValue(asset.getUseDept() != null ? asset.getUseDept() : "");
                row.createCell(9).setCellValue(asset.getLocation() != null ? asset.getLocation() : "");
                row.createCell(10).setCellValue(asset.getUserName() != null ? asset.getUserName() : "");
                row.createCell(11).setCellValue(asset.getRemark() != null ? asset.getRemark() : "");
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
                
                String status = getCellValue(row, 0);
                String assetNo = getCellValue(row, 2);
                String assetName = getCellValue(row, 3);
                
                if (assetNo == null || assetNo.trim().isEmpty()) {
                    errors.add("第" + (i + 1) + "行：资产编号不能为空");
                }
                if (assetName == null || assetName.trim().isEmpty()) {
                    errors.add("第" + (i + 1) + "行：资产名称不能为空");
                }
                
                java.util.Map<String, Object> data = new java.util.HashMap<>();
                data.put("row", i + 1);
                data.put("status", status != null && !status.isEmpty() ? status : "使用中");
                data.put("assetCategory", getCellValue(row, 1));
                data.put("assetNo", assetNo);
                data.put("assetName", assetName);
                data.put("assetModel", getCellValue(row, 4));
                data.put("unit", getCellValue(row, 5));
                data.put("assetQuantity", getIntValue(row, 6));
                data.put("actualQuantity", getIntValue(row, 7));
                data.put("useDept", getCellValue(row, 8));
                data.put("location", getCellValue(row, 9));
                data.put("userName", getCellValue(row, 10));
                data.put("remark", getCellValue(row, 11));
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
                FixedAsset asset = new FixedAsset();
                String status = (String) data.get("status");
                asset.setStatus(status != null && !status.isEmpty() ? status : "使用中");
                asset.setAssetCategory((String) data.get("assetCategory"));
                asset.setAssetNo((String) data.get("assetNo"));
                asset.setAssetName((String) data.get("assetName"));
                asset.setAssetModel((String) data.get("assetModel"));
                asset.setUnit((String) data.get("unit"));
                asset.setAssetQuantity(data.get("assetQuantity") != null ? ((Number) data.get("assetQuantity")).intValue() : 0);
                asset.setActualQuantity(data.get("actualQuantity") != null ? ((Number) data.get("actualQuantity")).intValue() : 0);
                asset.setUseDept((String) data.get("useDept"));
                asset.setLocation((String) data.get("location"));
                asset.setUserName((String) data.get("userName"));
                asset.setRemark((String) data.get("remark"));
                
                fixedAssetService.save(asset);
                importedIds.add(asset.getId());
                
                // 生成二维码
                String qrCode = QrCodeUtil.generateWithLabel(asset.getId(), asset.getAssetNo(), asset.getAssetName());
                if (qrCode != null) {
                    asset.setQrCode(qrCode);
                    fixedAssetService.updateById(asset);
                }
            }
            
            // 保存导入历史
            AssetImportHistory history = new AssetImportHistory();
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
        LambdaQueryWrapper<AssetImportHistory> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(AssetImportHistory::getCreateTime);
        wrapper.last("LIMIT 20");
        return Result.success(importHistoryService.list(wrapper));
    }

    @PostMapping("/import/undo/{id}")
    public Result<?> undoImport(@PathVariable Long id) {
        try {
            AssetImportHistory history = importHistoryService.getById(id);
            if (history == null) {
                return Result.error("导入记录不存在");
            }
            String[] ids = history.getImportIds().split(",");
            java.util.List<Long> idList = java.util.Arrays.stream(ids)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .collect(java.util.stream.Collectors.toList());
            fixedAssetService.removeByIds(idList);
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
            return String.valueOf((int) cell.getNumericCellValue());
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
            return Integer.parseInt(cell.getStringCellValue());
        } catch (Exception e) {
            return 0;
        }
    }

    @PostMapping("/export-qrcode")
    public void exportQrCode(@RequestBody java.util.Map<String, Object> params, 
                             javax.servlet.http.HttpServletResponse response) {
        try {
            java.util.List<Long> ids = ((java.util.List<?>) params.get("ids")).stream()
                .map(id -> Long.valueOf(id.toString())).collect(java.util.stream.Collectors.toList());
            
            response.setContentType("application/zip");
            response.setHeader("Content-Disposition", "attachment; filename=qrcode.zip");
            
            java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(response.getOutputStream());
            
            for (Long id : ids) {
                FixedAsset asset = fixedAssetService.getById(id);
                if (asset != null && asset.getQrCode() != null) {
                    String base64 = asset.getQrCode();
                    if (base64.contains(",")) {
                        base64 = base64.split(",")[1];
                    }
                    byte[] imageBytes = java.util.Base64.getDecoder().decode(base64);
                    String fileName = asset.getAssetNo() + "_" + asset.getAssetName() + ".png";
                    zos.putNextEntry(new java.util.zip.ZipEntry(fileName));
                    zos.write(imageBytes);
                    zos.closeEntry();
                }
            }
            zos.finish();
            zos.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
