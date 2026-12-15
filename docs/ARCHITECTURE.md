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
- `internal/auth`：登录态请求头签名校验（HMAC-SHA256），解析可信 tenantId/creatorId。
- `internal/ratelimit`：按租户/用户维度的令牌桶限流。
- `internal/feature`：接口功能开关（环境变量 + 运行期开关文件）。
- `internal/metrics`：接口与 DB 指标采集及 `/metrics` JSON 暴露。

## 外部依赖

- MySQL（建表脚本见 `migrations/`）
- 内部统一登录态网关（通过 `X-Tenant-Id` / `X-Creator-Id` + `X-Auth-Timestamp` / `X-Auth-Signature` 签名头透传身份，密钥 `TODO_AUTH_SECRET`）
