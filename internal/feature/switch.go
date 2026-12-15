// Package feature 提供接口功能开关，支持运行期通过开关文件快速关闭入口（系分 §7.3 可应急）。
package feature

import (
	"os"
	"strings"
)

// Switch 功能开关：默认值来自环境变量；若配置了开关文件，每次判定时读取文件内容覆盖默认值，
// 从而无需重启进程即可快速关闭入口。
type Switch struct {
	envKey    string
	filePath  string
	defaultOn bool
}

// NewSwitch 创建功能开关。envKey 为空或未设置时默认开启；filePath 为空时不读取开关文件。
func NewSwitch(envKey, filePath string) *Switch {
	on := true
	if envKey != "" {
		if v, ok := os.LookupEnv(envKey); ok {
			on = parseBoolOr(v, true)
		}
	}
	return &Switch{envKey: envKey, filePath: filePath, defaultOn: on}
}

// Enabled 判定功能当前是否开启（nil 开关视为开启）。
func (s *Switch) Enabled() bool {
	if s == nil {
		return true
	}
	if s.filePath != "" {
		if data, err := os.ReadFile(s.filePath); err == nil {
			if v, ok := parseBool(strings.TrimSpace(string(data))); ok {
				return v
			}
		}
	}
	if s.envKey != "" {
		if v, ok := os.LookupEnv(s.envKey); ok {
			return parseBoolOr(v, s.defaultOn)
		}
	}
	return s.defaultOn
}

// parseBool 解析开关取值；无法识别时返回 false（表示格式不受认可）。
func parseBool(raw string) (bool, bool) {
	switch strings.ToLower(strings.TrimSpace(raw)) {
	case "1", "true", "on", "yes", "enable", "enabled":
		return true, true
	case "0", "false", "off", "no", "disable", "disabled":
		return false, true
	default:
		return false, false
	}
}

// parseBoolOr 解析开关取值，无法识别时返回 fallback。
func parseBoolOr(raw string, fallback bool) bool {
	if v, ok := parseBool(raw); ok {
		return v
	}
	return fallback
}
