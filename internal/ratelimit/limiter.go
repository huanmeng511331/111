// Package ratelimit 提供按 key 维度的令牌桶限流器（如按租户/用户维度限流）。
package ratelimit

import (
	"sync"
	"time"
)

// bucket 单个 key 的令牌桶状态。
type bucket struct {
	tokens float64
	last   time.Time
}

// Limiter 并发安全的按 key 令牌桶限流器。
type Limiter struct {
	mu      sync.Mutex
	rate    float64
	burst   float64
	ttl     time.Duration
	now     func() time.Time
	buckets map[string]*bucket
}

// New 创建限流器：qps 为每秒补充令牌数，burst 为桶容量。
func New(qps float64, burst int) *Limiter {
	return &Limiter{
		rate:    qps,
		burst:   float64(burst),
		ttl:     10 * time.Minute,
		now:     time.Now,
		buckets: make(map[string]*bucket),
	}
}

// Allow 判断 key 当前是否允许通过。
func (l *Limiter) Allow(key string) bool {
	if l == nil {
		return true
	}
	now := l.now()
	l.mu.Lock()
	defer l.mu.Unlock()
	b, ok := l.buckets[key]
	if !ok {
		b = &bucket{tokens: l.burst, last: now}
		l.buckets[key] = b
		l.cleanup(now)
	}
	if elapsed := now.Sub(b.last).Seconds(); elapsed > 0 {
		b.tokens += elapsed * l.rate
		if b.tokens > l.burst {
			b.tokens = l.burst
		}
		b.last = now
	}
	if b.tokens < 1 {
		return false
	}
	b.tokens--
	return true
}

// cleanup 桶数量增长过多时清理长期未访问的 key，避免内存无限增长。
func (l *Limiter) cleanup(now time.Time) {
	if len(l.buckets) < 1024 {
		return
	}
	for k, b := range l.buckets {
		if now.Sub(b.last) > l.ttl {
			delete(l.buckets, k)
		}
	}
}
