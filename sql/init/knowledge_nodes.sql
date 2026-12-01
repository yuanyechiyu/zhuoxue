CREATE TABLE knowledge_nodes (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '节点唯一ID',
    user_id     BIGINT NOT NULL DEFAULT 0 COMMENT '用户ID，0表示系统默认',
    parent_id   BIGINT NOT NULL DEFAULT 0 COMMENT '父节点ID，0表示根节点',
    stage       VARCHAR(20) NOT NULL COMMENT '学段标识，如 小学、初中、高中、大学、成人/职业',
    subject     VARCHAR(50) NOT NULL COMMENT '学科名称,如“数学”“物理”',
    name        VARCHAR(200) NOT NULL COMMENT '节点名称，如“极限的定义”',
    level       TINYINT NOT NULL COMMENT '层级：1=学科，2=章/单元，3=知识点（叶子节点）',
    created_time  TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    
    -- 唯一约束：同一学段同一父节点下不能重名
    UNIQUE KEY uk_stage_parent_name (user_id, stage, parent_id, name),
    
    -- 索引：按学段+学科快速查询
    INDEX idx_stage_subject (stage, subject),
    
    -- 索引：按父节点查询子节点
    INDEX idx_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点节点表';