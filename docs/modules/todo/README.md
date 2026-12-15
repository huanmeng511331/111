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

错误码：`TODO_001` 参数校验失败、`TODO_002` 事项名称不合法、`TODO_003` 事项描述超长、`TODO_004` 登录态校验失败、`TODO_005` 系统内部错误。
