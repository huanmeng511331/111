# CR 问题修复报告（todo-create 评审问题）

- 任务节点：review / 问题修复
- 采用技能：`dtazziboot-java-coding-standards`
- 依据：`.agents/20261215-目标_帮助用户记录日常待办事项_核心功能/cr_report.md`（P0×3、P1×5、P2×7）

## 修复清单

| 编号 | 级别 | 位置 | 修复内容 |
|------|:----:|------|----------|
| P0-1 | P0 | `internal/auth/identity.go`、`internal/handler/todo_handler.go` | 新增 `auth.Verifier`，对 `X-Tenant-Id`/`X-Creator-Id` 结合 `X-Auth-Timestamp`、`X-Auth-Signature` 做 HMAC-SHA256 校验（含 5 分钟时间窗防重放），密钥取 `TODO_AUTH_SECRET`（为空时全部拒绝 TODO_004）；伪造/缺失/过期均返回 TODO_004 |
| P0-2 | P0 | `internal/metrics/metrics.go`、`internal/handler/todo_handler.go`、`internal/service/todo_service.go`、`main.go` | 新增指标注册表，记录请求结果码分布、处理耗时、DB 写入成功/失败与耗时；`/metrics` 端点以 JSON 暴露；`main.go` 装配并注入 |
| P0-3 | P0 | `internal/errcode/code.go`、`internal/service/todo_service.go`、`internal/handler/todo_handler.go` | `BizError` 增加 `Cause` 与 `Unwrap()`，新增 `InternalErrorWithCause` 保留仓储根因；handler 通过 `slog` 记录 ERROR（含 tenantId/creatorId/requestId/根因），业务拒绝记 WARN，响应仍只返回 TODO_005 与通用提示，不泄露根因 |
| P1-1 | P1 | `internal/handler/todo_handler.go` | 入口校验 `r.Method == POST`，非 POST 返回 `TODO_006`（请求方法不支持） |
| P1-2 | P1 | `internal/ratelimit/limiter.go`、`internal/handler/todo_handler.go`、`main.go` | 按 `tenantId:creatorId` 令牌桶限流（10 QPS / burst 10，含桶清理），超限返回 `TODO_007` |
| P1-3 | P1 | `internal/feature/switch.go`、`internal/handler/todo_handler.go`、`main.go` | 功能开关支持 `TODO_FEATURE_ENABLED` 环境变量与 `TODO_FEATURE_SWITCH_FILE` 运行期开关文件，关闭时返回 `TODO_008`（功能维护中） |
| P1-4 | P1 | `main.go` | 使用自定义 `http.Server` 配置 ReadHeaderTimeout 5s / ReadTimeout 10s / WriteTimeout 10s / IdleTimeout 60s |
| P1-5 | P1 | `internal/handler/todo_handler.go` | 全部日志改为 `log/slog` 分级（成功 INFO、业务拒绝 WARN、系统异常 ERROR） |
| P2-1 | P2 | `internal/service/todo_service.go` | 移除重复的 `TodoRepository` 接口，字段统一使用 `repository.TodoRepository` |
| P2-2 | P2 | `main.go` | 增加 SIGINT/SIGTERM 监听与 `srv.Shutdown` 优雅关闭（10s 超时） |
| P2-6 | P2 | `internal/handler/todo_handler.go` | `gmtCreate` 显式 `.UTC().Format(...)`；重写 `todo_handler_test.go` 中请求体拼接写法并新增签名伪造、方法不允许、功能关闭、限流、根因不泄露用例 |

## 未修复项（保持最小改动 / 需业务确认）

- P2-3：超长 requestId 静默截断 —— 与系分入参约束存在差异，但改为报错会改变既有单测与契约语义，保留现状并记录在此。
- P2-4：缺失 title 返回 TODO_002 与 TODO_001 交叉 —— 属系分文案交叉，按 R02 保持 TODO_002。
- P2-5：主键名 `PRIMARY` 为 MySQL 内建，无法自定义为 `pk_todo_item`（需改文档，非代码问题）。
- P2-7：仓储层无单测 —— 不额外引入 sqlmock 依赖，沿用 impl.md 声明。

## 验证

- `go build ./...` ✅
- `go vet ./...` ✅
- `go test ./... -count=1` ✅（handler / service 包 ok，无缓存）
- `gofmt -l .` ✅ 无输出

新增/变更文件：
- 新增：`internal/auth/identity.go`、`internal/ratelimit/limiter.go`、`internal/feature/switch.go`、`internal/metrics/metrics.go`
- 修改：`main.go`、`internal/errcode/code.go`、`internal/service/todo_service.go`、`internal/handler/todo_handler.go`、`internal/handler/todo_handler_test.go`、`docs/ARCHITECTURE.md`、`docs/modules/todo/README.md`
