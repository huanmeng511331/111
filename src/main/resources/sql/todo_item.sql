-- ----------------------------------------------------------------------------
-- 待办事项表 todo_item
-- 模块：todo（待办事项管理）；需求：1215对话创建任务-多仓（最小闭环：仅创建）
-- 命名遵循数据库规约：表/字段小写下划线、模块前缀 todo_、单数名词、无外键/触发器
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS todo_item (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '系统自增主键',
    name         VARCHAR(64)  NOT NULL COMMENT '事项名称，长度1~64字符',
    description  VARCHAR(512) NULL COMMENT '事项描述，选填，长度0~512字符',
    user_id      VARCHAR(64)  NOT NULL COMMENT '归属用户标识，来自登录态，内部用户唯一编号',
    is_deleted   TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0-未删除，1-已删除（本期仅创建恒为0，为后续删除功能预留语义）',
    gmt_create   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    gmt_modified DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '修改时间',
    CONSTRAINT pk_todo_item_id PRIMARY KEY (id),
    KEY idx_todo_item_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '待办事项表';
