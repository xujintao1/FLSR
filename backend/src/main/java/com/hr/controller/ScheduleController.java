package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hr.common.Result;
import com.hr.entity.BizProject;
import com.hr.entity.HrSchedule;
import com.hr.entity.HrShift;
import com.hr.entity.ShiftImportHistory;
import com.hr.entity.ScheduleImportHistory;
import com.hr.entity.HrEmployee;
import com.hr.service.ProjectService;
import com.hr.service.ScheduleService;
import com.hr.service.ShiftService;
import com.hr.service.ShiftImportHistoryService;
import com.hr.service.ScheduleImportHistoryService;
import com.hr.service.EmployeeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/hr/schedule")
public class ScheduleController {

    @Autowired
    private ScheduleService scheduleService;

    @Autowired
    private ShiftService shiftService;

    @Autowired
    private ShiftImportHistoryService shiftImportHistoryService;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private ScheduleImportHistoryService scheduleImportHistoryService;

    @Autowired
    private EmployeeService employeeService;

    @GetMapping("/month")
    public Result<List<HrSchedule>> getByMonth(
            @RequestParam(required = false) Long empId,
            @RequestParam Integer year,
            @RequestParam Integer month) {
        return Result.success(scheduleService.getByMonth(empId, year, month));
    }

    @GetMapping("/shifts")
    public Result<List<HrShift>> getShifts(@RequestParam(required = false) Long projectId) {
        LambdaQueryWrapper<HrShift> wrapper = new LambdaQueryWrapper<>();
        if (projectId != null) {
            wrapper.eq(HrShift::getProjectId, projectId);
        }
        wrapper.orderByAsc(HrShift::getProjectId).orderByAsc(HrShift::getSortOrder);
        List<HrShift> shifts = shiftService.list(wrapper);
        
        // 填充项目名称
        Map<Long, String> projectMap = projectService.list().stream()
            .collect(Collectors.toMap(BizProject::getId, BizProject::getProjectName));
        shifts.forEach(s -> {
            if (s.getProjectId() != null) {
                s.setProjectName(projectMap.get(s.getProjectId()));
            }
        });
        return Result.success(shifts);
    }

    @GetMapping("/shifts/projects")
    public Result<List<BizProject>> getShiftProjects() {
        LambdaQueryWrapper<BizProject> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(BizProject::getProjectName);
        return Result.success(projectService.list(wrapper));
    }

    @GetMapping("/shift/{id}")
    public Result<HrShift> getShiftById(@PathVariable Long id) {
        return Result.success(shiftService.getById(id));
    }

    @PostMapping("/shift")
    public Result<?> createShift(@RequestBody HrShift shift) {
        return shiftService.save(shift) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping("/shift")
    public Result<?> updateShift(@RequestBody HrShift shift) {
        return shiftService.updateById(shift) ? Result.success() : Result.error("更新失败");
    }

    @DeleteMapping("/shift/{id}")
    public Result<?> deleteShift(@PathVariable Long id) {
        return shiftService.removeById(id) ? Result.success() : Result.error("删除失败");
    }

    @GetMapping("/shift/template")
    public void downloadShiftTemplate(javax.servlet.http.HttpServletResponse response) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=shift_template.xlsx");
            
            org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet("班次导入模板");
            
            String[] headers = {"项目名称", "班次代码", "班次名称", "班次颜色", "上午上班", "上午下班", "下午上班", "下午下班", "工作时长", "排序"};
            org.apache.poi.xssf.usermodel.XSSFRow headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
                sheet.setColumnWidth(i, 3500);
            }
            
            org.apache.poi.xssf.usermodel.XSSFRow exampleRow = sheet.createRow(1);
            exampleRow.createCell(0).setCellValue("项目A");
            exampleRow.createCell(1).setCellValue("A");
            exampleRow.createCell(2).setCellValue("白班");
            exampleRow.createCell(3).setCellValue("#409EFF");
            exampleRow.createCell(4).setCellValue("08:00");
            exampleRow.createCell(5).setCellValue("12:00");
            exampleRow.createCell(6).setCellValue("13:00");
            exampleRow.createCell(7).setCellValue("17:00");
            exampleRow.createCell(8).setCellValue(8);
            exampleRow.createCell(9).setCellValue(1);
            
            workbook.write(response.getOutputStream());
            workbook.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @PostMapping("/shift/import/validate")
    public Result<?> validateShiftImport(@RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        try {
            org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook(file.getInputStream());
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.getSheetAt(0);
            
            java.util.List<java.util.Map<String, Object>> dataList = new java.util.ArrayList<>();
            java.util.List<String> errors = new java.util.ArrayList<>();
            
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                org.apache.poi.xssf.usermodel.XSSFRow row = sheet.getRow(i);
                if (row == null) continue;
                
                String projectName = getCellStringValue(row, 0);
                String shiftCode = getCellStringValue(row, 1);
                String shiftName = getCellStringValue(row, 2);
                
                if (shiftCode == null || shiftCode.isEmpty()) {
                    errors.add("第" + (i + 1) + "行：班次代码不能为空");
                    continue;
                }
                if (shiftName == null || shiftName.isEmpty()) {
                    errors.add("第" + (i + 1) + "行：班次名称不能为空");
                    continue;
                }
                
                java.util.Map<String, Object> data = new java.util.HashMap<>();
                data.put("row", i + 1);
                data.put("projectName", projectName);
                data.put("shiftCode", shiftCode);
                data.put("shiftName", shiftName);
                data.put("shiftColor", getCellStringValue(row, 3));
                data.put("startTime1", getCellStringValue(row, 4));
                data.put("endTime1", getCellStringValue(row, 5));
                data.put("startTime2", getCellStringValue(row, 6));
                data.put("endTime2", getCellStringValue(row, 7));
                data.put("workHours", getCellNumericValue(row, 8));
                data.put("sortOrder", getCellNumericValue(row, 9).intValue());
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

    @PostMapping("/shift/import")
    public Result<?> importShifts(@RequestBody java.util.Map<String, Object> params) {
        try {
            String fileName = (String) params.get("fileName");
            @SuppressWarnings("unchecked")
            java.util.List<java.util.Map<String, Object>> dataList = (java.util.List<java.util.Map<String, Object>>) params.get("data");
            
            String batchNo = "SHIFT" + System.currentTimeMillis();
            java.util.List<Long> importedIds = new java.util.ArrayList<>();
            
            for (java.util.Map<String, Object> data : dataList) {
                HrShift shift = new HrShift();
                Object projectId = data.get("projectId");
                if (projectId != null) {
                    shift.setProjectId(((Number) projectId).longValue());
                }
                shift.setShiftCode((String) data.get("shiftCode"));
                shift.setShiftName((String) data.get("shiftName"));
                shift.setShiftColor((String) data.get("shiftColor"));
                
                String startTime1 = (String) data.get("startTime1");
                String endTime1 = (String) data.get("endTime1");
                String startTime2 = (String) data.get("startTime2");
                String endTime2 = (String) data.get("endTime2");
                if (startTime1 != null && !startTime1.isEmpty()) {
                    shift.setStartTime1(java.time.LocalTime.parse(startTime1.length() == 5 ? startTime1 + ":00" : startTime1));
                }
                if (endTime1 != null && !endTime1.isEmpty()) {
                    shift.setEndTime1(java.time.LocalTime.parse(endTime1.length() == 5 ? endTime1 + ":00" : endTime1));
                }
                if (startTime2 != null && !startTime2.isEmpty()) {
                    shift.setStartTime2(java.time.LocalTime.parse(startTime2.length() == 5 ? startTime2 + ":00" : startTime2));
                }
                if (endTime2 != null && !endTime2.isEmpty()) {
                    shift.setEndTime2(java.time.LocalTime.parse(endTime2.length() == 5 ? endTime2 + ":00" : endTime2));
                }
                
                Object workHours = data.get("workHours");
                if (workHours != null) {
                    shift.setWorkHours(new java.math.BigDecimal(workHours.toString()));
                }
                Object sortOrder = data.get("sortOrder");
                if (sortOrder != null) {
                    shift.setSortOrder(((Number) sortOrder).intValue());
                }
                shift.setStatus(1);
                shiftService.save(shift);
                importedIds.add(shift.getId());
            }
            
            // 保存导入历史
            ShiftImportHistory history = new ShiftImportHistory();
            history.setBatchNo(batchNo);
            history.setFileName(fileName);
            history.setImportCount(dataList.size());
            history.setImportIds(importedIds.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
            history.setCreateTime(java.time.LocalDateTime.now());
            shiftImportHistoryService.save(history);
            
            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("导入失败: " + e.getMessage());
        }
    }

    @GetMapping("/shift/import/history")
    public Result<?> getShiftImportHistory() {
        LambdaQueryWrapper<ShiftImportHistory> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(ShiftImportHistory::getCreateTime);
        wrapper.last("LIMIT 20");
        return Result.success(shiftImportHistoryService.list(wrapper));
    }

    @PostMapping("/shift/import/undo/{id}")
    public Result<?> undoShiftImport(@PathVariable Long id) {
        try {
            ShiftImportHistory history = shiftImportHistoryService.getById(id);
            if (history == null) {
                return Result.error("导入记录不存在");
            }
            String[] ids = history.getImportIds().split(",");
            java.util.List<Long> idList = java.util.Arrays.stream(ids)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .collect(java.util.stream.Collectors.toList());
            shiftService.removeByIds(idList);
            shiftImportHistoryService.removeById(id);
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

    private Double getCellNumericValue(org.apache.poi.xssf.usermodel.XSSFRow row, int index) {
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

    @PostMapping
    public Result<?> create(@RequestBody HrSchedule schedule) {
        // 先查询是否存在同一员工同一天的排班
        LambdaQueryWrapper<HrSchedule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HrSchedule::getEmpId, schedule.getEmpId())
               .eq(HrSchedule::getScheduleDate, schedule.getScheduleDate());
        HrSchedule existing = scheduleService.getOne(wrapper);
        if (existing != null) {
            schedule.setId(existing.getId());
            return scheduleService.updateById(schedule) ? Result.success() : Result.error("更新失败");
        }
        return scheduleService.save(schedule) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping
    public Result<?> update(@RequestBody HrSchedule schedule) {
        return scheduleService.updateById(schedule) ? Result.success() : Result.error("更新失败");
    }

    @PostMapping("/batch")
    public Result<?> batchCreate(@RequestBody List<HrSchedule> schedules) {
        return scheduleService.saveBatch(schedules) ? Result.success() : Result.error("批量创建失败");
    }

    // ==================== 排班导入导出 ====================

    @GetMapping("/import/template")
    public void downloadScheduleTemplate(HttpServletResponse response) throws Exception {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=schedule_template.xlsx");
        
        org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
        org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet("排班数据");
        
        // 表头
        org.apache.poi.xssf.usermodel.XSSFRow header = sheet.createRow(0);
        header.createCell(0).setCellValue("员工工号*");
        header.createCell(1).setCellValue("员工姓名");
        header.createCell(2).setCellValue("排班日期*(yyyy-MM-dd)");
        header.createCell(3).setCellValue("班次代码*");
        header.createCell(4).setCellValue("是否休息(0否/1是)");
        
        // 示例数据
        org.apache.poi.xssf.usermodel.XSSFRow row1 = sheet.createRow(1);
        row1.createCell(0).setCellValue("EMP001");
        row1.createCell(1).setCellValue("张三");
        row1.createCell(2).setCellValue("2025-01-01");
        row1.createCell(3).setCellValue("A");
        row1.createCell(4).setCellValue("0");
        
        workbook.write(response.getOutputStream());
        workbook.close();
    }

    @GetMapping("/export")
    public void exportSchedule(@RequestParam Integer year, @RequestParam Integer month, HttpServletResponse response) throws Exception {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=schedule_" + year + "_" + month + ".xlsx");
        
        // 获取排班数据
        List<HrSchedule> schedules = scheduleService.getByMonth(null, year, month);
        
        // 获取员工映射
        Map<Long, HrEmployee> empMap = employeeService.list().stream()
            .collect(Collectors.toMap(HrEmployee::getId, e -> e));
        
        // 获取班次映射
        Map<Long, HrShift> shiftMap = shiftService.list().stream()
            .collect(Collectors.toMap(HrShift::getId, s -> s));
        
        org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
        org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet("排班数据");
        
        // 表头
        org.apache.poi.xssf.usermodel.XSSFRow header = sheet.createRow(0);
        header.createCell(0).setCellValue("员工工号");
        header.createCell(1).setCellValue("员工姓名");
        header.createCell(2).setCellValue("排班日期");
        header.createCell(3).setCellValue("班次代码");
        header.createCell(4).setCellValue("班次名称");
        header.createCell(5).setCellValue("是否休息");
        
        int rowNum = 1;
        for (HrSchedule s : schedules) {
            org.apache.poi.xssf.usermodel.XSSFRow row = sheet.createRow(rowNum++);
            HrEmployee emp = empMap.get(s.getEmpId());
            HrShift shift = shiftMap.get(s.getShiftId());
            row.createCell(0).setCellValue(emp != null ? emp.getEmpNo() : "");
            row.createCell(1).setCellValue(emp != null ? emp.getName() : "");
            row.createCell(2).setCellValue(s.getScheduleDate().toString());
            row.createCell(3).setCellValue(shift != null ? shift.getShiftCode() : "");
            row.createCell(4).setCellValue(shift != null ? shift.getShiftName() : "");
            row.createCell(5).setCellValue(s.getIsRest() != null && s.getIsRest() == 1 ? "是" : "否");
        }
        
        workbook.write(response.getOutputStream());
        workbook.close();
    }

    @PostMapping("/import/validate")
    public Result<?> validateScheduleImport(@RequestParam("file") MultipartFile file) throws Exception {
        org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook(file.getInputStream());
        org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.getSheetAt(0);
        
        // 获取员工映射(按工号)
        Map<String, HrEmployee> empMap = employeeService.list().stream()
            .collect(Collectors.toMap(HrEmployee::getEmpNo, e -> e, (a, b) -> a));
        
        // 获取班次映射(按代码)
        Map<String, HrShift> shiftMap = shiftService.list().stream()
            .collect(Collectors.toMap(HrShift::getShiftCode, s -> s, (a, b) -> a));
        
        List<Map<String, Object>> dataList = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            org.apache.poi.xssf.usermodel.XSSFRow row = sheet.getRow(i);
            if (row == null) continue;
            
            String empNo = getCellStringValue(row, 0);
            String empName = getCellStringValue(row, 1);
            String dateStr = getCellStringValue(row, 2);
            String shiftCode = getCellStringValue(row, 3);
            String isRestStr = getCellStringValue(row, 4);
            
            if (empNo.isEmpty() && dateStr.isEmpty()) continue;
            
            java.util.Map<String, Object> data = new java.util.HashMap<>();
            data.put("rowNum", i + 1);
            data.put("empNo", empNo);
            data.put("empName", empName);
            data.put("scheduleDate", dateStr);
            data.put("shiftCode", shiftCode);
            data.put("isRest", "1".equals(isRestStr) ? 1 : 0);
            
            // 校验
            List<String> rowErrors = new ArrayList<>();
            if (empNo.isEmpty()) rowErrors.add("员工工号不能为空");
            else if (!empMap.containsKey(empNo)) rowErrors.add("员工工号不存在");
            else data.put("empId", empMap.get(empNo).getId());
            
            if (dateStr.isEmpty()) rowErrors.add("排班日期不能为空");
            else {
                try {
                    LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
                } catch (Exception e) {
                    rowErrors.add("日期格式错误");
                }
            }
            
            if (!"1".equals(isRestStr) && shiftCode.isEmpty()) rowErrors.add("班次代码不能为空");
            else if (!"1".equals(isRestStr) && !shiftMap.containsKey(shiftCode)) rowErrors.add("班次代码不存在");
            else if (!"1".equals(isRestStr)) data.put("shiftId", shiftMap.get(shiftCode).getId());
            
            if (!rowErrors.isEmpty()) {
                data.put("errors", rowErrors);
                final int rowNum = i + 1;
                errors.addAll(rowErrors.stream().map(e -> "第" + rowNum + "行: " + e).collect(Collectors.toList()));
            }
            dataList.add(data);
        }
        workbook.close();
        
        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("data", dataList);
        result.put("errors", errors);
        result.put("total", dataList.size());
        result.put("errorCount", errors.size());
        return Result.success(result);
    }

    @PostMapping("/import")
    public Result<?> importSchedule(@RequestBody Map<String, Object> params) {
        List<Map<String, Object>> dataList = (List<Map<String, Object>>) params.get("data");
        String fileName = (String) params.get("fileName");
        
        String batchNo = "SCH" + System.currentTimeMillis();
        List<Long> importIds = new ArrayList<>();
        
        for (Map<String, Object> data : dataList) {
            if (data.get("errors") != null) continue;
            
            HrSchedule schedule = new HrSchedule();
            schedule.setEmpId(((Number) data.get("empId")).longValue());
            schedule.setScheduleDate(LocalDate.parse((String) data.get("scheduleDate")));
            if (data.get("shiftId") != null) {
                schedule.setShiftId(((Number) data.get("shiftId")).longValue());
            }
            schedule.setIsRest((Integer) data.get("isRest"));
            
            // 检查是否已存在，存在则更新
            LambdaQueryWrapper<HrSchedule> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(HrSchedule::getEmpId, schedule.getEmpId())
                   .eq(HrSchedule::getScheduleDate, schedule.getScheduleDate());
            HrSchedule existing = scheduleService.getOne(wrapper);
            if (existing != null) {
                schedule.setId(existing.getId());
                scheduleService.updateById(schedule);
            } else {
                scheduleService.save(schedule);
            }
            importIds.add(schedule.getId());
        }
        
        // 保存导入历史
        ScheduleImportHistory history = new ScheduleImportHistory();
        history.setBatchNo(batchNo);
        history.setFileName(fileName);
        history.setImportCount(importIds.size());
        history.setImportIds(importIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
        scheduleImportHistoryService.save(history);
        
        return Result.success(Map.of("importCount", importIds.size(), "batchNo", batchNo));
    }

    @GetMapping("/import/history")
    public Result<List<ScheduleImportHistory>> getScheduleImportHistory() {
        LambdaQueryWrapper<ScheduleImportHistory> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(ScheduleImportHistory::getCreateTime);
        return Result.success(scheduleImportHistoryService.list(wrapper));
    }

    @PostMapping("/import/undo/{id}")
    public Result<?> undoScheduleImport(@PathVariable Long id) {
        ScheduleImportHistory history = scheduleImportHistoryService.getById(id);
        if (history == null) return Result.error("记录不存在");
        
        String[] ids = history.getImportIds().split(",");
        for (String idStr : ids) {
            if (!idStr.isEmpty()) {
                scheduleService.removeById(Long.parseLong(idStr));
            }
        }
        scheduleImportHistoryService.removeById(id);
        return Result.success();
    }
}
