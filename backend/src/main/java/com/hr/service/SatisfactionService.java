package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hr.entity.*;
import com.hr.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 满意度调查服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SatisfactionService {
    
    private final SatisfactionSurveyMapper surveyMapper;
    private final SatisfactionQuestionMapper questionMapper;
    private final SatisfactionResponseMapper responseMapper;
    private final SatisfactionAnswerMapper answerMapper;
    private final ObjectMapper objectMapper;
    private final OaApiClient oaApiClient;
    private final SysUserMapper sysUserMapper;
    
    // ==================== 调查管理 ====================
    
    /**
     * 分页查询调查列表
     */
    public IPage<SatisfactionSurvey> listSurveys(int page, int size, Integer status, String keyword) {
        LambdaQueryWrapper<SatisfactionSurvey> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(SatisfactionSurvey::getStatus, status);
        }
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like(SatisfactionSurvey::getTitle, keyword);
        }
        wrapper.orderByDesc(SatisfactionSurvey::getCreateTime);
        
        IPage<SatisfactionSurvey> result = surveyMapper.selectPage(new Page<>(page, size), wrapper);
        
        // 填充答卷数量
        for (SatisfactionSurvey survey : result.getRecords()) {
            Long count = responseMapper.selectCount(
                new LambdaQueryWrapper<SatisfactionResponse>().eq(SatisfactionResponse::getSurveyId, survey.getId())
            );
            survey.setResponseCount(count.intValue());
        }
        
        return result;
    }
    
    /**
     * 获取调查详情（包含题目）
     */
    public SatisfactionSurvey getSurveyDetail(Long id) {
        SatisfactionSurvey survey = surveyMapper.selectById(id);
        if (survey != null) {
            List<SatisfactionQuestion> questions = questionMapper.selectList(
                new LambdaQueryWrapper<SatisfactionQuestion>()
                    .eq(SatisfactionQuestion::getSurveyId, id)
                    .orderByAsc(SatisfactionQuestion::getSortOrder)
            );
            survey.setQuestions(questions);
            
            Long count = responseMapper.selectCount(
                new LambdaQueryWrapper<SatisfactionResponse>().eq(SatisfactionResponse::getSurveyId, id)
            );
            survey.setResponseCount(count.intValue());
        }
        return survey;
    }
    
    /**
     * 创建调查
     */
    @Transactional
    public SatisfactionSurvey createSurvey(SatisfactionSurvey survey) {
        survey.setStatus(0); // 草稿状态
        survey.setCreateTime(LocalDateTime.now());
        survey.setUpdateTime(LocalDateTime.now());
        surveyMapper.insert(survey);
        
        // 保存题目
        if (survey.getQuestions() != null) {
            int sortOrder = 0;
            for (SatisfactionQuestion question : survey.getQuestions()) {
                question.setSurveyId(survey.getId());
                question.setSortOrder(sortOrder++);
                question.setCreateTime(LocalDateTime.now());
                questionMapper.insert(question);
            }
        }
        
        return survey;
    }
    
    /**
     * 更新调查
     */
    @Transactional
    public SatisfactionSurvey updateSurvey(SatisfactionSurvey survey) {
        survey.setUpdateTime(LocalDateTime.now());
        surveyMapper.updateById(survey);
        
        // 更新题目（先删除再添加）
        if (survey.getQuestions() != null) {
            questionMapper.delete(
                new LambdaQueryWrapper<SatisfactionQuestion>().eq(SatisfactionQuestion::getSurveyId, survey.getId())
            );
            
            int sortOrder = 0;
            for (SatisfactionQuestion question : survey.getQuestions()) {
                question.setId(null);
                question.setSurveyId(survey.getId());
                question.setSortOrder(sortOrder++);
                question.setCreateTime(LocalDateTime.now());
                questionMapper.insert(question);
            }
        }
        
        return survey;
    }
    
    /**
     * 删除调查
     */
    @Transactional
    public void deleteSurvey(Long id) {
        // 删除答题明细
        List<SatisfactionResponse> responses = responseMapper.selectList(
            new LambdaQueryWrapper<SatisfactionResponse>().eq(SatisfactionResponse::getSurveyId, id)
        );
        for (SatisfactionResponse response : responses) {
            answerMapper.delete(
                new LambdaQueryWrapper<SatisfactionAnswer>().eq(SatisfactionAnswer::getResponseId, response.getId())
            );
        }
        
        // 删除答卷
        responseMapper.delete(
            new LambdaQueryWrapper<SatisfactionResponse>().eq(SatisfactionResponse::getSurveyId, id)
        );
        
        // 删除题目
        questionMapper.delete(
            new LambdaQueryWrapper<SatisfactionQuestion>().eq(SatisfactionQuestion::getSurveyId, id)
        );
        
        // 删除调查
        surveyMapper.deleteById(id);
    }
    
    /**
     * 发布调查
     */
    @Transactional
    public void publishSurvey(Long id, List<Map<String, Object>> targetUsers) {
        SatisfactionSurvey survey = surveyMapper.selectById(id);
        if (survey == null) {
            throw new RuntimeException("调查不存在");
        }
        
        // 检查是否配置了OA流程
        if (survey.getOaProcessKey() == null || survey.getOaProcessKey().isEmpty()) {
            throw new RuntimeException("请先配置关联的OA流程");
        }
        
        survey.setStatus(1); // 进行中
        survey.setUpdateTime(LocalDateTime.now());
        surveyMapper.updateById(survey);
        
        // 调用OA批量发起流程
        if (targetUsers != null && !targetUsers.isEmpty()) {
            int created = oaApiClient.batchStartProcess(
                survey.getOaProcessKey(),
                targetUsers,
                null
            );
            log.info("批量发起OA流程成功，创建{}个待办", created);
            
            if (created == 0) {
                throw new RuntimeException("OA流程发起失败，请检查OA系统配置");
            }
        }
    }
    
    /**
     * 结束调查
     */
    public void endSurvey(Long id) {
        SatisfactionSurvey survey = new SatisfactionSurvey();
        survey.setId(id);
        survey.setStatus(2); // 已结束
        survey.setUpdateTime(LocalDateTime.now());
        surveyMapper.updateById(survey);
    }
    
    // ==================== 员工填写 ====================
    
    /**
     * 获取员工可参与的调查列表
     */
    public List<SatisfactionSurvey> getActiveSurveys(Long employeeId) {
        // 查询进行中的调查
        List<SatisfactionSurvey> surveys = surveyMapper.selectList(
            new LambdaQueryWrapper<SatisfactionSurvey>()
                .eq(SatisfactionSurvey::getStatus, 1)
                .le(SatisfactionSurvey::getStartDate, LocalDate.now())
                .ge(SatisfactionSurvey::getEndDate, LocalDate.now())
        );
        
        // 过滤已参与的调查
        List<Long> participatedSurveyIds = responseMapper.selectList(
            new LambdaQueryWrapper<SatisfactionResponse>().eq(SatisfactionResponse::getEmployeeId, employeeId)
        ).stream().map(SatisfactionResponse::getSurveyId).collect(Collectors.toList());
        
        return surveys.stream()
            .filter(s -> !participatedSurveyIds.contains(s.getId()))
            .collect(Collectors.toList());
    }
    
    /**
     * 检查员工是否已参与调查
     */
    public boolean hasParticipated(Long surveyId, Long employeeId) {
        return responseMapper.selectCount(
            new LambdaQueryWrapper<SatisfactionResponse>()
                .eq(SatisfactionResponse::getSurveyId, surveyId)
                .eq(SatisfactionResponse::getEmployeeId, employeeId)
        ) > 0;
    }
    
    /**
     * 提交答卷
     */
    @Transactional
    public SatisfactionResponse submitResponse(SatisfactionResponse response) {
        SatisfactionSurvey survey = surveyMapper.selectById(response.getSurveyId());
        if (survey == null || survey.getStatus() != 1) {
            throw new RuntimeException("调查不存在或已结束");
        }
        
        // 匿名调查不保存员工信息
        if (survey.getIsAnonymous() == 1) {
            response.setEmployeeId(null);
            response.setEmployeeName(null);
        }
        
        response.setSubmitTime(LocalDateTime.now());
        responseMapper.insert(response);
        
        // 保存答题明细
        if (response.getAnswers() != null) {
            for (SatisfactionAnswer answer : response.getAnswers()) {
                answer.setResponseId(response.getId());
                answerMapper.insert(answer);
            }
        }
        
        // 完成OA待办（需要传入原始的employeeId，即使是匿名调查）
        Long originalEmployeeId = response.getEmployeeId();
        if (originalEmployeeId == null && response.getEmployeeName() != null) {
            // 尝试通过用户名查找用户ID
            SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, response.getEmployeeName())
            );
            if (user != null) {
                originalEmployeeId = user.getId();
            }
        }
        oaApiClient.completeExternalTodo("satisfaction_" + response.getSurveyId(), originalEmployeeId);
        
        return response;
    }
    
    // ==================== 统计分析 ====================
    
    /**
     * 按部门分析调查数据
     * @param surveyId 调查ID
     * @param deptId 部门ID(可选)
     * @param employeeName 员工姓名(可选)
     */
    public Map<String, Object> analyzeSurveyByDept(Long surveyId, Long deptId, String employeeName) {
        Map<String, Object> result = new HashMap<>();
        
        SatisfactionSurvey survey = surveyMapper.selectById(surveyId);
        if (survey == null) {
            throw new RuntimeException("调查不存在");
        }
        result.put("survey", survey);
        
        // 查询符合条件的答卷
        LambdaQueryWrapper<SatisfactionResponse> responseWrapper = new LambdaQueryWrapper<>();
        responseWrapper.eq(SatisfactionResponse::getSurveyId, surveyId);
        if (deptId != null) {
            responseWrapper.eq(SatisfactionResponse::getDeptId, deptId);
        }
        if (employeeName != null && !employeeName.isEmpty()) {
            responseWrapper.like(SatisfactionResponse::getEmployeeName, employeeName);
        }
        List<SatisfactionResponse> responses = responseMapper.selectList(responseWrapper);
        result.put("totalResponses", responses.size());
        
        // 获取所有题目
        List<SatisfactionQuestion> questions = questionMapper.selectList(
            new LambdaQueryWrapper<SatisfactionQuestion>()
                .eq(SatisfactionQuestion::getSurveyId, surveyId)
                .orderByAsc(SatisfactionQuestion::getSortOrder)
        );
        result.put("questions", questions);
        
        // 按部门分组统计
        Map<String, List<SatisfactionResponse>> deptGroups = responses.stream()
            .collect(Collectors.groupingBy(r -> r.getDeptName() != null ? r.getDeptName() : "未知部门"));
        
        List<Map<String, Object>> deptStats = new ArrayList<>();
        for (Map.Entry<String, List<SatisfactionResponse>> entry : deptGroups.entrySet()) {
            Map<String, Object> deptStat = new HashMap<>();
            deptStat.put("deptName", entry.getKey());
            deptStat.put("responseCount", entry.getValue().size());
            
            // 获取该部门的所有答卷ID
            List<Long> responseIds = entry.getValue().stream()
                .map(SatisfactionResponse::getId)
                .collect(Collectors.toList());
            
            // 统计每道题目
            List<Map<String, Object>> questionAnalysis = new ArrayList<>();
            for (SatisfactionQuestion question : questions) {
                Map<String, Object> qAnalysis = new HashMap<>();
                qAnalysis.put("questionId", question.getId());
                qAnalysis.put("questionText", question.getQuestionText());
                qAnalysis.put("questionType", question.getQuestionType());
                
                if (responseIds.isEmpty()) {
                    qAnalysis.put("answerCount", 0);
                    questionAnalysis.add(qAnalysis);
                    continue;
                }
                
                // 获取该部门对该题的所有答案
                List<SatisfactionAnswer> answers = answerMapper.selectList(
                    new LambdaQueryWrapper<SatisfactionAnswer>()
                        .eq(SatisfactionAnswer::getQuestionId, question.getId())
                        .in(SatisfactionAnswer::getResponseId, responseIds)
                );
                qAnalysis.put("answerCount", answers.size());
                
                if ("rating".equals(question.getQuestionType())) {
                    // 评分题：计算平均分、最高分、最低分
                    List<Double> scores = answers.stream()
                        .map(a -> {
                            try { return Double.parseDouble(a.getAnswerValue()); }
                            catch (Exception e) { return 0.0; }
                        })
                        .filter(s -> s > 0)
                        .collect(Collectors.toList());
                    
                    if (!scores.isEmpty()) {
                        double avg = scores.stream().mapToDouble(d -> d).average().orElse(0);
                        double max = scores.stream().mapToDouble(d -> d).max().orElse(0);
                        double min = scores.stream().mapToDouble(d -> d).min().orElse(0);
                        qAnalysis.put("avgScore", Math.round(avg * 10) / 10.0);
                        qAnalysis.put("maxScore", max);
                        qAnalysis.put("minScore", min);
                    } else {
                        qAnalysis.put("avgScore", 0);
                        qAnalysis.put("maxScore", 0);
                        qAnalysis.put("minScore", 0);
                    }
                } else if ("radio".equals(question.getQuestionType()) || "checkbox".equals(question.getQuestionType())) {
                    // 选择题：统计各选项数量
                    Map<String, Long> optionCounts = answers.stream()
                        .flatMap(a -> {
                            try {
                                List<String> values = objectMapper.readValue(
                                    a.getAnswerValue().startsWith("[") ? a.getAnswerValue() : "[\"" + a.getAnswerValue() + "\"]",
                                    new TypeReference<List<String>>() {}
                                );
                                return values.stream();
                            } catch (Exception e) {
                                return java.util.stream.Stream.of(a.getAnswerValue());
                            }
                        })
                        .collect(Collectors.groupingBy(v -> v, Collectors.counting()));
                    qAnalysis.put("optionCounts", optionCounts);
                } else if ("text".equals(question.getQuestionType())) {
                    // 文本题：收集所有回答（建议内容）
                    List<Map<String, Object>> textAnswers = new ArrayList<>();
                    for (SatisfactionAnswer answer : answers) {
                        if (answer.getAnswerValue() != null && !answer.getAnswerValue().trim().isEmpty()) {
                            Map<String, Object> textAnswer = new HashMap<>();
                            textAnswer.put("content", answer.getAnswerValue());
                            // 尝试找到对应的员工信息
                            SatisfactionResponse resp = entry.getValue().stream()
                                .filter(r -> r.getId().equals(answer.getResponseId()))
                                .findFirst().orElse(null);
                            if (resp != null) {
                                textAnswer.put("employeeName", resp.getEmployeeName());
                            }
                            textAnswers.add(textAnswer);
                        }
                    }
                    qAnalysis.put("textAnswers", textAnswers);
                }
                
                questionAnalysis.add(qAnalysis);
            }
            deptStat.put("questionAnalysis", questionAnalysis);
            deptStats.add(deptStat);
        }
        
        result.put("deptStats", deptStats);
        
        // 获取所有部门列表（供筛选使用）
        List<String> allDepts = responseMapper.selectList(
            new LambdaQueryWrapper<SatisfactionResponse>()
                .eq(SatisfactionResponse::getSurveyId, surveyId)
                .select(SatisfactionResponse::getDeptName)
                .groupBy(SatisfactionResponse::getDeptName)
        ).stream()
            .map(SatisfactionResponse::getDeptName)
            .filter(Objects::nonNull)
            .distinct()
            .sorted()
            .collect(Collectors.toList());
        result.put("allDepts", allDepts);
        
        return result;
    }
    
    /**
     * 获取调查统计数据
     */
    public Map<String, Object> getSurveyStats(Long surveyId) {
        Map<String, Object> stats = new HashMap<>();
        
        SatisfactionSurvey survey = surveyMapper.selectById(surveyId);
        stats.put("survey", survey);
        
        // 答卷数量
        Long responseCount = responseMapper.selectCount(
            new LambdaQueryWrapper<SatisfactionResponse>().eq(SatisfactionResponse::getSurveyId, surveyId)
        );
        stats.put("responseCount", responseCount);
        
        // 题目统计
        List<SatisfactionQuestion> questions = questionMapper.selectList(
            new LambdaQueryWrapper<SatisfactionQuestion>()
                .eq(SatisfactionQuestion::getSurveyId, surveyId)
                .orderByAsc(SatisfactionQuestion::getSortOrder)
        );
        
        List<Map<String, Object>> questionStats = new ArrayList<>();
        for (SatisfactionQuestion question : questions) {
            Map<String, Object> qStats = new HashMap<>();
            qStats.put("question", question);
            
            // 获取该题目的所有答案
            List<SatisfactionAnswer> answers = answerMapper.selectList(
                new LambdaQueryWrapper<SatisfactionAnswer>().eq(SatisfactionAnswer::getQuestionId, question.getId())
            );
            
            if ("rating".equals(question.getQuestionType())) {
                // 评分题统计平均分
                double avgScore = answers.stream()
                    .mapToDouble(a -> {
                        try { return Double.parseDouble(a.getAnswerValue()); } 
                        catch (Exception e) { return 0; }
                    })
                    .average().orElse(0);
                qStats.put("avgScore", Math.round(avgScore * 10) / 10.0);
            } else if ("radio".equals(question.getQuestionType()) || "checkbox".equals(question.getQuestionType())) {
                // 选择题统计各选项数量
                Map<String, Long> optionCounts = answers.stream()
                    .flatMap(a -> {
                        try {
                            List<String> values = objectMapper.readValue(
                                a.getAnswerValue().startsWith("[") ? a.getAnswerValue() : "[\"" + a.getAnswerValue() + "\"]",
                                new TypeReference<List<String>>() {}
                            );
                            return values.stream();
                        } catch (Exception e) {
                            return java.util.stream.Stream.of(a.getAnswerValue());
                        }
                    })
                    .collect(Collectors.groupingBy(v -> v, Collectors.counting()));
                qStats.put("optionCounts", optionCounts);
            }
            
            qStats.put("answerCount", answers.size());
            questionStats.add(qStats);
        }
        stats.put("questionStats", questionStats);
        
        return stats;
    }
    
    // ==================== OA流程数据分析 ====================
    
    /**
     * 从OA获取满意度调查流程实例数据并按部门分析
     * @param processKey OA流程标识
     * @param deptName 部门名称筛选（可选）
     * @param employeeName 员工姓名筛选（可选）
     */
    public Map<String, Object> analyzeOaSurveyByDept(String processKey, String deptName, String employeeName) {
        Map<String, Object> result = new HashMap<>();
        
        // 从OA获取所有流程实例（不限制状态，因为不同状态都可能有表单数据）
        List<Map<String, Object>> instances = oaApiClient.getProcessInstances(processKey, null);
        
        if (instances.isEmpty()) {
            result.put("totalResponses", 0);
            result.put("deptStats", new ArrayList<>());
            result.put("allDepts", new ArrayList<>());
            return result;
        }
        
        // 获取表单定义
        Map<String, Object> formDef = oaApiClient.getProcessFormDefinition(processKey);
        result.put("formDefinition", formDef);
        
        // 筛选数据：只保留有表单数据的实例
        List<Map<String, Object>> filteredInstances = instances.stream()
            .filter(inst -> {
                // 首先检查是否有表单数据
                @SuppressWarnings("unchecked")
                Map<String, Object> formData = (Map<String, Object>) inst.get("formData");
                if (formData == null || formData.isEmpty()) {
                    return false;
                }
                
                if (deptName != null && !deptName.isEmpty()) {
                    String dept = (String) inst.get("deptName");
                    if (dept == null || !dept.contains(deptName)) {
                        return false;
                    }
                }
                if (employeeName != null && !employeeName.isEmpty()) {
                    String name = (String) inst.get("startUserName");
                    if (name == null || !name.contains(employeeName)) {
                        return false;
                    }
                }
                return true;
            })
            .collect(Collectors.toList());
        
        result.put("totalResponses", filteredInstances.size());
        
        // 获取所有部门列表
        List<String> allDepts = instances.stream()
            .map(inst -> (String) inst.get("deptName"))
            .filter(Objects::nonNull)
            .distinct()
            .sorted()
            .collect(Collectors.toList());
        result.put("allDepts", allDepts);
        
        // 按部门分组
        Map<String, List<Map<String, Object>>> deptGroups = filteredInstances.stream()
            .collect(Collectors.groupingBy(inst -> {
                String dept = (String) inst.get("deptName");
                return dept != null ? dept : "未知部门";
            }));
        
        // 分析每个部门的数据
        List<Map<String, Object>> deptStats = new ArrayList<>();
        for (Map.Entry<String, List<Map<String, Object>>> entry : deptGroups.entrySet()) {
            Map<String, Object> deptStat = new HashMap<>();
            deptStat.put("deptName", entry.getKey());
            deptStat.put("responseCount", entry.getValue().size());
            
            // 收集该部门所有表单数据
            List<Map<String, Object>> deptFormDataList = entry.getValue().stream()
                .map(inst -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> formData = (Map<String, Object>) inst.get("formData");
                    Map<String, Object> dataWithUser = new HashMap<>(formData != null ? formData : Collections.emptyMap());
                    dataWithUser.put("_employeeName", inst.get("startUserName"));
                    dataWithUser.put("_submitTime", inst.get("endTime"));
                    return dataWithUser;
                })
                .collect(Collectors.toList());
            
            // 分析各字段
            Map<String, Object> fieldAnalysis = analyzeFormFields(deptFormDataList);
            deptStat.put("fieldAnalysis", fieldAnalysis);
            
            deptStats.add(deptStat);
        }
        
        result.put("deptStats", deptStats);
        
        return result;
    }
    
    /**
     * 分析表单字段数据
     */
    private Map<String, Object> analyzeFormFields(List<Map<String, Object>> formDataList) {
        if (formDataList.isEmpty()) {
            return Collections.emptyMap();
        }
        
        Map<String, Object> analysis = new HashMap<>();
        
        // 获取第一条数据的所有字段作为分析基础
        Set<String> allFields = new HashSet<>();
        for (Map<String, Object> formData : formDataList) {
            allFields.addAll(formData.keySet());
        }
        // 排除内部字段
        allFields.removeIf(f -> f.startsWith("_"));
        
        for (String field : allFields) {
            Map<String, Object> fieldStat = new HashMap<>();
            fieldStat.put("fieldName", field);
            
            // 收集该字段的所有值
            List<Object> values = formDataList.stream()
                .map(fd -> fd.get(field))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
            
            fieldStat.put("answerCount", values.size());
            
            if (values.isEmpty()) {
                analysis.put(field, fieldStat);
                continue;
            }
            
            // 判断字段类型并分析
            Object firstValue = values.get(0);
            if (firstValue instanceof Number) {
                // 数字类型（评分）
                List<Double> numValues = values.stream()
                    .map(v -> ((Number) v).doubleValue())
                    .collect(Collectors.toList());
                
                double avg = numValues.stream().mapToDouble(d -> d).average().orElse(0);
                double max = numValues.stream().mapToDouble(d -> d).max().orElse(0);
                double min = numValues.stream().mapToDouble(d -> d).min().orElse(0);
                
                fieldStat.put("type", "rating");
                fieldStat.put("avgScore", Math.round(avg * 10) / 10.0);
                fieldStat.put("maxScore", max);
                fieldStat.put("minScore", min);
            } else if (firstValue instanceof List) {
                // 多选类型
                Map<String, Long> optionCounts = values.stream()
                    .flatMap(v -> ((List<?>) v).stream())
                    .map(Object::toString)
                    .collect(Collectors.groupingBy(v -> v, Collectors.counting()));
                
                fieldStat.put("type", "checkbox");
                fieldStat.put("optionCounts", optionCounts);
            } else {
                // 文本或单选类型
                String strValue = firstValue.toString();
                
                // 尝试判断是否为选择题（多个相同的短文本）
                Map<String, Long> valueCounts = values.stream()
                    .map(Object::toString)
                    .collect(Collectors.groupingBy(v -> v, Collectors.counting()));
                
                if (valueCounts.size() <= 10 && strValue.length() < 50) {
                    // 可能是单选题
                    fieldStat.put("type", "radio");
                    fieldStat.put("optionCounts", valueCounts);
                } else {
                    // 文本题
                    fieldStat.put("type", "text");
                    List<Map<String, Object>> textAnswers = new ArrayList<>();
                    for (Map<String, Object> formData : formDataList) {
                        Object val = formData.get(field);
                        if (val != null && !val.toString().trim().isEmpty()) {
                            Map<String, Object> textAnswer = new HashMap<>();
                            textAnswer.put("content", val.toString());
                            textAnswer.put("employeeName", formData.get("_employeeName"));
                            textAnswers.add(textAnswer);
                        }
                    }
                    fieldStat.put("textAnswers", textAnswers);
                }
            }
            
            analysis.put(field, fieldStat);
        }
        
        return analysis;
    }
    
    /**
     * 从OA获取满意度调查明细数据
     * @param processKey OA流程标识
     * @param deptName 部门名称筛选（可选）
     * @param employeeName 员工姓名筛选（可选）
     * @param startDate 开始日期筛选（可选）
     * @param endDate 结束日期筛选（可选）
     */
    public Map<String, Object> getOaSurveyDetail(String processKey, String deptName, String employeeName, 
            String startDate, String endDate, int page, int size) {
        Map<String, Object> result = new HashMap<>();
        
        // 从OA获取所有流程实例
        List<Map<String, Object>> instances = oaApiClient.getProcessInstances(processKey, null);
        
        if (instances.isEmpty()) {
            result.put("instances", new ArrayList<>());
            result.put("allDepts", new ArrayList<>());
            result.put("total", 0);
            return result;
        }
        
        // 获取表单定义（只在第一页时返回）
        if (page == 1) {
            Map<String, Object> formDef = oaApiClient.getProcessFormDefinition(processKey);
            result.put("formDefinition", formDef);
        }
        
        // 筛选数据：只保留有表单数据的实例
        List<Map<String, Object>> filteredInstances = instances.stream()
            .filter(inst -> {
                @SuppressWarnings("unchecked")
                Map<String, Object> formData = (Map<String, Object>) inst.get("formData");
                if (formData == null || formData.isEmpty()) {
                    return false;
                }
                
                if (deptName != null && !deptName.isEmpty()) {
                    String dept = (String) inst.get("deptName");
                    if (dept == null || !dept.contains(deptName)) {
                        return false;
                    }
                }
                if (employeeName != null && !employeeName.isEmpty()) {
                    String name = (String) inst.get("startUserName");
                    if (name == null || !name.contains(employeeName)) {
                        return false;
                    }
                }
                // 根据日期筛选（使用流程结束时间）
                String endTime = (String) inst.get("endTime");
                if (endTime != null) {
                    if (startDate != null && !startDate.isEmpty()) {
                        if (endTime.compareTo(startDate) < 0) {
                            return false;
                        }
                    }
                    if (endDate != null && !endDate.isEmpty()) {
                        if (endTime.compareTo(endDate + "T23:59:59") > 0) {
                            return false;
                        }
                    }
                }
                return true;
            })
            .collect(Collectors.toList());
        
        // 获取所有部门列表（只在第一页时返回）
        if (page == 1) {
            List<String> allDepts = instances.stream()
                .map(inst -> (String) inst.get("deptName"))
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
            result.put("allDepts", allDepts);
        }
        
        // 分页处理
        int total = filteredInstances.size();
        int fromIndex = (page - 1) * size;
        int toIndex = Math.min(fromIndex + size, total);
        
        List<Map<String, Object>> pagedInstances = fromIndex < total 
            ? filteredInstances.subList(fromIndex, toIndex) 
            : new ArrayList<>();
        
        result.put("instances", pagedInstances);
        result.put("total", total);
        result.put("page", page);
        result.put("size", size);
        
        return result;
    }
    
    /**
     * 获取OA部门列表（带排序信息）
     */
    public List<Map<String, Object>> getOaDepts() {
        try {
            return oaApiClient.getOaDeptTree();
        } catch (Exception e) {
            throw new RuntimeException("获取OA部门列表失败: " + e.getMessage());
        }
    }
}
