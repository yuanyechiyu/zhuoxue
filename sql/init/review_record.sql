CREATE TABLE IF NOT EXISTS review_record (
  id                BIGINT      NOT NULL AUTO_INCREMENT,
  user_id           BIGINT      NOT NULL,
  question_id       BIGINT      NOT NULL,
  result            VARCHAR(20) NOT NULL COMMENT 'REMEMBER/VAGUE/FORGET', -- 复习反馈：记得/模糊/忘记
  mastery_before    VARCHAR(20) DEFAULT NULL,      -- 复习前的掌握状态
  mastery_after     VARCHAR(20) DEFAULT NULL,      -- 复习后的掌握状态
  remark            VARCHAR(255) DEFAULT NULL,
  review_time       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  next_review_time  DATETIME    DEFAULT NULL,      -- 这次复习算出的下次复习时间
  PRIMARY KEY (id),
  KEY idx_rr_user_time (user_id, review_time),
  KEY idx_rr_question (question_id)
) ENGINE = InnoDB COMMENT ='复习记录';