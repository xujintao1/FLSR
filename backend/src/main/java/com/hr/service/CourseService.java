package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.TrainCourse;
import com.hr.mapper.TrainCourseMapper;
import org.springframework.stereotype.Service;

@Service
public class CourseService extends ServiceImpl<TrainCourseMapper, TrainCourse> {

    public IPage<TrainCourse> getPage(Page<TrainCourse> page, String courseName, Long categoryId) {
        LambdaQueryWrapper<TrainCourse> wrapper = new LambdaQueryWrapper<>();
        if (courseName != null && !courseName.isEmpty()) {
            wrapper.like(TrainCourse::getCourseName, courseName);
        }
        if (categoryId != null) {
            wrapper.eq(TrainCourse::getCategoryId, categoryId);
        }
        wrapper.eq(TrainCourse::getStatus, 1);
        wrapper.orderByDesc(TrainCourse::getCreateTime);
        return page(page, wrapper);
    }
}
