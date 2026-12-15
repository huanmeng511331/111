-- 待办事项表 todo_item（系分 5.1.1.1）
CREATE TABLE IF NOT EXISTS todo_item (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '系统自增主键',
    tenant_id VARCHAR(64) NOT NULL DEFAULT '' COMMENT '租户标识，多租户隔离键',
    creator_id VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建人标识（内部用户工号/ID）',
    title VARCHAR(128) NOT NULL DEFAULT '' COMMENT '事项名称',
    description VARCHAR(1024) NOT NULL DEFAULT '' COMMENT '事项描述，允许为空串',
    request_id VARCHAR(64) NOT NULL DEFAULT '' COMMENT '请求追踪ID，用于日志与监控关联',
    is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0 未删除，1 已删除',
    gmt_create DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    gmt_modified DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '修改时间，由应用层维护',
    version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号，本期写入初始值 0，为后续编辑预留',
    PRIMARY KEY (id),
    KEY idx_todo_item_tenant_creator_time (tenant_id, creator_id, gmt_create)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='待办事项表';
