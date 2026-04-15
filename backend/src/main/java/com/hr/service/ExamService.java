package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.TrainExamPaper;
import com.hr.mapper.TrainExamPaperMapper;
import org.springframework.stereotype.Service;

@Service
public class ExamService extends ServiceImpl<TrainExamPaperMapper, TrainExamPaper> {

    public IPage<TrainExamPaper> getPage(Page<TrainExamPaper> page, String paperName) {
        LambdaQueryWrapper<TrainExamPaper> wrapper = new LambdaQueryWrapper<>();
        if (paperName != null && !paperName.isEmpty()) {
            wrapper.like(TrainExamPaper::getPaperName, paperName);
        }
        wrapper.eq(TrainExamPaper::getStatus, 1);
        wrapper.orderByDesc(TrainExamPaper::getCreateTime);
        return page(page, wrapper);
    }
}
