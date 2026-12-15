// Package service 实现待办事项的业务规则与持久化编排。
package service

import (
	"context"
	"crypto/rand"
	"encoding/hex"
	"strings"
	"time"
	"unicode/utf8"

	"todo-service/internal/errcode"
	"todo-service/internal/metrics"
	"todo-service/internal/model"
	"todo-service/internal/repository"
)

// 业务规则常量。
const (
	MaxTitleLength       = 128
	MaxDescriptionLength = 1024
	MaxRequestIDLength   = 64
	isDeletedNo          = 0
	initialVersion       = 0
)

// TodoService 待办事项服务接口。
type TodoService interface {
	CreateTodo(ctx context.Context, req *model.CreateTodoRequest) (*model.CreateTodoResponse, error)
}

// TodoServiceImpl 待办事项服务实现。
type TodoServiceImpl struct {
	repo    repository.TodoRepository
	now     func() time.Time
	metrics *metrics.Registry
}

// NewTodoService 创建待办事项服务实例。
func NewTodoService(repo repository.TodoRepository, registries ...*metrics.Registry) *TodoServiceImpl {
	svc := &TodoServiceImpl{repo: repo, now: time.Now}
	if len(registries) > 0 {
		svc.metrics = registries[0]
	}
	return svc
}

// CreateTodo 校验入参、填充审计字段并持久化待办事项。
func (s *TodoServiceImpl) CreateTodo(ctx context.Context, req *model.CreateTodoRequest) (*model.CreateTodoResponse, error) {
	if req == nil {
		return nil, errcode.ParamInvalidError()
	}
	if strings.TrimSpace(req.TenantID) == "" || strings.TrimSpace(req.CreatorID) == "" {
		return nil, errcode.UnauthorizedError()
	}

	title := strings.TrimSpace(req.Title)
	if title == "" || utf8.RuneCountInString(title) > MaxTitleLength {
		return nil, errcode.TitleInvalidError()
	}

	description := strings.TrimSpace(req.Description)
	if utf8.RuneCountInString(description) > MaxDescriptionLength {
		return nil, errcode.DescriptionTooLongError()
	}

	requestID := strings.TrimSpace(req.RequestID)
	if requestID == "" {
		requestID = generateRequestID()
	} else if utf8.RuneCountInString(requestID) > MaxRequestIDLength {
		requestID = truncateRunes(requestID, MaxRequestIDLength)
	}

	now := s.now()
	item := &model.TodoItem{
		TenantID:    req.TenantID,
		CreatorID:   req.CreatorID,
		Title:       title,
		Description: description,
		RequestID:   requestID,
		IsDeleted:   isDeletedNo,
		GmtCreate:   now,
		GmtModified: now,
		Version:     initialVersion,
	}

	started := time.Now()
	id, err := s.repo.Insert(ctx, item)
	s.metrics.ObserveDBDuration(time.Since(started))
	if err != nil {
		s.metrics.IncDBInsert(false)
		// 保留仓储根因供上层记录日志，对外仍只暴露 TODO_005 与通用提示。
		return nil, errcode.InternalErrorWithCause(err)
	}
	s.metrics.IncDBInsert(true)

	return &model.CreateTodoResponse{
		TodoID:      id,
		Title:       title,
		Description: description,
		GmtCreate:   now,
	}, nil
}

// generateRequestID 生成服务端请求追踪 ID（UUID 形态，去除连字符后截断至 32 位）。
func generateRequestID() string {
	buf := make([]byte, 16)
	if _, err := rand.Read(buf); err != nil {
		return time.Now().Format("20060102150405000000000")
	}
	return hex.EncodeToString(buf)
}

// truncateRunes 按字符数截断字符串，避免截断 Unicode 字符。
func truncateRunes(s string, max int) string {
	runes := []rune(s)
	if len(runes) <= max {
		return s
	}
	return string(runes[:max])
}
