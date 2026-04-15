-- 员工满意度调查功能数据库表

-- 1. 满意度调查表
CREATE TABLE IF NOT EXISTS satisfaction_survey (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    title VARCHAR(200) NOT NULL COMMENT '调查标题',
    description TEXT COMMENT '调查描述',
    start_date DATE COMMENT '开始日期',
    end_date DATE COMMENT '结束日期',
    status TINYINT DEFAULT 0 COMMENT '状态: 0-草稿, 1-进行中, 2-已结束',
    is_anonymous TINYINT DEFAULT 1 COMMENT '是否匿名: 0-否, 1-是',
    target_type VARCHAR(50) DEFAULT 'all' COMMENT '调查对象: all-全员, dept-部门, custom-自定义',
    target_ids TEXT COMMENT '调查对象ID列表(JSON数组)',
    creator_id BIGINT COMMENT '创建人ID',
    creator_name VARCHAR(50) COMMENT '创建人姓名',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_status (status),
    INDEX idx_creator (creator_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='满意度调查表';

-- 2. 调查题目表
CREATE TABLE IF NOT EXISTS satisfaction_question (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    survey_id BIGINT NOT NULL COMMENT '调查ID',
    question_text TEXT NOT NULL COMMENT '题目内容',
    question_type VARCHAR(20) NOT NULL COMMENT '题目类型: radio-单选, checkbox-多选, rating-评分, text-文本',
    options TEXT COMMENT '选项列表(JSON数组)',
    is_required TINYINT DEFAULT 1 COMMENT '是否必填: 0-否, 1-是',
    sort_order INT DEFAULT 0 COMMENT '排序顺序',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_survey (survey_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='调查题目表';

-- 3. 答卷记录表
CREATE TABLE IF NOT EXISTS satisfaction_response (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    survey_id BIGINT NOT NULL COMMENT '调查ID',
    employee_id BIGINT COMMENT '员工ID(匿名时为NULL)',
    employee_name VARCHAR(50) COMMENT '员工姓名',
    dept_id BIGINT COMMENT '部门ID',
    dept_name VARCHAR(100) COMMENT '部门名称',
    submit_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    INDEX idx_survey (survey_id),
    INDEX idx_employee (employee_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='答卷记录表';

-- 4. 答题明细表
CREATE TABLE IF NOT EXISTS satisfaction_answer (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    response_id BIGINT NOT NULL COMMENT '答卷ID',
    question_id BIGINT NOT NULL COMMENT '题目ID',
    answer_value TEXT COMMENT '答案内容',
    INDEX idx_response (response_id),
    INDEX idx_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='答题明细表';
