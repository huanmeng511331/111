package service

import (
	"context"
	"errors"
	"strings"
	"testing"
	"time"

	"todo-service/internal/errcode"
	"todo-service/internal/model"
)

// stubRepository 内存桩实现，记录插入参数。
type stubRepository struct {
	inserted []*model.TodoItem
	id       int64
	err      error
}

func (s *stubRepository) Insert(ctx context.Context, item *model.TodoItem) (int64, error) {
	if s.err != nil {
		return 0, s.err
	}
	s.inserted = append(s.inserted, item)
	return s.id, nil
}

func newServiceWithStub(repo *stubRepository) *TodoServiceImpl {
	svc := NewTodoService(repo)
	svc.now = func() time.Time { return time.Date(2026, 12, 15, 10, 0, 0, 0, time.UTC) }
	return svc
}

func TestCreateTodo_ValidRequest(t *testing.T) {
	repo := &stubRepository{id: 10001}
	svc := newServiceWithStub(repo)

	resp, err := svc.CreateTodo(context.Background(), &model.CreateTodoRequest{
		Title:       "  准备周会材料  ",
		Description: " 整理本周进展 ",
		RequestID:   "req-001",
		TenantID:    "t1",
		CreatorID:   "u1",
	})

	if err != nil {
		t.Fatalf("unexpected error: %v", err)
	}
	if resp.TodoID != 10001 || resp.Title != "准备周会材料" || resp.Description != "整理本周进展" {
		t.Fatalf("unexpected resp: %+v", resp)
	}
	if len(repo.inserted) != 1 {
		t.Fatalf("expected 1 insert, got %d", len(repo.inserted))
	}
	item := repo.inserted[0]
	if item.TenantID != "t1" || item.CreatorID != "u1" || item.RequestID != "req-001" {
		t.Fatalf("audit fields not populated: %+v", item)
	}
	if item.IsDeleted != 0 || item.Version != 0 {
		t.Fatalf("defaults wrong: %+v", item)
	}
}

func TestCreateTodo_NilRequest(t *testing.T) {
	svc := newServiceWithStub(&stubRepository{})
	if _, err := svc.CreateTodo(context.Background(), nil); err == nil || err.Error() != errcode.ParamInvalidError().Error() {
		t.Fatalf("expected TODO_001, got %v", err)
	}
}

func TestCreateTodo_MissingIdentity(t *testing.T) {
	svc := newServiceWithStub(&stubRepository{})
	_, err := svc.CreateTodo(context.Background(), &model.CreateTodoRequest{Title: "x"})
	var bizErr *errcode.BizError
	if !errors.As(err, &bizErr) || bizErr.Code != errcode.Unauthorized {
		t.Fatalf("expected TODO_004, got %v", err)
	}
}

func TestCreateTodo_TitleEmptyOrBlank(t *testing.T) {
	svc := newServiceWithStub(&stubRepository{})
	for _, title := range []string{"", "   "} {
		_, err := svc.CreateTodo(context.Background(), &model.CreateTodoRequest{
			Title: title, TenantID: "t1", CreatorID: "u1",
		})
		var bizErr *errcode.BizError
		if !errors.As(err, &bizErr) || bizErr.Code != errcode.TitleInvalid {
			t.Fatalf("title=%q expected TODO_002, got %v", title, err)
		}
	}
}

func TestCreateTodo_TitleBoundary(t *testing.T) {
	svc := newServiceWithStub(&stubRepository{id: 1})
	if _, err := svc.CreateTodo(context.Background(), &model.CreateTodoRequest{
		Title: strings.Repeat("a", 128), TenantID: "t1", CreatorID: "u1",
	}); err != nil {
		t.Fatalf("128 length title should pass, got %v", err)
	}
	_, err := svc.CreateTodo(context.Background(), &model.CreateTodoRequest{
		Title: strings.Repeat("a", 129), TenantID: "t1", CreatorID: "u1",
	})
	var bizErr *errcode.BizError
	if !errors.As(err, &bizErr) || bizErr.Code != errcode.TitleInvalid {
		t.Fatalf("129 length title expected TODO_002, got %v", err)
	}
}

func TestCreateTodo_DescriptionBoundary(t *testing.T) {
	svc := newServiceWithStub(&stubRepository{id: 1})
	if _, err := svc.CreateTodo(context.Background(), &model.CreateTodoRequest{
		Title: "t", Description: strings.Repeat("d", 1024), TenantID: "t1", CreatorID: "u1",
	}); err != nil {
		t.Fatalf("1024 description should pass, got %v", err)
	}
	_, err := svc.CreateTodo(context.Background(), &model.CreateTodoRequest{
		Title: "t", Description: strings.Repeat("d", 1025), TenantID: "t1", CreatorID: "u1",
	})
	var bizErr *errcode.BizError
	if !errors.As(err, &bizErr) || bizErr.Code != errcode.DescriptionTooLong {
		t.Fatalf("1025 description expected TODO_003, got %v", err)
	}
}

func TestCreateTodo_RequestIDGenerated(t *testing.T) {
	repo := &stubRepository{id: 1}
	svc := newServiceWithStub(repo)
	if _, err := svc.CreateTodo(context.Background(), &model.CreateTodoRequest{
		Title: "t", TenantID: "t1", CreatorID: "u1",
	}); err != nil {
		t.Fatalf("unexpected error: %v", err)
	}
	if len(repo.inserted[0].RequestID) == 0 || len(repo.inserted[0].RequestID) > 64 {
		t.Fatalf("requestId not generated properly: %q", repo.inserted[0].RequestID)
	}
}

func TestCreateTodo_RepositoryError(t *testing.T) {
	repo := &stubRepository{err: errors.New("db down")}
	svc := newServiceWithStub(repo)
	_, err := svc.CreateTodo(context.Background(), &model.CreateTodoRequest{
		Title: "t", TenantID: "t1", CreatorID: "u1",
	})
	var bizErr *errcode.BizError
	if !errors.As(err, &bizErr) || bizErr.Code != errcode.InternalError {
		t.Fatalf("expected TODO_005, got %v", err)
	}
}

func TestCreateTodo_UnicodeCount(t *testing.T) {
	svc := newServiceWithStub(&stubRepository{id: 1})
	// 128 个中文汉字，字符数 128，应通过
	if _, err := svc.CreateTodo(context.Background(), &model.CreateTodoRequest{
		Title: strings.Repeat("待", 128), TenantID: "t1", CreatorID: "u1",
	}); err != nil {
		t.Fatalf("128 Chinese chars should pass, got %v", err)
	}
}
