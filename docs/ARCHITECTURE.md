# 架构说明

本仓库为 Go 单体服务 `todo-service`，采用 Controller–Service–Repository 分层。

## 模块列表

| 模块 | 职责 | 文档 |
|------|------|------|
| todo | 待办事项的新增（参数校验、审计字段填充、持久化、结果返回） | [docs/modules/todo/README.md](modules/todo/README.md) |

## 分层约束

- `internal/handler`：HTTP 协议适配，输出统一响应 `{result, msg, data}`。
- `internal/service`：业务规则与事务边界，不感知 HTTP。
- `internal/repository`：数据访问，SQL 必须使用占位符。
- `internal/model`：实体与出入参结构。
- `internal/errcode`：错误码与业务错误类型。

## 外部依赖

- MySQL（建表脚本见 `migrations/`）
- 内部统一登录态网关（通过 `X-Tenant-Id` / `X-Creator-Id` 请求头透传身份）
