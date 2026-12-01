-- ---------- 错题表：系统的核心数据 ----------
CREATE TABLE IF NOT EXISTS wrong_question (
  id                 BIGINT       NOT NULL AUTO_INCREMENT,
  user_id            BIGINT       NOT NULL,                    -- 错题属于哪个学生
  knowledge_node_id  BIGINT       NOT NULL,                    -- 关联知识点节点ID（必须是叶子节点）
  subject            VARCHAR(50)  NOT NULL COMMENT '学科名称（冗余，如“数学”）',
  stage              VARCHAR(20)  NOT NULL COMMENT '学段标识（冗余，如“university”）',
  question_type      VARCHAR(30)  NOT NULL DEFAULT '解答题' COMMENT '题型',
  difficulty         TINYINT      NOT NULL DEFAULT 3 COMMENT '难度 1-5',
  content            TEXT         NOT NULL COMMENT '题目内容',
  my_answer          TEXT         DEFAULT NULL COMMENT '我的答案',
  correct_answer     TEXT         DEFAULT NULL COMMENT '正确答案',
  error_reason       TEXT         DEFAULT NULL COMMENT '错因描述',
  ai_analysis        TEXT         DEFAULT NULL COMMENT 'AI 错因分析',
  ai_solution        TEXT         DEFAULT NULL COMMENT 'AI 解题思路',
  ai_status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'AI 分析状态：PENDING/PROCESSING/SUCCESS/FAILED',
  mastery_status     VARCHAR(20)  NOT NULL DEFAULT 'UNMASTERED' COMMENT 'UNMASTERED/VAGUE/MASTERED',
  review_stage       INT          NOT NULL DEFAULT 0 COMMENT '间隔重复阶段',
  streak             INT          NOT NULL DEFAULT 0 COMMENT '连续记住次数',
  review_count       INT          NOT NULL DEFAULT 0,
  correct_count      INT          NOT NULL DEFAULT 0,
  wrong_count        INT          NOT NULL DEFAULT 0,
  next_review_time   DATETIME     DEFAULT NULL,
  last_review_time   DATETIME     DEFAULT NULL,
  create_time        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted            TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_q_user_time (user_id, create_time),
  KEY idx_q_user_review (user_id, next_review_time),
  KEY idx_q_user_node (user_id, knowledge_node_id),          -- 替代原来的 idx_q_user_point
  KEY idx_subject_stage (subject, stage),                    -- 新增：按学科+学段快速筛选
  KEY idx_knowledge_node (knowledge_node_id)                 -- 新增：按知识点查询
) ENGINE = InnoDB COMMENT ='错题本';