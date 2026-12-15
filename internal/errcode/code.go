// Package errcode 定义待办事项模块的错误码与业务错误类型。
package errcode

import "fmt"

// 待办事项模块错误码，遵循系分 TODO_001 ~ TODO_005 约定。
const (
	ParamInvalid       = "TODO_001"
	TitleInvalid       = "TODO_002"
	DescriptionTooLong = "TODO_003"
	Unauthorized       = "TODO_004"
	InternalError      = "TODO_005"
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
)

// BizError 业务错误，携带错误码与提示信息。
type BizError struct {
	Code string
	Msg  string
}

// Error 实现 error 接口。
func (e *BizError) Error() string {
	return fmt.Sprintf("%s: %s", e.Code, e.Msg)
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
