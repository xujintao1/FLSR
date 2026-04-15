package com.hr.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hr.common.Result;
import com.hr.entity.HrCandidate;
import com.hr.mapper.CandidateMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/recruit/statistics")
public class RecruitStatisticsController {

    @Autowired
    private CandidateMapper candidateMapper;

    @GetMapping
    public Result<?> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        
        // 各阶段人数统计
        long step1 = candidateMapper.selectCount(new LambdaQueryWrapper<HrCandidate>()
                .ge(HrCandidate::getCurrentStep, 1));
        long step2 = candidateMapper.selectCount(new LambdaQueryWrapper<HrCandidate>()
                .ge(HrCandidate::getCurrentStep, 2));
        long step3 = candidateMapper.selectCount(new LambdaQueryWrapper<HrCandidate>()
                .ge(HrCandidate::getCurrentStep, 3));
        long step4 = candidateMapper.selectCount(new LambdaQueryWrapper<HrCandidate>()
                .ge(HrCandidate::getCurrentStep, 4));
        long step5 = candidateMapper.selectCount(new LambdaQueryWrapper<HrCandidate>()
                .ge(HrCandidate::getCurrentStep, 5));
        
        stats.put("step1", step1);
        stats.put("step2", step2);
        stats.put("step3", step3);
        stats.put("step4", step4);
        stats.put("step5", step5);
        
        // 核心指标
        stats.put("totalCandidates", step1);
        stats.put("interviewCount", step2);
        stats.put("offerCount", step4);
        stats.put("hiredCount", step5);
        
        // 转化率
        if (step2 > 0) {
            stats.put("conversionRate", Math.round((double) step5 / step2 * 100));
        } else {
            stats.put("conversionRate", 0);
        }
        
        // 平均招聘周期（模拟数据）
        stats.put("avgCycle", 15);
        
        return Result.success(stats);
    }
}
