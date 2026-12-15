// Package auth 校验网关透传的内部登录态签名，防止客户端伪造身份请求头。
package auth

import (
	"crypto/hmac"
	"crypto/sha256"
	"encoding/hex"
	"errors"
	"net/http"
	"strconv"
	"strings"
	"time"
)

// 网关注入的登录态请求头。
const (
	HeaderTenantID  = "X-Tenant-Id"
	HeaderCreatorID = "X-Creator-Id"
	HeaderTimestamp = "X-Auth-Timestamp"
	HeaderSignature = "X-Auth-Signature"
)

// defaultMaxClockSkew 登录态签名允许的时间偏差，防止重放攻击。
const defaultMaxClockSkew = 5 * time.Minute

// 校验失败原因，仅用于日志排查，不对外暴露。
var (
	ErrMissingIdentity  = errors.New("missing identity headers")
	ErrInvalidSignature = errors.New("invalid identity signature")
	ErrTimestampExpired = errors.New("identity timestamp expired or invalid")
	ErrVerifierNotReady = errors.New("identity verifier not configured")
)

// Identity 登录态解析出的调用方身份。
type Identity struct {
	TenantID  string
	CreatorID string
}

// Verifier 基于 HMAC-SHA256 签名校验网关注入的登录态。
type Verifier struct {
	secret  []byte
	now     func() time.Time
	maxSkew time.Duration
}

// NewVerifier 创建登录态校验器，secret 为空时任何请求都无法通过校验（快速失败）。
func NewVerifier(secret string) *Verifier {
	return &Verifier{
		secret:  []byte(secret),
		now:     time.Now,
		maxSkew: defaultMaxClockSkew,
	}
}

// Verify 校验请求头中的身份信息与签名，成功返回可信的租户与创建人。
func (v *Verifier) Verify(r *http.Request) (Identity, error) {
	if v == nil || len(v.secret) == 0 {
		return Identity{}, ErrVerifierNotReady
	}
	tenantID := strings.TrimSpace(r.Header.Get(HeaderTenantID))
	creatorID := strings.TrimSpace(r.Header.Get(HeaderCreatorID))
	timestamp := strings.TrimSpace(r.Header.Get(HeaderTimestamp))
	signature := strings.TrimSpace(r.Header.Get(HeaderSignature))
	if tenantID == "" || creatorID == "" || timestamp == "" || signature == "" {
		return Identity{}, ErrMissingIdentity
	}
	seconds, err := strconv.ParseInt(timestamp, 10, 64)
	if err != nil {
		return Identity{}, ErrTimestampExpired
	}
	if v.now().Sub(time.Unix(seconds, 0)).Abs() > v.maxSkew {
		return Identity{}, ErrTimestampExpired
	}
	provided, err := hex.DecodeString(signature)
	if err != nil {
		return Identity{}, ErrInvalidSignature
	}
	expected := sign(v.secret, tenantID, creatorID, timestamp)
	if !hmac.Equal(expected, provided) {
		return Identity{}, ErrInvalidSignature
	}
	return Identity{TenantID: tenantID, CreatorID: creatorID}, nil
}

// Sign 生成网关侧身份签名（十六进制 HMAC-SHA256）。
func Sign(secret, tenantID, creatorID, timestamp string) string {
	return hex.EncodeToString(sign([]byte(secret), tenantID, creatorID, timestamp))
}

// sign 计算 tenantId + "\n" + creatorId + "\n" + timestamp 的 HMAC-SHA256。
func sign(secret []byte, tenantID, creatorID, timestamp string) []byte {
	mac := hmac.New(sha256.New, secret)
	mac.Write([]byte(tenantID))
	mac.Write([]byte("\n"))
	mac.Write([]byte(creatorID))
	mac.Write([]byte("\n"))
	mac.Write([]byte(timestamp))
	return mac.Sum(nil)
}
