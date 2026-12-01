CREATE TABLE IF NOT EXISTS tag (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  user_id     BIGINT      NOT NULL,              -- 标签属于哪个用户
  name        VARCHAR(30) NOT NULL,
  color       VARCHAR(20) DEFAULT '#6366f1',
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_tag_user_name (user_id, name)    -- 同一用户内标签名不重复
) ENGINE = InnoDB COMMENT ='错题标签（用户级）';