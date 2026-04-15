package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hr.entity.HrEmployee;
import com.hr.entity.HrPerformance;
import com.hr.entity.HrPerformanceConfig;
import com.hr.mapper.HrEmployeeMapper;
import com.hr.mapper.HrPerformanceMapper;
import com.hr.mapper.HrPerformanceConfigMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PerformanceScheduleService {

    @Autowired
    private HrPerformanceMapper performanceMapper;

    @Autowired
    private HrEmployeeMapper employeeMapper;

    @Autowired
    private HrPerformanceConfigMapper configMapper;

    /**
     * 每月1号凌晨1点自动推送履职考核单
     * 考核周期为上月，截止日期为当月5号
     * 根据配置表自动分配评价人
     */
    @Scheduled(cron = "0 0 1 1 * ?")
    public void autoPushPerformance() {
        log.info("开始自动推送履职考核单...");
        
        // 获取上月的考核周期
        LocalDate lastMonth = LocalDate.now().minusMonths(1);
        String period = lastMonth.format(DateTimeFormatter.ofPattern("yyyy-MM"));
        
        // 截止日期为当月5号
        LocalDate deadline = LocalDate.now().withDayOfMonth(5);
        
        // 获取配置表（任务人-评价人对应关系）
        List<HrPerformanceConfig> configs = configMapper.selectEnabledList();
        Map<Long, HrPerformanceConfig> configMap = configs.stream()
            .collect(Collectors.toMap(HrPerformanceConfig::getEmpId, c -> c, (a, b) -> a));
        
        // 只推送已配置的员工
        int count = 0;
        for (HrPerformanceConfig config : configs) {
            Long empId = config.getEmpId();
            
            // 检查是否已存在该月份的考核单
            LambdaQueryWrapper<HrPerformance> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(HrPerformance::getEmpId, empId)
                   .eq(HrPerformance::getPeriod, period);
            if (performanceMapper.selectCount(wrapper) > 0) {
                continue;
            }
            
            // 获取员工信息
            HrEmployee emp = employeeMapper.selectById(empId);
            if (emp == null || !"active".equals(emp.getStatus())) {
                continue;
            }
            
            // 获取评价人信息
            HrEmployee evaluator = employeeMapper.selectById(config.getEvaluatorId());
            
            // 创建考核单
            HrPerformance performance = new HrPerformance();
            performance.setEmpId(empId);
            performance.setPeriod(period);
            performance.setPosition(emp.getPosition());
            performance.setTaskPerson(emp.getName());
            performance.setEvaluatorId(config.getEvaluatorId());
            performance.setEvaluator(evaluator != null ? evaluator.getName() : null);
            performance.setTaskList("[{\"content\":\"\",\"scoreValue\":40,\"score\":null}]");
            performance.setStatus("draft");
            performance.setDeadline(deadline);
            
            performanceMapper.insert(performance);
            count++;
        }
        
        log.info("自动推送履职考核单完成，共生成 {} 条记录", count);
    }

    /**
     * 手动触发推送（用于测试或补推）
     * 根据配置表自动分配评价人
     */
    public int manualPushPerformance(String period) {
        LocalDate periodDate;
        try {
            periodDate = LocalDate.parse(period + "-01");
        } catch (Exception e) {
            throw new RuntimeException("考核周期格式错误，应为yyyy-MM格式");
        }
        
        // 截止日期为下月5号
        LocalDate deadline = periodDate.plusMonths(1).withDayOfMonth(5);
        
        // 获取配置表
        List<HrPerformanceConfig> configs = configMapper.selectEnabledList();
        
        int count = 0;
        for (HrPerformanceConfig config : configs) {
            Long empId = config.getEmpId();
            
            LambdaQueryWrapper<HrPerformance> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(HrPerformance::getEmpId, empId)
                   .eq(HrPerformance::getPeriod, period);
            if (performanceMapper.selectCount(wrapper) > 0) {
                continue;
            }
            
            HrEmployee emp = employeeMapper.selectById(empId);
            if (emp == null || !"active".equals(emp.getStatus())) {
                continue;
            }
            
            HrEmployee evaluator = employeeMapper.selectById(config.getEvaluatorId());
            
            HrPerformance performance = new HrPerformance();
            performance.setEmpId(empId);
            performance.setPeriod(period);
            performance.setPosition(emp.getPosition());
            performance.setTaskPerson(emp.getName());
            performance.setEvaluatorId(config.getEvaluatorId());
            performance.setEvaluator(evaluator != null ? evaluator.getName() : null);
            performance.setTaskList("[{\"content\":\"\",\"scoreValue\":40,\"score\":null}]");
            performance.setStatus("draft");
            performance.setDeadline(deadline);
            
            performanceMapper.insert(performance);
            count++;
        }
        
        return count;
    }
}
