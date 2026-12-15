package handler

import (
	"bytes"
	"context"
	"encoding/json"
	"errors"
	"net/http"
	"net/http/httptest"
	"os"
	"strconv"
	"strings"
	"testing"
	"time"

	"todo-service/internal/auth"
	"todo-service/internal/errcode"
	"todo-service/internal/feature"
	"todo-service/internal/metrics"
	"todo-service/internal/model"
	"todo-service/internal/ratelimit"
)

const testAuthSecret = "test-secret"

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
	ts := strconv.FormatInt(time.Now().Unix(), 10)
	req.Header.Set(auth.HeaderTimestamp, ts)
	if tenant != "" && creator != "" {
		req.Header.Set(auth.HeaderSignature, auth.Sign(testAuthSecret, tenant, creator, ts))
	}
	return req
}

func newTestHandler(svc todoService, opts ...Option) *TodoHandler {
	all := append([]Option{WithAuthVerifier(auth.NewVerifier(testAuthSecret))}, opts...)
	return NewTodoHandler(svc, all...)
}

func TestCreate_Success(t *testing.T) {
	reg := metrics.New()
	h := newTestHandler(&stubService{resp: &model.CreateTodoResponse{
		TodoID: 10001, Title: "t", Description: "d",
		GmtCreate: time.Date(2026, 12, 15, 10, 0, 0, 0, time.UTC),
	}}, WithMetrics(reg))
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
	reqs, ok := reg.Snapshot()["requests_total"].(map[string]int64)
	if !ok || reqs[errcode.ResultOK] != 1 {
		t.Fatalf("metrics not recorded: %v", reg.Snapshot())
	}
}

func TestCreate_Unauthorized(t *testing.T) {
	h := newTestHandler(&stubService{})
	rec := httptest.NewRecorder()
	h.Create(rec, newRequest(`{"title":"t"}`, "", ""))
	var out apiResponse
	_ = json.Unmarshal(rec.Body.Bytes(), &out)
	if out.Result != errcode.Unauthorized {
		t.Fatalf("expected TODO_004, got %v", out.Result)
	}
}

func TestCreate_ForgedHeadersRejected(t *testing.T) {
	h := newTestHandler(&stubService{})
	req := httptest.NewRequest(http.MethodPost, "/api/todo/create", bytes.NewBufferString(`{"title":"t"}`))
	req.Header.Set(HeaderTenantID, "t1")
	req.Header.Set(HeaderCreatorID, "u1")
	req.Header.Set(auth.HeaderSignature, "deadbeef")
	req.Header.Set(auth.HeaderTimestamp, strconv.FormatInt(time.Now().Unix(), 10))
	rec := httptest.NewRecorder()
	h.Create(rec, req)
	var out apiResponse
	_ = json.Unmarshal(rec.Body.Bytes(), &out)
	if out.Result != errcode.Unauthorized {
		t.Fatalf("expected TODO_004 for forged header, got %v", out.Result)
	}
}

func TestCreate_MethodNotAllowed(t *testing.T) {
	h := newTestHandler(&stubService{})
	req := httptest.NewRequest(http.MethodGet, "/api/todo/create?title=t", nil)
	rec := httptest.NewRecorder()
	h.Create(rec, req)
	var out apiResponse
	_ = json.Unmarshal(rec.Body.Bytes(), &out)
	if out.Result != errcode.MethodNotAllowed {
		t.Fatalf("expected TODO_006, got %v", out.Result)
	}
}

func TestCreate_FeatureDisabled(t *testing.T) {
	path := t.TempDir() + "/switch.flag"
	if err := os.WriteFile(path, []byte("off"), 0o600); err != nil {
		t.Fatalf("write switch file failed: %v", err)
	}
	h := newTestHandler(&stubService{}, WithFeatureSwitch(feature.NewSwitch("", path)))
	rec := httptest.NewRecorder()
	h.Create(rec, newRequest(`{"title":"t"}`, "t1", "u1"))
	var out apiResponse
	_ = json.Unmarshal(rec.Body.Bytes(), &out)
	if out.Result != errcode.FeatureDisabled {
		t.Fatalf("expected TODO_008, got %v", out.Result)
	}
}

func TestCreate_RateLimited(t *testing.T) {
	h := newTestHandler(&stubService{resp: &model.CreateTodoResponse{TodoID: 1, Title: "t"}},
		WithRateLimiter(ratelimit.New(0, 1)))
	first := httptest.NewRecorder()
	h.Create(first, newRequest(`{"title":"t"}`, "t1", "u1"))
	second := httptest.NewRecorder()
	h.Create(second, newRequest(`{"title":"t"}`, "t1", "u1"))
	var out apiResponse
	_ = json.Unmarshal(second.Body.Bytes(), &out)
	if out.Result != errcode.RateLimited {
		t.Fatalf("expected TODO_007, got %v", out.Result)
	}
}

func TestCreate_InvalidJSON(t *testing.T) {
	h := newTestHandler(&stubService{})
	rec := httptest.NewRecorder()
	h.Create(rec, newRequest(`{not-json`, "t1", "u1"))
	var out apiResponse
	_ = json.Unmarshal(rec.Body.Bytes(), &out)
	if out.Result != errcode.ParamInvalid {
		t.Fatalf("expected TODO_001, got %v", out.Result)
	}
}

func TestCreate_BizError(t *testing.T) {
	h := newTestHandler(&stubService{err: errcode.TitleInvalidError()})
	rec := httptest.NewRecorder()
	h.Create(rec, newRequest(`{"title":""}`, "t1", "u1"))
	var out apiResponse
	_ = json.Unmarshal(rec.Body.Bytes(), &out)
	if out.Result != "TODO_002" {
		t.Fatalf("expected TODO_002, got %v", out.Result)
	}
}

func TestCreate_InternalError(t *testing.T) {
	h := newTestHandler(&stubService{err: errcode.InternalErrorError()})
	rec := httptest.NewRecorder()
	h.Create(rec, newRequest(`{"title":"t"}`, "t1", "u1"))
	var out apiResponse
	_ = json.Unmarshal(rec.Body.Bytes(), &out)
	if out.Result != "TODO_005" {
		t.Fatalf("expected TODO_005, got %v", out.Result)
	}
}

func TestCreate_InternalErrorWithCause(t *testing.T) {
	h := newTestHandler(&stubService{err: errcode.InternalErrorWithCause(errors.New("db down"))})
	rec := httptest.NewRecorder()
	h.Create(rec, newRequest(`{"title":"t"}`, "t1", "u1"))
	var out apiResponse
	_ = json.Unmarshal(rec.Body.Bytes(), &out)
	if out.Result != "TODO_005" {
		t.Fatalf("expected TODO_005, got %v", out.Result)
	}
	if strings.Contains(rec.Body.String(), "db down") {
		t.Fatalf("internal cause leaked to response: %s", rec.Body.String())
	}
}
