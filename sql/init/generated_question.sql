CREATE TABLE IF NOT EXISTS generated_question (
  id                  BIGINT       NOT NULL AUTO_INCREMENT,
  user_id             BIGINT       NOT NULL,
  source_question_id  BIGINT       DEFAULT NULL,      -- 由哪道错题「举一反三」而来
  knowledge_node_id   BIGINT       NOT NULL,           -- 关联知识点节点ID（叶子节点）
  subject             VARCHAR(50)  NOT NULL COMMENT '学科名称（冗余）',
  stage               VARCHAR(20)  NOT NULL COMMENT '学段标识（冗余）',
  question_type       VARCHAR(30)  DEFAULT NULL,
  difficulty          TINYINT      DEFAULT 3,
  content             TEXT         NOT NULL,           -- 生成的题目内容
  answer              TEXT         DEFAULT NULL,       -- 参考答案
  analysis            TEXT         DEFAULT NULL,       -- 解析
  verified            TINYINT      NOT NULL DEFAULT 0, -- 答案是否通过了 AI 自校验
  verify_note         VARCHAR(500) DEFAULT NULL,       -- 校验说明
  create_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_gq_user_time (user_id, create_time),
  KEY idx_gq_user_node (user_id, knowledge_node_id),   -- 按用户+知识点查询
  KEY idx_subject_stage (subject, stage),              -- 按学科+学段筛选
  KEY idx_knowledge_node (knowledge_node_id)           -- 按知识点查询
) ENGINE = InnoDB COMMENT ='AI 生成变式题';