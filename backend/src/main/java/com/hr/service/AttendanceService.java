package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.HrAttendance;
import com.hr.mapper.HrAttendanceMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AttendanceService extends ServiceImpl<HrAttendanceMapper, HrAttendance> {

    public List<HrAttendance> getByMonth(Long empId, int year, int month) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.plusMonths(1).minusDays(1);
        
        LambdaQueryWrapper<HrAttendance> wrapper = new LambdaQueryWrapper<>();
        if (empId != null) {
            wrapper.eq(HrAttendance::getEmpId, empId);
        }
        wrapper.between(HrAttendance::getAttendanceDate, start, end);
        wrapper.orderByAsc(HrAttendance::getAttendanceDate);
        return list(wrapper);
    }
    
    /**
     * 获取考勤日历数据
     * @return Map<日期字符串, 状态> 状态: normal/late/early/absent/leave
     */
    public Map<String, String> getCalendarData(Long empId, int year, int month) {
        Map<String, String> result = new HashMap<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        
        List<HrAttendance> records = getByMonth(empId, year, month);
        for (HrAttendance record : records) {
            String dateStr = record.getAttendanceDate().format(formatter);
            String status = convertStatus(record.getStatus());
            result.put(dateStr, status);
        }
        
        return result;
    }
    
    private String convertStatus(String status) {
        if (status == null) return "absent";
        switch (status.toLowerCase()) {
            case "正常":
            case "normal": return "normal";
            case "迟到":
            case "late": return "late";
            case "早退":
            case "early": return "early";
            case "缺勤":
            case "absent": return "absent";
            case "请假":
            case "leave": return "leave";
            default: return "normal";
        }
    }
}
