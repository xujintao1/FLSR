package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.HrEmployee;
import com.hr.mapper.HrEmployeeMapper;
import com.hr.util.IdCardUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Service
public class EmployeeService extends ServiceImpl<HrEmployeeMapper, HrEmployee> {

    @Autowired
    private HrEmployeeMapper employeeMapper;

    public IPage<HrEmployee> getPage(Page<HrEmployee> page, String name, Long deptId, String status) {
        return employeeMapper.selectPageWithDept(page, name, deptId, status);
    }

    /**
     * 生成工号：EMP + 年月 + 4位序号
     * 例如：EMP2412-0001
     */
    public String generateEmpNo() {
        String prefix = "EMP" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyMM")) + "-";
        
        // 查询当月最大工号
        LambdaQueryWrapper<HrEmployee> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(HrEmployee::getEmpNo, prefix)
               .orderByDesc(HrEmployee::getEmpNo)
               .last("LIMIT 1");
        HrEmployee lastEmployee = getOne(wrapper);
        
        int nextNo = 1;
        if (lastEmployee != null && lastEmployee.getEmpNo() != null) {
            String lastNo = lastEmployee.getEmpNo().substring(prefix.length());
            try {
                nextNo = Integer.parseInt(lastNo) + 1;
            } catch (Exception e) {
                // ignore
            }
        }
        
        return prefix + String.format("%04d", nextNo);
    }

    /**
     * 从身份证号解析信息
     */
    public Map<String, Object> parseIdCard(String idCard) {
        return IdCardUtils.parseIdCard(idCard);
    }

    /**
     * 保存前处理：自动生成工号、解析身份证信息
     */
    @Override
    public boolean save(HrEmployee entity) {
        // 自动生成工号
        if (!StringUtils.hasText(entity.getEmpNo())) {
            entity.setEmpNo(generateEmpNo());
        }
        
        // 从身份证解析信息
        if (StringUtils.hasText(entity.getIdCard()) && entity.getBirthday() == null) {
            Map<String, Object> idCardInfo = parseIdCard(entity.getIdCard());
            if (idCardInfo.containsKey("birthday")) {
                entity.setBirthday((LocalDate) idCardInfo.get("birthday"));
            }
            if (idCardInfo.containsKey("gender") && !StringUtils.hasText(entity.getGender())) {
                entity.setGender((String) idCardInfo.get("gender"));
            }
        }
        
        return super.save(entity);
    }
}
