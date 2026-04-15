package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.AdminLeave;
import com.hr.mapper.AdminLeaveMapper;
import org.springframework.stereotype.Service;

@Service
public class LeaveService extends ServiceImpl<AdminLeaveMapper, AdminLeave> {

    public IPage<AdminLeave> getPage(Page<AdminLeave> page, Long empId, String leaveType, String status) {
        LambdaQueryWrapper<AdminLeave> wrapper = new LambdaQueryWrapper<>();
        if (empId != null) {
            wrapper.eq(AdminLeave::getEmpId, empId);
        }
        if (leaveType != null && !leaveType.isEmpty()) {
            wrapper.eq(AdminLeave::getLeaveType, leaveType);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(AdminLeave::getStatus, status);
        }
        wrapper.orderByDesc(AdminLeave::getCreateTime);
        return page(page, wrapper);
    }
}
