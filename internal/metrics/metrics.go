// Package metrics 提供待办创建链路的轻量级指标采集与 JSON 暴露（系分 §6.5、§7.1 可监控）。
package metrics

import (
	"encoding/json"
	"net/http"
	"sync"
	"time"
)

// resultSuccess / resultFailure 为数据库操作结果标签。
const (
	resultSuccess = "success"
	resultFailure = "failure"
)

// Registry 汇总接口调用与数据库写入指标，方法对 nil 接收者安全（空操作）。
type Registry struct {
	mu                   sync.Mutex
	requests             map[string]int64
	requestDurationSumMs float64
	requestDurationCount int64
	dbInsert             map[string]int64
	dbDurationSumMs      float64
	dbDurationCount      int64
}

// New 创建指标注册表。
func New() *Registry {
	return &Registry{
		requests: make(map[string]int64),
		dbInsert: make(map[string]int64),
	}
}

// IncRequest 记录一次接口调用的结果码分布。
func (r *Registry) IncRequest(result string) {
	if r == nil {
		return
	}
	r.mu.Lock()
	defer r.mu.Unlock()
	r.requests[result]++
}

// ObserveRequestDuration 记录接口处理耗时。
func (r *Registry) ObserveRequestDuration(d time.Duration) {
	if r == nil {
		return
	}
	r.mu.Lock()
	defer r.mu.Unlock()
	r.requestDurationSumMs += float64(d.Microseconds()) / 1000
	r.requestDurationCount++
}

// IncDBInsert 记录数据库写入结果（成功/失败次数）。
func (r *Registry) IncDBInsert(success bool) {
	if r == nil {
		return
	}
	result := resultSuccess
	if !success {
		result = resultFailure
	}
	r.mu.Lock()
	defer r.mu.Unlock()
	r.dbInsert[result]++
}

// ObserveDBDuration 记录数据库写入耗时。
func (r *Registry) ObserveDBDuration(d time.Duration) {
	if r == nil {
		return
	}
	r.mu.Lock()
	defer r.mu.Unlock()
	r.dbDurationSumMs += float64(d.Microseconds()) / 1000
	r.dbDurationCount++
}

// Snapshot 返回当前指标快照。
func (r *Registry) Snapshot() map[string]interface{} {
	r.mu.Lock()
	defer r.mu.Unlock()
	snap := map[string]interface{}{
		"requests_total":            copyMap(r.requests),
		"request_duration_avg_ms":   avg(r.requestDurationSumMs, r.requestDurationCount),
		"db_insert_total":           copyMap(r.dbInsert),
		"db_insert_duration_avg_ms": avg(r.dbDurationSumMs, r.dbDurationCount),
	}
	return snap
}

// ServeHTTP 以 JSON 形式暴露指标，挂载内部 /metrics 端点。
func (r *Registry) ServeHTTP(w http.ResponseWriter, _ *http.Request) {
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	if err := json.NewEncoder(w).Encode(r.Snapshot()); err != nil {
		http.Error(w, "encode metrics failed", http.StatusInternalServerError)
	}
}

func copyMap(src map[string]int64) map[string]int64 {
	dst := make(map[string]int64, len(src))
	for k, v := range src {
		dst[k] = v
	}
	return dst
}

func avg(sum float64, count int64) float64 {
	if count == 0 {
		return 0
	}
	return sum / float64(count)
}
