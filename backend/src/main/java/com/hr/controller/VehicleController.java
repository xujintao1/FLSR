package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.AdminVehicle;
import com.hr.service.VehicleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/admin/vehicle")
public class VehicleController {

    @Autowired
    private VehicleService vehicleService;

    @GetMapping("/page")
    public Result<?> getPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String plateNumber,
            @RequestParam(required = false) String vehicleType,
            @RequestParam(required = false) String useDept,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String driver) {
        Page<AdminVehicle> page = vehicleService.getPage(current, size, plateNumber, vehicleType, useDept, status, driver);
        return Result.success(page);
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        return Result.success(vehicleService.getById(id));
    }

    @PostMapping
    public Result<?> save(@RequestBody AdminVehicle vehicle) {
        vehicle.setCreateTime(LocalDateTime.now());
        vehicle.setUpdateTime(LocalDateTime.now());
        if (vehicle.getStatus() == null) {
            vehicle.setStatus("在用");
        }
        vehicleService.save(vehicle);
        return Result.success();
    }

    @PutMapping
    public Result<?> update(@RequestBody AdminVehicle vehicle) {
        vehicle.setUpdateTime(LocalDateTime.now());
        vehicleService.updateById(vehicle);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        vehicleService.removeById(id);
        return Result.success();
    }

    @DeleteMapping("/batch")
    public Result<?> batchDelete(@RequestBody List<Long> ids) {
        return vehicleService.removeByIds(ids) ? Result.success() : Result.error("批量删除失败");
    }

    @GetMapping("/export")
    public void exportExcel(HttpServletResponse response,
                            @RequestParam(required = false) String plateNumber,
                            @RequestParam(required = false) String vehicleType,
                            @RequestParam(required = false) String useDept,
                            @RequestParam(required = false) String status,
                            @RequestParam(required = false) String driver) {
        try {
            List<AdminVehicle> list = vehicleService.getList(plateNumber, vehicleType, useDept, status, driver);
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=vehicle.xlsx");
            
            org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet("车辆管理");
            
            String[] headers = {"车牌号", "车辆类型", "品牌", "型号", "颜色", "座位数", "发动机号", "车架号", "购买日期", "购买价格", "使用部门", "驾驶员", "驾驶员电话", "保险到期日", "年检到期日", "里程数", "状态", "备注"};
            org.apache.poi.xssf.usermodel.XSSFRow headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }
            
            int rowNum = 1;
            for (AdminVehicle item : list) {
                org.apache.poi.xssf.usermodel.XSSFRow row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(item.getPlateNumber() != null ? item.getPlateNumber() : "");
                row.createCell(1).setCellValue(item.getVehicleType() != null ? item.getVehicleType() : "");
                row.createCell(2).setCellValue(item.getBrand() != null ? item.getBrand() : "");
                row.createCell(3).setCellValue(item.getModel() != null ? item.getModel() : "");
                row.createCell(4).setCellValue(item.getColor() != null ? item.getColor() : "");
                row.createCell(5).setCellValue(item.getSeats() != null ? item.getSeats() : 0);
                row.createCell(6).setCellValue(item.getEngineNo() != null ? item.getEngineNo() : "");
                row.createCell(7).setCellValue(item.getVin() != null ? item.getVin() : "");
                row.createCell(8).setCellValue(item.getPurchaseDate() != null ? item.getPurchaseDate().toString() : "");
                row.createCell(9).setCellValue(item.getPurchasePrice() != null ? item.getPurchasePrice().doubleValue() : 0);
                row.createCell(10).setCellValue(item.getUseDept() != null ? item.getUseDept() : "");
                row.createCell(11).setCellValue(item.getDriver() != null ? item.getDriver() : "");
                row.createCell(12).setCellValue(item.getDriverPhone() != null ? item.getDriverPhone() : "");
                row.createCell(13).setCellValue(item.getInsuranceExpireDate() != null ? item.getInsuranceExpireDate().toString() : "");
                row.createCell(14).setCellValue(item.getInspectionExpireDate() != null ? item.getInspectionExpireDate().toString() : "");
                row.createCell(15).setCellValue(item.getMileage() != null ? item.getMileage() : 0);
                row.createCell(16).setCellValue(item.getStatus() != null ? item.getStatus() : "");
                row.createCell(17).setCellValue(item.getRemark() != null ? item.getRemark() : "");
            }
            
            workbook.write(response.getOutputStream());
            workbook.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
