// Package model 定义待办事项模块的数据对象与出入参结构。
package model

import "time"

// TodoItem 待办事项持久化实体，对应表 todo_item。
type TodoItem struct {
	ID          int64
	TenantID    string
	CreatorID   string
	Title       string
	Description string
	RequestID   string
	IsDeleted   int8
	GmtCreate   time.Time
	GmtModified time.Time
	Version     int32
}

// CreateTodoRequest 新增待办事项的服务层入参。
type CreateTodoRequest struct {
	Title       string
	Description string
	RequestID   string
	TenantID    string
	CreatorID   string
}

// CreateTodoResponse 新增待办事项的服务层出参。
type CreateTodoResponse struct {
	TodoID      int64
	Title       string
	Description string
	GmtCreate   time.Time
}
