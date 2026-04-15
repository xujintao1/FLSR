package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.AdminCanteen;
import com.hr.mapper.AdminCanteenMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class CanteenService extends ServiceImpl<AdminCanteenMapper, AdminCanteen> {

    public Page<AdminCanteen> getPage(Integer current, Integer size, String canteenName, 
                                       String location, String status, String mealType) {
        LambdaQueryWrapper<AdminCanteen> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(canteenName)) {
            wrapper.like(AdminCanteen::getCanteenName, canteenName);
        }
        if (StringUtils.hasText(location)) {
            wrapper.like(AdminCanteen::getLocation, location);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(AdminCanteen::getStatus, status);
        }
        if (StringUtils.hasText(mealType)) {
            wrapper.eq(AdminCanteen::getMealType, mealType);
        }
        wrapper.orderByDesc(AdminCanteen::getCreateTime);
        return page(new Page<>(current, size), wrapper);
    }

    public List<AdminCanteen> getList(String canteenName, String location, String status, String mealType) {
        LambdaQueryWrapper<AdminCanteen> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(canteenName)) {
            wrapper.like(AdminCanteen::getCanteenName, canteenName);
        }
        if (StringUtils.hasText(location)) {
            wrapper.like(AdminCanteen::getLocation, location);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(AdminCanteen::getStatus, status);
        }
        if (StringUtils.hasText(mealType)) {
            wrapper.eq(AdminCanteen::getMealType, mealType);
        }
        wrapper.orderByDesc(AdminCanteen::getCreateTime);
        return list(wrapper);
    }
}
