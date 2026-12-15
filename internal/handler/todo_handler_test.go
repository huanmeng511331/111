package handler

import (
	"bytes"
	"context"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
	"time"

	"todo-service/internal/errcode"
	"todo-service/internal/model"
)

type stubService struct {
	resp *model.CreateTodoResponse
	err  error
}

func (s *stubService) CreateTodo(ctx context.Context, req *model.CreateTodoRequest) (*model.CreateTodoResponse, error) {
	return s.resp, s.err
}

func newRequest(body string, tenant, creator string) *http.Request {
	req := httptest.NewRequest(http.MethodPost, "/api/todo/create", bytes.NewBufferString(body))
	if tenant != "" {
		req.Header.Set(HeaderTenantID, tenant)
	}
	if creator != "" {
		req.Header.Set(HeaderCreatorID, creator)
	}
	return req
}

func TestCreate_Success(t *testing.T) {
	h := NewTodoHandler(&stubService{resp: &model.CreateTodoResponse{
		TodoID: 10001, Title: "t", Description: "d",
		GmtCreate: time.Date(2026, 12, 15, 10, 0, 0, 0, time.UTC),
	}})
	rec := httptest.NewRecorder()
	h.Create(rec, newRequest(`{"title":"t","description":"d"}`, "t1", "u1"))

	if rec.Code != http.StatusOK {
		t.Fatalf("status=%d", rec.Code)
	}
	var out map[string]interface{}
	if err := json.Unmarshal(rec.Body.Bytes(), &out); err != nil {
		t.Fatalf("invalid json: %v", err)
	}
	if out["result"] != "OK" || out["msg"] != "SUCCESS" {
		t.Fatalf("unexpected body: %v", out)
	}
	data := out["data"].(map[string]interface{})
	if data["gmtCreate"] != "2026-12-15 10:00:00" {
		t.Fatalf("unexpected gmtCreate: %v", data["gmtCreate"])
	}
}

func TestCreate_Unauthorized(t *testing.T) {
	h := NewTodoHandler(&stubService{})
	rec := httptest.NewRecorder()
	h.Create(rec, newRequest(`{"title":"t"}`, "", ""))
	var out apiResponse
	_ = json.Unmarshal(rec.Body.Bytes(), &out)
	if out.Result != errcode.Unauthorized {
		t.Fatalf("expected TODO_004, got %v", out.Result)
	}
}

func TestCreate_InvalidJSON(t *testing.T) {
	h := NewTodoHandler(&stubService{})
	rec := httptest.NewRecorder()
	h.Create(rec, newRequest(`{not-json`, "t1", "u1"))
	var out apiResponse
	_ = json.Unmarshal(rec.Body.Bytes(), &out)
	if out.Result != errcode.ParamInvalid {
		t.Fatalf("expected TODO_001, got %v", out.Result)
	}
}

func TestCreate_BizError(t *testing.T) {
	h := NewTodoHandler(&stubService{err: errcode.TitleInvalidError()})
	rec := httptest.NewRecorder()
	h.Create(rec, newRequest(`{"title":""}`, "t1", "u1"))
	var out apiResponse
	_ = json.Unmarshal(rec.Body.Bytes(), &out)
	if out.Result != "TODO_002" {
		t.Fatalf("expected TODO_002, got %v", out.Result)
	}
}

func TestCreate_InternalError(t *testing.T) {
	h := NewTodoHandler(&stubService{err: errcode.InternalErrorError()})
	rec := httptest.NewRecorder()
	h.Create(rec, newRequest(strings.Repeat(" ", 1)+`{"title":"t"}`, "t1", "u1"))
	var out apiResponse
	_ = json.Unmarshal(rec.Body.Bytes(), &out)
	if out.Result != "TODO_005" {
		t.Fatalf("expected TODO_005, got %v", out.Result)
	}
}
