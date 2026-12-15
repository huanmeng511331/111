// Package errcode 定义待办事项模块的错误码与业务错误类型。
package errcode

import "fmt"

// 待办事项模块错误码，遵循系分 TODO_001 ~ TODO_005 约定。
// TODO_006 ~ TODO_008 为系分未定义但接口运行必需的错误码（方法校验/限流/功能开关），
// 语义与系分 §6.3、§7.3 的非功能要求对应。
const (
	ParamInvalid       = "TODO_001"
	TitleInvalid       = "TODO_002"
	DescriptionTooLong = "TODO_003"
	Unauthorized       = "TODO_004"
	InternalError      = "TODO_005"
	MethodNotAllowed   = "TODO_006"
	RateLimited        = "TODO_007"
	FeatureDisabled    = "TODO_008"
)

// 通用结果码与提示信息常量。
const (
	ResultOK              = "OK"
	MsgSuccess            = "SUCCESS"
	MsgParamInvalid       = "参数校验失败"
	MsgTitleInvalid       = "事项名称不合法"
	MsgDescriptionTooLong = "事项描述超长"
	MsgUnauthorized       = "登录态校验失败"
	MsgInternalError      = "系统内部错误"
	MsgMethodNotAllowed   = "请求方法不支持"
	MsgRateLimited        = "请求过于频繁，请稍后重试"
	MsgFeatureDisabled    = "功能维护中"
)

// BizError 业务错误，携带错误码与提示信息。
type BizError struct {
	Code  string
	Msg   string
	Cause error
}

// Error 实现 error 接口。
func (e *BizError) Error() string {
	if e.Cause != nil {
		return fmt.Sprintf("%s: %s: %v", e.Code, e.Msg, e.Cause)
	}
	return fmt.Sprintf("%s: %s", e.Code, e.Msg)
}

// Unwrap 返回内部根因错误，便于上层 errors.Is / errors.As 定位原始异常。
func (e *BizError) Unwrap() error {
	return e.Cause
}

// ParamInvalidError 构造 TODO_001 错误。
func ParamInvalidError() *BizError {
	return &BizError{Code: ParamInvalid, Msg: MsgParamInvalid}
}

// TitleInvalidError 构造 TODO_002 错误。
func TitleInvalidError() *BizError {
	return &BizError{Code: TitleInvalid, Msg: MsgTitleInvalid}
}

// DescriptionTooLongError 构造 TODO_003 错误。
func DescriptionTooLongError() *BizError {
	return &BizError{Code: DescriptionTooLong, Msg: MsgDescriptionTooLong}
}

// UnauthorizedError 构造 TODO_004 错误。
func UnauthorizedError() *BizError {
	return &BizError{Code: Unauthorized, Msg: MsgUnauthorized}
}

// InternalErrorError 构造 TODO_005 错误。
func InternalErrorError() *BizError {
	return &BizError{Code: InternalError, Msg: MsgInternalError}
}

// InternalErrorWithCause 构造携带根因的 TODO_005 错误，对外仅返回错误码与提示信息。
func InternalErrorWithCause(cause error) *BizError {
	return &BizError{Code: InternalError, Msg: MsgInternalError, Cause: cause}
}

// MethodNotAllowedError 构造 TODO_006 错误。
func MethodNotAllowedError() *BizError {
	return &BizError{Code: MethodNotAllowed, Msg: MsgMethodNotAllowed}
}

// RateLimitedError 构造 TODO_007 错误。
func RateLimitedError() *BizError {
	return &BizError{Code: RateLimited, Msg: MsgRateLimited}
}

// FeatureDisabledError 构造 TODO_008 错误。
func FeatureDisabledError() *BizError {
	return &BizError{Code: FeatureDisabled, Msg: MsgFeatureDisabled}
}
