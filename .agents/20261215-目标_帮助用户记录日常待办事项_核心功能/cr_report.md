# Code Review Report

> **Change** `20261215-目标_帮助用户记录日常待办事项_核心功能` · **分支/Commit** `task/DEV-d885ee0d-78e2-11f1-8f3f-...` / `5b40898`（复审，相对 `b29a9b9`） · **日期** `2026-12-15` · **审查者** AI
>
> **AI**：等级 **P0 / P1 / P2**；G/S 以 checklist 行内定义为准；Bug 模式以 `bug-pattern-checklist.md` 表头为准（Blocker→P0、Major→P1、Info→P2）。已先运行 `scan-all-rules.sh` 并将要点并入 §5，再写 LLM 结论。
>
> **语言说明**：仓库为 Go 1.23 单体工程（`go.mod`，系分假设 A01），本次变更**无 `.java` 文件**；Java 守卫要求终止，但本节点交付要求 `cr_report.md` + `blocker_count`，故按 Java 规则集 Go 等价语义完成全量评审，Java 专属条目记 `N/A(非 Java)`。
>
> **本轮性质**：核销上轮（round1）P0×3 / P1×5 / P2×7 的修复，并对修复后代码做全量回归评审。

---

## 1. 审查范围

| 项 | 值 |
|----|-----|
| `.java` 文件数 | `0`（Go 源文件 10 个 + Go 测试 2 个） |
| 变更行数 | `+741 / -58`（commit `5b40898`，12 files changed） |

| 类/接口 | 路径 | 角色（可选） |
|---------|------|--------------|
| `main` / `mux` | `main.go` | 进程入口、依赖装配、Server 超时与优雅关闭 |
| `Verifier` / `Identity` | `internal/auth/identity.go` | 登录态 HMAC-SHA256 签名校验（新增） |
| `Limiter` | `internal/ratelimit/limiter.go` | 按 tenant:creator 令牌桶限流（新增） |
| `Switch` | `internal/feature/switch.go` | 功能开关（env + 开关文件，新增） |
| `Registry` | `internal/metrics/metrics.go` | 指标注册表 + `/metrics` JSON（新增） |
| `BizError` / 错误码 | `internal/errcode/code.go` | 增加 `Cause`/`Unwrap`，新增 TODO_006~008 |
| `TodoService` / `TodoServiceImpl` | `internal/service/todo_service.go` | 根因透传、DB 埋点、移除重复接口 |
| `TodoHandler` | `internal/handler/todo_handler.go` | 方法/开关/鉴权/限流/分级日志/埋点 |
| 单测 | `internal/handler/todo_handler_test.go`、`internal/service/todo_service_test.go` | 新增伪造签名/方法/开关/限流/根因不泄露用例 |
| 未改动回归对象 | `internal/model/todo.go`、`internal/repository/todo_repository.go`、`migrations/20261215_create_todo_item.sql`、`go.mod`、`go.sum` | 实体、参数化 INSERT、建表、依赖 |

**动态验证（本轮实际执行）**：`/tmp/go/bin/go`（go1.23.4）可用，`go build ./...` ✅、`go vet ./...` ✅、`gofmt -l .` 无输出、`go test ./... -count=1` ✅（handler `ok 0.013s`、service `ok 0.003s`）。上一轮报告"go 不可用"的降级说明已由本轮实测替代。

---

## 2. 问题计数

| P0 | P1 | P2 |
|----|----|-----|
| 0 | 3 | 11 |

> 说明：上轮 P0×3 全部核销（见 §7 回归核销）；本轮新增 P1×3、P2×11，无阻塞项。

---

## 3. Step 2 — 功能（REQ）

### REQ-1: `POST /api/todo/create` 接口与入参

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 路由注册、仅 POST、入参字段 | ✅ | design.md §4.1 W01；§5.1.2 入参 | `main.go:71`、`todo_handler.go:107-112,148-163` | 非 POST 返回 TODO_006；JSON 字段与系分一致 |

### REQ-2: 身份上下文由服务端获取、禁止客户端传入（含登录态校验）

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 请求体不接受 tenantId/creatorId | ✅ | design.md §5.1.2 业务规则；R05 | `todo_handler.go:32-36,157-163` | 符合 |
| 登录态校验 R01/TODO_004 | ✅ | design.md §5.1.3.1 R01；§6.4.2.3「全局统一拦截器校验登录态」 | `internal/auth/identity.go:57-84`、`todo_handler.go:121-129`、`main.go:57-60` | 已修复：HMAC-SHA256(X-Tenant-Id\nX-Creator-Id\nX-Auth-Timestamp) + 5min 时间窗，密钥 `TODO_AUTH_SECRET` 为空时全部拒绝；伪造头测试通过 |

### REQ-3: title 校验

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 空/纯空白/超 128 → TODO_002 | ✅ | design.md §5.1.3.1 R02 | `todo_service.go:57-60`、`todo_service_test.go` | 回归通过 |

### REQ-4: description 校验

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 选填、trim、≤1024、超长 → TODO_003 | ✅ | design.md §5.1.3.1 R03/R04 | `todo_service.go:62-65` | 回归通过 |

### REQ-5: 审计字段服务端生成

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| tenant_id/creator_id/is_deleted/version/gmt_* | ✅ | design.md §5.1.3.1 R05 | `todo_service.go:75-85` | 回归通过 |

### REQ-6: 同名允许重复

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 无唯一约束 | ✅ | design.md R06 | `migrations/20261215_create_todo_item.sql:13-14` | 仅 PK 与普通索引 |

### REQ-7: requestId 处理

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 缺省自动生成 ≤64 | ✅ | design.md R07 | `todo_service.go:67-72,106-112` | 32 位 hex，失败降级时间串 |
| 超长处理 | ⚠️ | design.md §5.1.2「requestId 长度 ≤ 64」 | `todo_service.go:70-72` | 仍为静默截断（上轮 P2-3，fix-report 明确保留现状） |

### REQ-8: 统一出参

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| `{result,msg,data}`、OK/SUCCESS、gmtCreate 格式 | ✅ | design.md §5.1.2 出参/响应示例 | `todo_handler.go:194-203`、`todo_handler_test.go:56-83` | `resp.GmtCreate.UTC().Format("2006-01-02 15:04:05")` |

### REQ-9: 错误码语义

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| TODO_001~TODO_005 | ✅ | design.md §5.1.1.2 枚举；§5.1.2 错误码表 | `internal/errcode/code.go:9-18` | 语义一致 |
| 新增 TODO_006~TODO_008 | ⚠️ | design.md §5.1.2 错误码表（仅列 001~005）；§5.1.2「错误码格式 `{MODULE}_{SEQ}`」 | `internal/errcode/code.go:7-8,15-17`、`docs/modules/todo/README.md:30` | 格式合规且必要，但 design.md 与 §6.5「错误码分布 TODO_001~TODO_005」未同步更新（P2-4） |

### REQ-10: 表结构

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| todo_item 10 字段与索引 | ✅ | design.md §5.1.1.1 | `migrations/20261215_create_todo_item.sql:1-15` | 与系分一致 |

### REQ-11: 非功能要求

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 超时（请求 3s / DB 1s） | ⚠️ | design.md §6.3 | `todo_handler.go:138-139` | 请求 3s 已设；DB 1s 未单独设置（仅 ctx 兜底，P2-10） |
| 监控埋点（成功率/错误码分布/耗时/DB 写入耗时与失败率/P95/P99） | ⚠️ | design.md §6.5；§7.1 | `internal/metrics/metrics.go:36-93`、`todo_handler.go:100-105`、`todo_service.go:87-95` | 结果码分布、平均耗时、DB 写入成功/失败与耗时已埋点；缺 P95/P99 分位（P1-3）；缺按租户/时间维度成功条数（P2-11） |
| 限流（单用户 10 QPS） | ✅ | design.md §6.3 | `internal/ratelimit/limiter.go:37-62`、`main.go:61`、`todo_handler.go:131-136` | 按 `tenantId:creatorId` 令牌桶 10 QPS/burst 10，超限 TODO_007，含过期桶清理 |
| 功能开关/应急 | ✅ | design.md §7.3 | `internal/feature/switch.go:29-46`、`todo_handler.go:114-119` | 支持 env + 运行期文件；fail-open 与每请求读文件见 P2-5 |
| 多副本无状态/超时/优雅关闭 | ✅ | design.md §6.1/部署说明 | `main.go:78-103` | 自定义 Server（ReadHeader 5s/Read 10s/Write 10s/Idle 60s）+ SIGINT/SIGTERM Shutdown |
| 日志可追踪（§6.5 traceId/requestId） | ⚠️ | design.md §6.5 | `todo_handler.go:172,175,182,192` | 日志 requestId 取自 `body.RequestID`，缺省时为空，而入库的是服务端生成值（P1-2） |

---

## 4. Step 3 — 可读性检查

| 结果 | 说明（违规写 Ax.x 与 `path:行`） |
|------|--------------------------------|
| ✅ | 包注释、导出符号注释齐全（A7.1 等价）；`gofmt -l .` 无输出；import 分组与 ASCII 排序正确（A2.3/A2.4）；行宽 ≤120（A3.4）；无空错误分支（A5.2） |
| ⚠️ P2 | `internal/service/todo_service.go:40-45` `NewTodoService(repo, registries ...*metrics.Registry)` 仅取第一个变参，接口语义隐晦（P2-8）；`main.go:58` `verifier == nil` 恒假死条件（P2-1）；`internal/handler/todo_handler.go:25` `HeaderRequestID`、`internal/errcode/code.go:84-97` 三个构造器未被引用（P2-3） |
| N/A(非 Java) | A1.1、A1.3、A2.2、A3.1、A5.1、A5.4、A6.x、A7.2 Javadoc 标签顺序 |

---

## 5. Step 4 — 可靠性检查

| 域 | 参考 | 结果 | 等级 | 说明（列命中 ID 或「已扫无命中」） |
|----|------|------|------|-------------------------------------|
| 可靠性 | `reliability-checklist.md` G1–G17 | ⚠️ | P1/P2 | **G11.1** 请求体无大小上限，`json.NewDecoder(r.Body)` 直接解码：`internal/handler/todo_handler.go:148-155`（P1-1）；**G16.2** 日志 requestId 取 `body.RequestID`，缺省为空与实际入库 requestID 脱节：`todo_handler.go:172,175,182,192`（P1-2）；**G16.1** 指标仅有均值缺 P95/P99：`internal/metrics/metrics.go:83-93`（P1-3）；**G17.1** 开关每请求 `os.ReadFile` 且读失败/无法识别时回退开启（fail-open）：`internal/feature/switch.go:33-45`（P2-5）；**G7.1** DB 操作未单独设 1s 超时：`todo_handler.go:138-139`（P2-10）；**G9.2/G8.4/G16.3** 已修复（Server 超时、优雅关闭、slog 分级）；G1/G2（系分 A09 明确不做幂等）/G3/G4/G5/G6/G14/G15 已扫无命中 |
| 安全 | `security-checklist.md` S1–S10 | ⚠️ | P1/P2 | **S1.2/输入防护** 请求体无 `http.MaxBytesReader` 限制，超大 body 可耗尽内存/CPU：`todo_handler.go:148-155`（P1-1）；**S8.1** 已修复：`internal/auth/identity.go:57-84` HMAC-SHA256 校验 + 5 分钟窗，密钥为空快速拒绝；**S8.2** 已修复仅 POST；**S1.1** SQL 全 `?` 占位符 ✅（`todo_repository.go:28-44`）；**S9.1** 密钥/DSN 来自环境变量 ✅；**S9.2** 不打印 description 全文 ✅；**S9.4** `crypto/rand` ✅；**S8.3** 签名 5 分钟窗内无 nonce 可重放，注释「防止重放攻击」表述偏强：`identity.go:63-83`（P2-6）；**S8.4** `/metrics` 与业务同端口无访问控制，暴露内部指标：`main.go:72`（P2-2）；S3/S4/S5/S6/S7/S10 已扫无命中 |
| Bug 模式 | `bug-pattern-checklist.md` B/M/I（120） | ✅ | — | 预扫 `scan-all-rules.sh` 输出：`87 findings (P0=0, P1=0, P2=87)`，全部为 `[P2] A1.3 — TabCharacter`（Go `gofmt` 用 Tab，误报 N/A）。LLM 复核：`errors.As`/`Unwrap` 使用正确（`errcode/code.go:42-52`、`todo_handler.go:167-179`）；`hmac.Equal` 常量时间比较（`identity.go:80`）；`Limiter.Allow` 锁内操作并发安全（`limiter.go:42-61`）；`Switch.Enabled` 无共享写；无忽略 error、无死循环/递归 |

---

## 6. Step 5 — 自定义扩展检查

| 域 | 参考 | 结果 | 等级 | 说明（列命中 ID 或「未启用自定义规则」） |
|----|------|------|------|------------------------------------------|
| 自定义扩展 | `customized-checklist.md` U* | N/A | — | N/A(未启用自定义规则) |

---

## 7. 结论

- **合并建议**：**通过（无 P0 阻塞项）**，P1 建议合并前后续修复
- **上轮 P0 核销**：
  1. P0-1 鉴权 ✅ `internal/auth/identity.go` + `todo_handler.go:121-129`（HMAC 签名校验，`TestCreate_ForgedHeadersRejected` 通过）
  2. P0-2 埋点 ✅ `internal/metrics/metrics.go` + handler/service 埋点 + `main.go:54,67,72`（`TestCreate_Success` 校验 `requests_total`）
  3. P0-3 根因日志 ✅ `errcode.InternalErrorWithCause` + `BizError.Cause/Unwrap` + handler `slog.Error`（`TestCreate_InternalErrorWithCause` 通过且不泄露根因）
- **本轮 P0**：无
- **本轮 P1**：
  1. **P1-1** `G11.1` / `S1.2` `internal/handler/todo_handler.go:148-155` — 请求体无大小上限（未用 `http.MaxBytesReader` / `MaxBytesReader` 限流），超大 JSON 可造成内存与 CPU 消耗；建议在解码前限制（如 ≤ 8KB，与 1024 字符 description 上限匹配）
  2. **P1-2** `G16.2` / `REQ-11` `internal/handler/todo_handler.go:172,175,182,192` — 日志中 `requestId` 取 `body.RequestID`，调用方未传时为空串；而入库 requestID 由 `todo_service.go:68-69` 生成，默认路径下日志与数据无法关联，不满足系分 §6.5「记录请求 traceId/requestId」与 §7.1 指标关联诉求
  3. **P1-3** `G16.1` / `REQ-11` `internal/metrics/metrics.go:83-93` — 仅输出平均耗时，缺 P95/P99 分位；系分 §6.5 明确要求 P95/P99 耗时并作为 `P95 > 300ms` 告警依据
- **本轮 P2**：
  1. **P2-1** `main.go:58` — `verifier == nil` 恒为假（`NewVerifier` 从不返回 nil），死条件
  2. **P2-2** `main.go:72` — `/metrics` 与业务同端口且无访问控制，建议独立内网端口或加鉴权
  3. **P2-3** `internal/handler/todo_handler.go:25`、`internal/errcode/code.go:84-97` — `HeaderRequestID` 与 3 个错误构造器未使用（死代码）
  4. **P2-4** `internal/errcode/code.go:15-17` — 新增 TODO_006~TODO_008 未回写 design.md 错误码表与 §6.5 错误码分布说明
  5. **P2-5** `internal/feature/switch.go:33-45` — 每请求读开关文件（热路径 IO）；读取失败/内容无法识别时回退默认开启（fail-open），应急场景建议明确策略
  6. **P2-6** `internal/auth/identity.go:63-83` — 仅 5 分钟时间窗校验，无 nonce/一次性签名，窗口内可重放；注释表述偏强
  7. **P2-7** `internal/metrics/metrics.go:83-93` — `Snapshot` 未做 nil 接收者保护，与其他方法不一致
  8. **P2-8** `internal/service/todo_service.go:40-45` — 变参 `registries ...*metrics.Registry` 仅取第一个，约定隐晦
  9. **P2-9** `internal/service/todo_service.go:70-72` 等 — 上轮未修项仍在：requestId 超长静默截断（P2-3）、缺 title 返回 TODO_002 与 TODO_001 交叉（P2-4）、PK 名 `PRIMARY`（P2-5）、repository 无单测（P2-7），fix-report 已声明保留
  10. **P2-10** `internal/handler/todo_handler.go:138-139` — 系分 §6.3 数据库操作超时 1s 未单独设置（仅请求级 3s ctx）
  11. **P2-11** `internal/metrics/metrics.go` — 缺系分 §7.1「新增待办成功条数按租户与时间维度」指标
- **一句话**：上轮 3 个 P0（鉴权、监控、根因日志）已全部真实修复且编译/单测/vet/gofmt 全部通过，核心功能与系分一致；剩余为加固类 P1（请求体大小、默认 requestId 日志、P95/P99 指标）与文档同步类 P2，不阻塞合并。

---

## 7.1 问题片段（必填）

> 说明：本次变更无 `.java` 文件，片段均为 Go 源文件（规则 ID 按清单等价映射）。

- **P1** `G11.1`/`S1.2` `internal/handler/todo_handler.go:148-155` — 解码请求体前未限制大小。
  片段范围：`internal/handler/todo_handler.go:148-155`

```go
L148|var body createTodoRequest
L149|decoder := json.NewDecoder(r.Body)
L150|if err := decoder.Decode(&body); err != nil {
L151|	resultCode = errcode.ParamInvalid
L152|	slog.Warn("todo create rejected: invalid json", "result", resultCode, "tenantId", tenantID, "creatorId", creatorID, "err", err.Error())
L153|	writeJSON(w, http.StatusOK, apiResponse{Result: resultCode, Msg: errcode.MsgParamInvalid})
L154|	return
L155|}
```

- **P1** `G16.2`/`REQ-11` `internal/handler/todo_handler.go:171-176` — 日志 requestId 取 `body.RequestID`，缺省为空。
  片段范围：`internal/handler/todo_handler.go:171-176`

```go
L171|slog.Error("todo create failed with cause", "result", resultCode,
L172|	"tenantId", tenantID, "creatorId", creatorID, "requestId", body.RequestID, "err", bizErr.Cause.Error())
L173|} else {
L174|	slog.Warn("todo create rejected: biz error", "result", resultCode,
L175|		"tenantId", tenantID, "creatorId", creatorID, "requestId", body.RequestID, "msg", bizErr.Msg)
L176|}
```

- **P1** `G16.1`/`REQ-11` `internal/metrics/metrics.go:86-91` — 仅输出平均耗时，无 P95/P99。
  片段范围：`internal/metrics/metrics.go:86-91`

```go
L86|snap := map[string]interface{}{
L87|	"requests_total":            copyMap(r.requests),
L88|	"request_duration_avg_ms":   avg(r.requestDurationSumMs, r.requestDurationCount),
L89|	"db_insert_total":           copyMap(r.dbInsert),
L90|	"db_insert_duration_avg_ms": avg(r.dbDurationSumMs, r.dbDurationCount),
L91|}
```

- **P2** `main.go:57-60` — `NewVerifier` 不返回 nil，`verifier == nil` 为死条件。
  片段范围：`main.go:57-60`

```go
L57|verifier := auth.NewVerifier(os.Getenv("TODO_AUTH_SECRET"))
L58|if verifier == nil || os.Getenv("TODO_AUTH_SECRET") == "" {
L59|	slog.Warn("TODO_AUTH_SECRET is empty, all /api/todo/create requests will be rejected as unauthorized")
L60|}
```

- **P2** `internal/feature/switch.go:33-39` — 每请求读文件且读失败回退默认开启。
  片段范围：`internal/feature/switch.go:33-39`

```go
L33|if s.filePath != "" {
L34|	if data, err := os.ReadFile(s.filePath); err == nil {
L35|		if v, ok := parseBool(strings.TrimSpace(string(data))); ok {
L36|			return v
L37|		}
L38|	}
L39|}
```

- **P2** `internal/auth/identity.go:72-82` — 仅时间窗校验，无可重放防护标识。
  片段范围：`internal/auth/identity.go:72-82`

```go
L72|if v.now().Sub(time.Unix(seconds, 0)).Abs() > v.maxSkew {
L73|	return Identity{}, ErrTimestampExpired
L74|}
L75|provided, err := hex.DecodeString(signature)
L76|if err != nil {
L77|	return Identity{}, ErrInvalidSignature
L78|}
L79|expected := sign(v.secret, tenantID, creatorID, timestamp)
L80|if !hmac.Equal(expected, provided) {
L81|	return Identity{}, ErrInvalidSignature
L82|}
```

- **P2** `internal/service/todo_service.go:40-45` — 变参仅取第一个 Registry。
  片段范围：`internal/service/todo_service.go:40-45`

```go
L40|func NewTodoService(repo repository.TodoRepository, registries ...*metrics.Registry) *TodoServiceImpl {
L41|	svc := &TodoServiceImpl{repo: repo, now: time.Now}
L42|	if len(registries) > 0 {
L43|		svc.metrics = registries[0]
L44|	}
L45|	return svc
L46|}
```

---

## 8. 修复任务列表

### P0

无（上轮 P0-1/P0-2/P0-3 均已核销）

### P1

- [ ] **P1** `internal/handler/todo_handler.go:148-155` — 解码前使用 `http.MaxBytesReader` 限制请求体大小（建议 ≤ 8KB），超限返回 TODO_001
- [ ] **P1** `internal/handler/todo_handler.go:172,175,182,192` — 日志统一使用服务端生成/实际的 `requestId`（如由 service 返回或在 handler 缺省生成），避免默认路径日志 requestId 为空
- [ ] **P1** `internal/metrics/metrics.go:83-93` — 补充 P95/P99 耗时分位（或接入 Prometheus histogram），支撑 §6.5 告警阈值

### P2（可选）

- [ ] **P2** `main.go:58` — 移除 `verifier == nil` 死条件
- [ ] **P2** `main.go:72` — `/metrics` 使用独立内网端口或增加访问控制
- [ ] **P2** `internal/handler/todo_handler.go:25`、`internal/errcode/code.go:84-97` — 删除未使用的常量与错误构造器（或实际使用）
- [ ] **P2** `internal/errcode/code.go:15-17` — 将 TODO_006~TODO_008 回写 design.md 错误码表与 §6.5 说明
- [ ] **P2** `internal/feature/switch.go:33-45` — 缓存开关文件（mtime/间隔）并明确失败时的开关策略
- [ ] **P2** `internal/auth/identity.go:63-83` — 增加 nonce 防重放或修正注释表述
- [ ] **P2** `internal/metrics/metrics.go:83-93` — `Snapshot` 增加 nil 接收者保护
- [ ] **P2** `internal/service/todo_service.go:40-45` — 将 `registries ...` 改为显式参数或函数 Option
- [ ] **P2** `internal/service/todo_service.go:70-72` 等 — 处理上轮遗留项（requestId 截断/错误码交叉/PK 命名/repository 单测）
- [ ] **P2** `internal/handler/todo_handler.go:138-139` — 为 DB 操作设置 1s 超时（`context.WithTimeout` 于 service/repository）
- [ ] **P2** `internal/metrics/metrics.go` — 增加按租户/时间维度的新增成功条数指标
