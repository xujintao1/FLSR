package com.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.common.Result;
import com.hr.entity.AdminCanteen;
import com.hr.service.CanteenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/admin/canteen")
public class CanteenController {

    @Autowired
    private CanteenService canteenService;

    @GetMapping("/page")
    public Result<?> getPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String canteenName,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String mealType) {
        Page<AdminCanteen> page = canteenService.getPage(current, size, canteenName, location, status, mealType);
        return Result.success(page);
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        return Result.success(canteenService.getById(id));
    }

    @PostMapping
    public Result<?> save(@RequestBody AdminCanteen canteen) {
        canteen.setCreateTime(LocalDateTime.now());
        canteen.setUpdateTime(LocalDateTime.now());
        if (canteen.getStatus() == null) {
            canteen.setStatus("正常");
        }
        canteenService.save(canteen);
        return Result.success();
    }

    @PutMapping
    public Result<?> update(@RequestBody AdminCanteen canteen) {
        canteen.setUpdateTime(LocalDateTime.now());
        canteenService.updateById(canteen);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        canteenService.removeById(id);
        return Result.success();
    }

    @DeleteMapping("/batch")
    public Result<?> batchDelete(@RequestBody List<Long> ids) {
        return canteenService.removeByIds(ids) ? Result.success() : Result.error("批量删除失败");
    }

    @GetMapping("/export")
    public void exportExcel(HttpServletResponse response,
                            @RequestParam(required = false) String canteenName,
                            @RequestParam(required = false) String location,
                            @RequestParam(required = false) String status,
                            @RequestParam(required = false) String mealType) {
        try {
            List<AdminCanteen> list = canteenService.getList(canteenName, location, status, mealType);
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=canteen.xlsx");
            
            org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet("餐厅管理");
            
            String[] headers = {"餐厅名称", "位置", "联系人", "联系电话", "容纳人数", "营业时间", "餐标(元)", "餐类", "状态", "合同编号", "合同开始日期", "合同结束日期", "备注"};
            org.apache.poi.xssf.usermodel.XSSFRow headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }
            
            int rowNum = 1;
            for (AdminCanteen item : list) {
                org.apache.poi.xssf.usermodel.XSSFRow row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(item.getCanteenName() != null ? item.getCanteenName() : "");
                row.createCell(1).setCellValue(item.getLocation() != null ? item.getLocation() : "");
                row.createCell(2).setCellValue(item.getContactPerson() != null ? item.getContactPerson() : "");
                row.createCell(3).setCellValue(item.getContactPhone() != null ? item.getContactPhone() : "");
                row.createCell(4).setCellValue(item.getCapacity() != null ? item.getCapacity() : 0);
                row.createCell(5).setCellValue(item.getBusinessHours() != null ? item.getBusinessHours() : "");
                row.createCell(6).setCellValue(item.getMealPrice() != null ? item.getMealPrice().doubleValue() : 0);
                row.createCell(7).setCellValue(item.getMealType() != null ? item.getMealType() : "");
                row.createCell(8).setCellValue(item.getStatus() != null ? item.getStatus() : "");
                row.createCell(9).setCellValue(item.getContractNo() != null ? item.getContractNo() : "");
                row.createCell(10).setCellValue(item.getContractStartDate() != null ? item.getContractStartDate().toString() : "");
                row.createCell(11).setCellValue(item.getContractEndDate() != null ? item.getContractEndDate().toString() : "");
                row.createCell(12).setCellValue(item.getRemark() != null ? item.getRemark() : "");
            }
            
            workbook.write(response.getOutputStream());
            workbook.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
