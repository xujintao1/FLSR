package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.AdminVehicle;
import com.hr.mapper.AdminVehicleMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class VehicleService extends ServiceImpl<AdminVehicleMapper, AdminVehicle> {

    public Page<AdminVehicle> getPage(Integer current, Integer size, String plateNumber, 
                                       String vehicleType, String useDept, String status, String driver) {
        LambdaQueryWrapper<AdminVehicle> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(plateNumber)) {
            wrapper.like(AdminVehicle::getPlateNumber, plateNumber);
        }
        if (StringUtils.hasText(vehicleType)) {
            wrapper.eq(AdminVehicle::getVehicleType, vehicleType);
        }
        if (StringUtils.hasText(useDept)) {
            wrapper.like(AdminVehicle::getUseDept, useDept);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(AdminVehicle::getStatus, status);
        }
        if (StringUtils.hasText(driver)) {
            wrapper.like(AdminVehicle::getDriver, driver);
        }
        wrapper.orderByDesc(AdminVehicle::getCreateTime);
        return page(new Page<>(current, size), wrapper);
    }

    public List<AdminVehicle> getList(String plateNumber, String vehicleType, String useDept, 
                                       String status, String driver) {
        LambdaQueryWrapper<AdminVehicle> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(plateNumber)) {
            wrapper.like(AdminVehicle::getPlateNumber, plateNumber);
        }
        if (StringUtils.hasText(vehicleType)) {
            wrapper.eq(AdminVehicle::getVehicleType, vehicleType);
        }
        if (StringUtils.hasText(useDept)) {
            wrapper.like(AdminVehicle::getUseDept, useDept);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(AdminVehicle::getStatus, status);
        }
        if (StringUtils.hasText(driver)) {
            wrapper.like(AdminVehicle::getDriver, driver);
        }
        wrapper.orderByDesc(AdminVehicle::getCreateTime);
        return list(wrapper);
    }
}
