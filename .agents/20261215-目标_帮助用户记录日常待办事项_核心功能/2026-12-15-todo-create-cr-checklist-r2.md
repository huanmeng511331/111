# Code Review Checklist — todo-create（2026-12-15，round 2 复审）

> Change：`20261215-目标_帮助用户记录日常待办事项_核心功能`
> 审查对象：commit `5b40898`（问题修复，HEAD）相对 `b29a9b9`（编码实现）的差异，并复核修复后全量代码
> 审查技能：`dtazziboot-java-code-review`（Java 守卫：本仓库为 Go 1.23 单体工程，变更无 `.java` 文件，按 Go 等价语义审查；Java 专属条目记 `N/A(非 Java)`）

## Step 1 文件列表与执行队列

| # | 文件 | 归属原因 | 状态 |
|---|------|----------|------|
| 1 | `main.go` | 装配 auth/ratelimit/feature/metrics，Server 超时与优雅关闭 | ✅ 已审 |
| 2 | `internal/auth/identity.go` | 新增登录态 HMAC 签名校验 | ✅ 已审 |
| 3 | `internal/ratelimit/limiter.go` | 新增按 tenant:creator 令牌桶限流 | ✅ 已审 |
| 4 | `internal/feature/switch.go` | 新增功能开关（env + 开关文件） | ✅ 已审 |
| 5 | `internal/metrics/metrics.go` | 新增指标注册表与 `/metrics` 暴露 | ✅ 已审 |
| 6 | `internal/errcode/code.go` | BizError 增加 Cause/Unwrap，新增 TODO_006~008 | ✅ 已审 |
| 7 | `internal/service/todo_service.go` | 错误根因透传、DB 埋点、移除重复接口 | ✅ 已审 |
| 8 | `internal/handler/todo_handler.go` | 方法校验/开关/鉴权/限流/分级日志/埋点 | ✅ 已审 |
| 9 | `internal/handler/todo_handler_test.go` | 新增伪造签名/方法/开关/限流/根因不泄露用例 | ✅ 已审 |
| 10 | `docs/ARCHITECTURE.md`、`docs/modules/todo/README.md` | 文档同步 | ✅ 已审 |
| 11 | `internal/model/todo.go`、`internal/repository/todo_repository.go`、`internal/service/todo_service_test.go`、`migrations/20261215_create_todo_item.sql`、`go.mod`、`go.sum` | 本轮未改动，回归复核 | ✅ 已审 |
| 12 | `.agents/.../2026-12-15-todo-create-fix-report.md` | 修复说明 | N/A(说明) |

- `.java` 文件数：0

## 自动化预扫（scan-all-rules.sh）

```bash
bash /root/.agentix/skills/managed/dtazziboot-java-code-review/references/script/scan-all-rules.sh main.go internal migrations
```

输出摘要：`=== Summary: 87 findings (P0=0, P1=0, P2=87) | 52/222 rules scanned ===`
全部为 `[P2] A1.3 — TabCharacter`（Go `gofmt` 强制 Tab 缩进，误报 N/A）。

## 动态验证（本轮实际执行）

环境：`/tmp/go/bin/go`（go1.23.4），`GOCACHE=/tmp/gocache`。

- `go build ./...` → 通过（exit 0）
- `go vet ./...` → 通过（exit 0，无输出）
- `gofmt -l .` → 无输出
- `go test ./... -count=1` → `ok todo-service/internal/handler 0.013s`、`ok todo-service/internal/service 0.003s`

## Step 2 功能性检查（REQ，round 2 复核）

| REQ | 来源（design.md 原文/章节） | 关联文件 | 结论 |
|-----|------------------------------|----------|------|
| REQ-1 接口路径与入参 | §4.1 W01、§5.1.2 W01 | `main.go:71`、`todo_handler.go:107-112,148-163` | ✅ 仅 POST，其他方法返回 TODO_006（新增错误码，见 REQ-9 说明） |
| REQ-2 登录态校验、服务端获取身份 | §5.1.2 业务规则；§5.1.3.1 R01；§6.4.2.3 | `internal/auth/identity.go:57-84`、`todo_handler.go:121-129`、`main.go:57-60` | ✅ 已修复：HMAC-SHA256 签名 + 5 分钟时间窗校验，密钥为空时全部拒绝 TODO_004；请求体仍不含 tenantId/creatorId |
| REQ-3 title 校验 | §5.1.3.1 R02 | `todo_service.go:57-60` | ✅ 无回归（128/129、空白、中文用例通过） |
| REQ-4 description 校验 | §5.1.3.1 R03/R04 | `todo_service.go:62-65` | ✅ 无回归 |
| REQ-5 审计字段服务端生成 | §5.1.3.1 R05 | `todo_service.go:75-85` | ✅ 无回归 |
| REQ-6 同名允许重复 | §5.1.3.1 R06 | `migrations/...sql:13-14` | ✅ 无唯一约束 |
| REQ-7 requestId | §5.1.3.1 R07；§5.1.2 入参长度≤64 | `todo_service.go:67-72,106-112` | ⚠️ 超长仍静默截断（上轮 P2-3，fix-report 已声明保持现状） |
| REQ-8 统一出参 | §5.1.2 出参/响应示例 | `todo_handler.go:194-203` | ✅ `gmtCreate` 显式 UTC 格式化 |
| REQ-9 错误码 | §5.1.1.2 枚举；§5.1.2 错误码表 | `internal/errcode/code.go:9-18` | ⚠️ 新增 TODO_006~TODO_008 未回写 design.md（P2-4） |
| REQ-10 表结构 | §5.1.1.1 | `migrations/...sql:1-15` | ✅ 与系分一致（PK 名 MySQL 内建 `PRIMARY`） |
| REQ-11 非功能要求 | §6.1/§6.3/§6.5/§7 | `main.go:78-103`、`internal/metrics/metrics.go`、`internal/feature/switch.go`、`internal/ratelimit/limiter.go`、`todo_handler.go:99-204` | ⚠️ 监控埋点/限流/功能开关/优雅关闭已落地；但指标仅有均值缺 P95/P99（P1-3）、请求体无大小上限（P1-1）、默认 requestId 未进日志（P1-2）、DB 未设 1s 超时（P2-10）、缺租户维度指标（P2-11） |

## Step 3 可读性检查（A1–A7）

| 结果 | 说明 |
|------|------|
| ✅ 基本通过 | 包注释、导出符号注释齐全；gofmt 无差异；import 分组规范；行宽合理 |
| ⚠️ P2 | `internal/service/todo_service.go:40-45` 变参 `registries ...*metrics.Registry` 仅取第一个（P2-8）；`main.go:58` 死条件（P2-1）；未使用的常量/构造函数（P2-3） |
| N/A(非 Java) | A1.1/A2.2/A5.1/A5.4/Javadoc 等 Java 专属条目 |

## Step 4 可靠性 / 安全 / Bug 模式

| 域 | 参考 | 结果 | 等级 | 说明 |
|----|------|------|------|------|
| 可靠性 | G1–G17 | ⚠️ | P1/P2 | G9.2 已修复自定义 Server 超时（`main.go:78-85`）；G8.4 已加优雅关闭（`main.go:94-103`）；G16.3 已改 slog 分级；G16.1 已加埋点但缺 P95/P99（P1-3）；G17.1 已加功能开关但 fail-open + 每请求读文件（P2-5）；边界部分：请求体无大小限制（P1-1，G11.1 输入边界）；DB 1s 超时未单独设置（P2-10）；默认 requestId 日志缺失（P1-2，G16.2） |
| 安全 | S1–S10 | ⚠️ | P1/P2 | S8.1 已修复：签名校验替代明文信任（`internal/auth/identity.go`）；S8.2 已修复 POST 校验；S1.1 SQL 仍全占位符；S9.1 密钥来自环境变量；S9.2 不打印 description 全文；S1.2/输入面：请求体无 MaxBytesReader 限制（P1-1）；签名 5 分钟窗内可重放（P2-6）；`/metrics` 无访问控制（P2-2） |
| Bug 模式 | B/M/I（120） | ✅ | — | 预扫 87 条均为 A1.3（TabCharacter，Go 误报）；LLM 复核：错误判断完整、`errors.As`/`Unwrap` 正确、HMAC 常量时间比较 `hmac.Equal`、限流并发安全（Mutex）、时间窗计算用 Abs 对称 |
| 回归（上一轮 P0 核销） | cr_report round1 | ✅ | — | P0-1 鉴权、P0-2 埋点、P0-3 根因日志均已落地；`TestCreate_ForgedHeadersRejected`/`TestCreate_InternalErrorWithCause` 等新用例通过 |

## Step 5 自定义扩展检查

N/A(未启用自定义规则)。

## 收口

- 待审 `⬜`：0；已审文件 15 个（含文档/回归文件）
- 本轮 P0=0、P1=3、P2=11
