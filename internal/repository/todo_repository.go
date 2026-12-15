// Package repository 定义待办事项数据访问接口及 MySQL 实现。
package repository

import (
	"context"
	"database/sql"
	"fmt"

	"todo-service/internal/model"
)

// TodoRepository 待办事项仓储接口。
type TodoRepository interface {
	Insert(ctx context.Context, item *model.TodoItem) (int64, error)
}

// MySQLTodoRepository 基于 MySQL 的待办事项仓储实现。
type MySQLTodoRepository struct {
	db *sql.DB
}

// NewMySQLTodoRepository 创建 MySQL 仓储实例。
func NewMySQLTodoRepository(db *sql.DB) *MySQLTodoRepository {
	return &MySQLTodoRepository{db: db}
}

// insertTodoItemSQL 待办事项插入语句，全部使用占位符防止 SQL 注入。
const insertTodoItemSQL = `INSERT INTO todo_item
    (tenant_id, creator_id, title, description, request_id, is_deleted, gmt_create, gmt_modified, version)
VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)`

// Insert 插入一条待办事项记录并返回数据库自增 ID。
func (r *MySQLTodoRepository) Insert(ctx context.Context, item *model.TodoItem) (int64, error) {
	result, err := r.db.ExecContext(ctx, insertTodoItemSQL,
		item.TenantID,
		item.CreatorID,
		item.Title,
		item.Description,
		item.RequestID,
		item.IsDeleted,
		item.GmtCreate,
		item.GmtModified,
		item.Version,
	)
	if err != nil {
		return 0, fmt.Errorf("insert todo_item failed: %w", err)
	}
	id, err := result.LastInsertId()
	if err != nil {
		return 0, fmt.Errorf("get last insert id failed: %w", err)
	}
	return id, nil
}
