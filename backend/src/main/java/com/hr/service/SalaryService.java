package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.HrEmployee;
import com.hr.entity.HrSalary;
import com.hr.mapper.HrSalaryMapper;
import com.hr.mapper.HrEmployeeMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class SalaryService extends ServiceImpl<HrSalaryMapper, HrSalary> {

    @Autowired
    private HrEmployeeMapper employeeMapper;

    public IPage<HrSalary> getPage(Page<HrSalary> page, Long empId, String month) {
        return baseMapper.selectPageWithEmpInfo(page, empId, month);
    }

    public int batchGenerate(String month) {
        List<HrEmployee> employees = employeeMapper.selectList(
            new LambdaQueryWrapper<HrEmployee>().eq(HrEmployee::getStatus, "active")
        );
        
        int count = 0;
        for (HrEmployee emp : employees) {
            LambdaQueryWrapper<HrSalary> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(HrSalary::getEmpId, emp.getId()).eq(HrSalary::getMonth, month);
            if (baseMapper.selectCount(wrapper) > 0) {
                continue;
            }
            
            HrSalary salary = new HrSalary();
            salary.setEmpId(emp.getId());
            salary.setMonth(month);
            salary.setBaseSalary(emp.getBaseSalary() != null ? emp.getBaseSalary() : BigDecimal.ZERO);
            salary.setPositionSalary(emp.getPositionSalary() != null ? emp.getPositionSalary() : BigDecimal.ZERO);
            salary.setPerformanceSalary(emp.getPerformanceSalary() != null ? emp.getPerformanceSalary() : BigDecimal.ZERO);
            salary.setOvertimePay(BigDecimal.ZERO);
            salary.setBonus(BigDecimal.ZERO);
            salary.setAllowance(BigDecimal.ZERO);
            salary.setSocialInsurance(BigDecimal.ZERO);
            salary.setHousingFund(BigDecimal.ZERO);
            salary.setTax(BigDecimal.ZERO);
            salary.setOtherDeduction(BigDecimal.ZERO);
            
            BigDecimal gross = salary.getBaseSalary().add(salary.getPositionSalary()).add(salary.getPerformanceSalary());
            salary.setNetSalary(gross);
            
            baseMapper.insert(salary);
            count++;
        }
        return count;
    }
}
