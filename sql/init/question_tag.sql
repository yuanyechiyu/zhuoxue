CREATE TABLE IF NOT EXISTS question_tag (
  id          BIGINT NOT NULL AUTO_INCREMENT,
  question_id BIGINT NOT NULL,                   -- 哪道题
  tag_id      BIGINT NOT NULL,                   -- 贴了哪个标签
  PRIMARY KEY (id),
  UNIQUE KEY uk_question_tag (question_id, tag_id),
  KEY idx_qt_tag (tag_id)
) ENGINE = InnoDB COMMENT ='错题-标签关联';
