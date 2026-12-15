// Package handler 暴露待办事项 HTTP 接口（oneapi 风格）。
package handler

import (
	"context"
	"encoding/json"
	"errors"
	"log"
	"net/http"
	"time"

	"todo-service/internal/errcode"
	"todo-service/internal/model"
	"todo-service/internal/service"
)

// 身份透传请求头（由统一登录态网关写入）。
const (
	HeaderTenantID  = "X-Tenant-Id"
	HeaderCreatorID = "X-Creator-Id"
	HeaderRequestID = "X-Request-Id"
)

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

// TodoHandler 待办事项 HTTP 处理器。
type TodoHandler struct {
	svc todoService
}

type todoService interface {
	CreateTodo(ctx context.Context, req *model.CreateTodoRequest) (*model.CreateTodoResponse, error)
}

// NewTodoHandler 创建待办事项处理器。
func NewTodoHandler(svc service.TodoService) *TodoHandler {
	return &TodoHandler{svc: svc}
}

// Create 处理 POST /api/todo/create。
func (h *TodoHandler) Create(w http.ResponseWriter, r *http.Request) {
	ctx, cancel := context.WithTimeout(r.Context(), 3*time.Second)
	defer cancel()

	tenantID := r.Header.Get(HeaderTenantID)
	creatorID := r.Header.Get(HeaderCreatorID)
	if tenantID == "" || creatorID == "" {
		writeJSON(w, http.StatusOK, apiResponse{
			Result: errcode.Unauthorized,
			Msg:    errcode.MsgUnauthorized,
		})
		return
	}

	if r.Body == nil {
		writeJSON(w, http.StatusOK, apiResponse{
			Result: errcode.ParamInvalid,
			Msg:    errcode.MsgParamInvalid,
		})
		return
	}

	var body createTodoRequest
	decoder := json.NewDecoder(r.Body)
	if err := decoder.Decode(&body); err != nil {
		writeJSON(w, http.StatusOK, apiResponse{
			Result: errcode.ParamInvalid,
			Msg:    errcode.MsgParamInvalid,
		})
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
			writeJSON(w, http.StatusOK, apiResponse{Result: bizErr.Code, Msg: bizErr.Msg})
			return
		}
		log.Printf("todo create failed tenant=%s creator=%s requestId=%s err=%v", tenantID, creatorID, body.RequestID, err)
		writeJSON(w, http.StatusOK, apiResponse{
			Result: errcode.InternalError,
			Msg:    errcode.MsgInternalError,
		})
		return
	}

	writeJSON(w, http.StatusOK, apiResponse{
		Result: errcode.ResultOK,
		Msg:    errcode.MsgSuccess,
		Data: createTodoData{
			TodoID:      resp.TodoID,
			Title:       resp.Title,
			Description: resp.Description,
			GmtCreate:   resp.GmtCreate.Format("2006-01-02 15:04:05"),
		},
	})
}

// writeJSON 输出 JSON 响应。
func writeJSON(w http.ResponseWriter, status int, payload interface{}) {
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	w.WriteHeader(status)
	if err := json.NewEncoder(w).Encode(payload); err != nil {
		log.Printf("write response failed err=%v", err)
	}
}
