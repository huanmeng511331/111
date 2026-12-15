// Package handler 暴露待办事项 HTTP 接口（oneapi 风格）。
package handler

import (
	"context"
	"encoding/json"
	"errors"
	"log/slog"
	"net/http"
	"time"

	"todo-service/internal/auth"
	"todo-service/internal/errcode"
	"todo-service/internal/feature"
	"todo-service/internal/metrics"
	"todo-service/internal/model"
	"todo-service/internal/ratelimit"
	"todo-service/internal/service"
)

// 身份透传请求头（由统一登录态网关写入，并经签名校验）。
const (
	HeaderTenantID  = auth.HeaderTenantID
	HeaderCreatorID = auth.HeaderCreatorID
	HeaderRequestID = "X-Request-Id"
)

// gmtCreateLayout 出参时间格式，固定按 UTC 输出（系分 yyyy-MM-dd HH:mm:ss）。
const gmtCreateLayout = "2006-01-02 15:04:05"

// createTodoRequest HTTP 入参。
type createTodoRequest struct {
	Title       string `json:"title"`
	Description string `json:"description"`
	RequestID   string `json:"requestId"`
}

// apiResponse 统一出参结构 {result, msg, data}。
type apiResponse struct {
	Result string      `json:"result"`
	Msg    string      `json:"msg"`
	Data   interface{} `json:"data,omitempty"`
}

// createTodoData 创建成功时的业务数据。
type createTodoData struct {
	TodoID      int64  `json:"todoId"`
	Title       string `json:"title"`
	Description string `json:"description"`
	GmtCreate   string `json:"gmtCreate"`
}

// Option 构造 TodoHandler 的可选依赖。
type Option func(*TodoHandler)

// WithAuthVerifier 注入登录态签名校验器（未注入时所有请求按未登录拒绝）。
func WithAuthVerifier(v *auth.Verifier) Option {
	return func(h *TodoHandler) { h.auth = v }
}

// WithRateLimiter 注入按租户/用户维度的限流器。
func WithRateLimiter(l *ratelimit.Limiter) Option {
	return func(h *TodoHandler) { h.limiter = l }
}

// WithFeatureSwitch 注入接口功能开关。
func WithFeatureSwitch(s *feature.Switch) Option {
	return func(h *TodoHandler) { h.feature = s }
}

// WithMetrics 注入指标注册表。
func WithMetrics(r *metrics.Registry) Option {
	return func(h *TodoHandler) { h.metrics = r }
}

// TodoHandler 待办事项 HTTP 处理器。
type TodoHandler struct {
	svc     todoService
	auth    *auth.Verifier
	limiter *ratelimit.Limiter
	feature *feature.Switch
	metrics *metrics.Registry
}

type todoService interface {
	CreateTodo(ctx context.Context, req *model.CreateTodoRequest) (*model.CreateTodoResponse, error)
}

// NewTodoHandler 创建待办事项处理器。
func NewTodoHandler(svc service.TodoService, opts ...Option) *TodoHandler {
	h := &TodoHandler{svc: svc}
	for _, opt := range opts {
		opt(h)
	}
	return h
}

// Create 处理 POST /api/todo/create。
func (h *TodoHandler) Create(w http.ResponseWriter, r *http.Request) {
	started := time.Now()
	resultCode := errcode.InternalError
	defer func() {
		h.metrics.IncRequest(resultCode)
		h.metrics.ObserveRequestDuration(time.Since(started))
	}()

	if r.Method != http.MethodPost {
		resultCode = errcode.MethodNotAllowed
		slog.Warn("todo create rejected: method not allowed", "method", r.Method, "result", resultCode)
		writeJSON(w, http.StatusOK, apiResponse{Result: resultCode, Msg: errcode.MsgMethodNotAllowed})
		return
	}

	if h.feature != nil && !h.feature.Enabled() {
		resultCode = errcode.FeatureDisabled
		slog.Warn("todo create rejected: feature disabled", "result", resultCode)
		writeJSON(w, http.StatusOK, apiResponse{Result: resultCode, Msg: errcode.MsgFeatureDisabled})
		return
	}

	identity, err := h.auth.Verify(r)
	if err != nil {
		resultCode = errcode.Unauthorized
		slog.Warn("todo create rejected: unauthorized", "result", resultCode, "reason", err.Error())
		writeJSON(w, http.StatusOK, apiResponse{Result: resultCode, Msg: errcode.MsgUnauthorized})
		return
	}
	tenantID := identity.TenantID
	creatorID := identity.CreatorID

	if h.limiter != nil && !h.limiter.Allow(tenantID+":"+creatorID) {
		resultCode = errcode.RateLimited
		slog.Warn("todo create rejected: rate limited", "result", resultCode, "tenantId", tenantID, "creatorId", creatorID)
		writeJSON(w, http.StatusOK, apiResponse{Result: resultCode, Msg: errcode.MsgRateLimited})
		return
	}

	ctx, cancel := context.WithTimeout(r.Context(), 3*time.Second)
	defer cancel()

	if r.Body == nil {
		resultCode = errcode.ParamInvalid
		slog.Warn("todo create rejected: empty body", "result", resultCode, "tenantId", tenantID, "creatorId", creatorID)
		writeJSON(w, http.StatusOK, apiResponse{Result: resultCode, Msg: errcode.MsgParamInvalid})
		return
	}

	var body createTodoRequest
	decoder := json.NewDecoder(r.Body)
	if err := decoder.Decode(&body); err != nil {
		resultCode = errcode.ParamInvalid
		slog.Warn("todo create rejected: invalid json", "result", resultCode, "tenantId", tenantID, "creatorId", creatorID, "err", err.Error())
		writeJSON(w, http.StatusOK, apiResponse{Result: resultCode, Msg: errcode.MsgParamInvalid})
		return
	}

	req := &model.CreateTodoRequest{
		Title:       body.Title,
		Description: body.Description,
		RequestID:   body.RequestID,
		TenantID:    tenantID,
		CreatorID:   creatorID,
	}

	resp, err := h.svc.CreateTodo(ctx, req)
	if err != nil {
		var bizErr *errcode.BizError
		if errors.As(err, &bizErr) {
			resultCode = bizErr.Code
			if bizErr.Cause != nil {
				slog.Error("todo create failed with cause", "result", resultCode,
					"tenantId", tenantID, "creatorId", creatorID, "requestId", body.RequestID, "err", bizErr.Cause.Error())
			} else {
				slog.Warn("todo create rejected: biz error", "result", resultCode,
					"tenantId", tenantID, "creatorId", creatorID, "requestId", body.RequestID, "msg", bizErr.Msg)
			}
			writeJSON(w, http.StatusOK, apiResponse{Result: bizErr.Code, Msg: bizErr.Msg})
			return
		}
		resultCode = errcode.InternalError
		slog.Error("todo create failed", "result", resultCode,
			"tenantId", tenantID, "creatorId", creatorID, "requestId", body.RequestID, "err", err.Error())
		writeJSON(w, http.StatusOK, apiResponse{
			Result: errcode.InternalError,
			Msg:    errcode.MsgInternalError,
		})
		return
	}

	resultCode = errcode.ResultOK
	slog.Info("todo create succeeded", "result", resultCode,
		"tenantId", tenantID, "creatorId", creatorID, "requestId", body.RequestID,
		"todoId", resp.TodoID, "durationMs", time.Since(started).Milliseconds())
	writeJSON(w, http.StatusOK, apiResponse{
		Result: errcode.ResultOK,
		Msg:    errcode.MsgSuccess,
		Data: createTodoData{
			TodoID:      resp.TodoID,
			Title:       resp.Title,
			Description: resp.Description,
			GmtCreate:   resp.GmtCreate.UTC().Format(gmtCreateLayout),
		},
	})
}

// writeJSON 输出 JSON 响应。
func writeJSON(w http.ResponseWriter, status int, payload interface{}) {
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	w.WriteHeader(status)
	if err := json.NewEncoder(w).Encode(payload); err != nil {
		slog.Error("write response failed", "err", err.Error())
	}
}
