package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.HrSchedule;
import com.hr.mapper.HrScheduleMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class ScheduleService extends ServiceImpl<HrScheduleMapper, HrSchedule> {

    public List<HrSchedule> getByMonth(Long empId, int year, int month) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.plusMonths(1).minusDays(1);
        
        LambdaQueryWrapper<HrSchedule> wrapper = new LambdaQueryWrapper<>();
        if (empId != null) {
            wrapper.eq(HrSchedule::getEmpId, empId);
        }
        wrapper.between(HrSchedule::getScheduleDate, start, end);
        wrapper.orderByAsc(HrSchedule::getScheduleDate);
        return list(wrapper);
    }
}
