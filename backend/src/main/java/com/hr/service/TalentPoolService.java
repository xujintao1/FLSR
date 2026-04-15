package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.HrTalentPool;
import com.hr.mapper.HrTalentPoolMapper;
import org.springframework.stereotype.Service;

@Service
public class TalentPoolService extends ServiceImpl<HrTalentPoolMapper, HrTalentPool> {

    public Page<HrTalentPool> pageTalents(Page<HrTalentPool> page, String keyword, String status, 
                                          String education, String expectedPosition) {
        LambdaQueryWrapper<HrTalentPool> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(HrTalentPool::getName, keyword)
                    .or().like(HrTalentPool::getPhone, keyword)
                    .or().like(HrTalentPool::getSkills, keyword));
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(HrTalentPool::getStatus, status);
        }
        if (education != null && !education.isEmpty()) {
            wrapper.eq(HrTalentPool::getEducation, education);
        }
        if (expectedPosition != null && !expectedPosition.isEmpty()) {
            wrapper.like(HrTalentPool::getExpectedPosition, expectedPosition);
        }
        wrapper.orderByDesc(HrTalentPool::getCreateTime);
        return this.page(page, wrapper);
    }

    public HrTalentPool getByPhone(String phone) {
        return this.getOne(new LambdaQueryWrapper<HrTalentPool>()
                .eq(HrTalentPool::getPhone, phone)
                .last("LIMIT 1"));
    }
}
