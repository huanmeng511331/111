# todo 模块

## 模块职责

承载内部用户新增待办事项（F01~F04）：参数校验、创建人/租户上下文填充、持久化到 `todo_item` 表、返回创建结果。

## 关键类

- `internal/model/todo.go`：`TodoItem`、`CreateTodoRequest`、`CreateTodoResponse`
- `internal/errcode/code.go`：错误码 `TODO_001~TODO_005`
- `internal/repository/todo_repository.go`：`TodoRepository` / `MySQLTodoRepository`
- `internal/service/todo_service.go`：`TodoService` / `TodoServiceImpl`
- `internal/handler/todo_handler.go`：`TodoHandler`

## 依赖关系

- MySQL `todo_item` 表
- 统一登录态网关（请求头 `X-Tenant-Id`、`X-Creator-Id`）

## API 接口列表

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/todo/create | 创建待办事项 |

入参：`title`（必填，去首尾空格后 1~128 字符）、`description`（选填，≤1024 字符）、`requestId`（选填，≤64 字符）。

出参：`{result, msg, data}`，成功 `result=OK`、`msg=SUCCESS`，`data` 含 `todoId`、`title`、`description`、`gmtCreate`。

错误码：`TODO_001` 参数校验失败、`TODO_002` 事项名称不合法、`TODO_003` 事项描述超长、`TODO_004` 登录态校验失败、`TODO_005` 系统内部错误、`TODO_006` 请求方法不支持、`TODO_007` 请求过于频繁、`TODO_008` 功能维护中。

## 鉴权与保护

- 身份认证：`internal/auth` 校验网关注入的 `X-Tenant-Id` / `X-Creator-Id` / `X-Auth-Timestamp` / `X-Auth-Signature`（HMAC-SHA256，密钥来自 `TODO_AUTH_SECRET`），签名缺失、伪造或时间戳超过 5 分钟偏差均返回 `TODO_004`。
- 方法校验：仅允许 `POST`，其他方法返回 `TODO_006`。
- 限流：`internal/ratelimit` 按 `tenantId:creatorId` 令牌桶限流（10 QPS），超限返回 `TODO_007`。
- 功能开关：`internal/feature` 支持环境变量 `TODO_FEATURE_ENABLED` 与运行期开关文件 `TODO_FEATURE_SWITCH_FILE`，关闭时返回 `TODO_008`。
- 可观测性：`internal/metrics` 采集请求结果码分布、耗时与 DB 写入次数/耗时，通过 `/metrics` 以 JSON 暴露；日志使用 `log/slog` 分级输出（成功 INFO、业务拒绝 WARN、系统异常 ERROR），含 tenantId/creatorId/requestId 且不打印 description 全文。
- 服务端：自定义 `http.Server` 设置 ReadHeader/Read/Write/Idle 超时，并支持 SIGINT/SIGTERM 优雅关闭。
