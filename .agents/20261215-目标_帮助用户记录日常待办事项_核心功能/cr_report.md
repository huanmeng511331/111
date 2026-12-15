# Code Review Report

> **Change** `20261215-目标_帮助用户记录日常待办事项_核心功能` · **分支/Commit** `task/DEV-d885ee0d-78e2-11f1-8f3f-75954cb1c56f-...` / `b29a9b9` · **日期** `2026-12-15` · **审查者** AI
>
> **AI**：等级 **P0 / P1 / P2**；G/S 以 checklist 行内定义为准；Bug 模式以 `bug-pattern-checklist.md` 表头为准（Blocker→P0、Major→P1、Info→P2）。已先运行 `scan-all-rules.sh` 并将要点并入 §5，再写 LLM 结论。
>
> **语言说明**：仓库为 Go 1.23 单体工程（`go.mod`，系分假设 A01），本次变更**无 `.java` 文件**。技能 Java 守卫要求终止，但本节点要求产出 `cr_report.md` 与 `blocker_count`，故按 Java 审查规则的 Go 等价语义完成全量评审；Java 专属条目标注 `N/A(非 Java)`。

---

## 1. 审查范围

| 项 | 值 |
|----|-----|
| `.java` 文件数 | `0`（Go 源文件 6 个 + Go 测试 2 个 + SQL 1 个 + 文档/依赖 5 个） |
| 变更行数 | `+864 / -2`（commit `b29a9b9`，14 files changed） |

| 类/接口 | 路径 | 角色（可选） |
|---------|------|--------------|
| `main` / `mux` | `main.go` | 进程入口、依赖装配、路由注册 |
| `TodoItem` / `CreateTodoRequest` / `CreateTodoResponse` | `internal/model/todo.go` | 实体与出入参 |
| `BizError` / 错误码常量 | `internal/errcode/code.go` | 错误码 TODO_001~TODO_005 |
| `TodoRepository` / `MySQLTodoRepository` | `internal/repository/todo_repository.go` | 参数化 INSERT 仓储 |
| `TodoService` / `TodoServiceImpl` | `internal/service/todo_service.go` | 业务规则 R01~R07 与审计字段填充 |
| `TodoHandler` | `internal/handler/todo_handler.go` | `POST /api/todo/create` 协议适配 |
| 单测 | `internal/service/todo_service_test.go`、`internal/handler/todo_handler_test.go` | 9 + 5 个用例 |
| 建表脚本 | `migrations/20261215_create_todo_item.sql` | `todo_item` 表（系分 5.1.1.1） |

**动态验证说明**：本环境 `go` / `gofmt` 不可用（`command not found`），无法执行 `go build` / `go vet` / `go test`；已降级为静态审查，未重新运行编译与单测（`impl.md` 声称已通过，本次未复验）。

---

## 2. 问题计数

| P0 | P1 | P2 |
|----|----|-----|
| 3 | 5 | 7 |

> 说明：P0-3 为 §5 中 G16.4/G16.2 合并表述；P2-6 含可读性测试问题两处；P2-5 属文档/表规范提示。

---

## 3. Step 2 — 功能（REQ）

### REQ-1: `POST /api/todo/create` 接口与入参

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 路由注册与入参字段 | ⚠️ | design.md §4.1 W01「POST /api/todo/create」；§5.1.2 入参 title/description/requestId | `main.go:34-35`、`internal/handler/todo_handler.go:24-29,60-99` | 路径与 JSON 字段一致；`HandleFunc` 未校验 HTTP Method，GET 亦可触发写入（P1-1） |

### REQ-2: 身份上下文由服务端获取、禁止客户端传入

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 请求体不接受 tenantId/creatorId | ✅ | design.md §5.1.2 业务规则「创建人与租户由服务端从登录态上下文获取，禁止调用方传入」；R05 | `todo_handler.go:24-29`（body 仅 title/description/requestId）、`todo_handler.go:93-99` | 结构与赋值均符合 |
| 登录态校验（R01 / TODO_004） | ❌ | design.md §5.1.3.1 R01「必须存在有效登录态，能解析出 tenantId 与 creatorId」；§6.4.2.3「全局统一拦截器校验登录态，未登录返回 TODO_004；不设置白名单」 | `todo_handler.go:65-73`（仅判断 `X-Tenant-Id`/`X-Creator-Id` 非空）、`todo_handler.go:19-20`、`main.go:34-35`（无认证中间件） | 任意调用方手工设置两个请求头即可冒充任意租户/用户创建记录；无登录态解析校验（P0-1） |

### REQ-3: title 校验

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 为空/纯空白/超 128 → TODO_002 | ✅ | design.md §5.1.3.1 R02；§5.1.2 错误码 TODO_002 | `internal/service/todo_service.go:56-59`、测试 `todo_service_test.go:81-108,151-159` | trim 后 rune 计数，128 通过、129 拒绝、中文 128 通过 |

### REQ-4: description 校验

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 选填、trim、≤1024、超长 → TODO_003 | ✅ | design.md §5.1.3.1 R03/R04 | `todo_service.go:61-64`、测试 `todo_service_test.go:110-124` | 缺省零值为空串；1024 通过、1025 拒绝 |

### REQ-5: 审计字段服务端生成

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| tenant_id/creator_id/is_deleted/version/gmt_create/gmt_modified | ✅ | design.md §5.1.3.1 R05 | `todo_service.go:73-84`、`todo_repository.go:28-44` | is_deleted=0、version=0、GmtCreate=GmtModified=now |

### REQ-6: 同名允许重复

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 无唯一约束 | ✅ | design.md R06；§3 模型说明 | `migrations/20261215_create_todo_item.sql:13-14` | 仅 PK(id) 与普通索引，无唯一键 |

### REQ-7: requestId 处理

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 缺省自动生成 ≤64 | ✅ | design.md R07 | `todo_service.go:66-71,100-106` | 32 位 hex（crypto/rand），失败降级时间串 |
| 超长处理 | ⚠️ | design.md §5.1.2 入参「requestId 长度 ≤ 64」 | `todo_service.go:69-71` | 超长静默截断而非返回 TODO_001，与入参约束不一致（P2-3） |

### REQ-8: 统一出参

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| `{result,msg,data}`、OK/SUCCESS、todoId/title/description/gmtCreate | ✅ | design.md §5.1.2 出参/响应示例（gmtCreate 格式 yyyy-MM-dd HH:mm:ss） | `todo_handler.go:31-44,116-125`、测试 `todo_handler_test.go:37-59` | 格式 `2006-01-02 15:04:05` 匹配 |

### REQ-9: 错误码语义

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| TODO_001~TODO_005 定义与返回 | ⚠️ | design.md §5.1.1.2 枚举；§5.1.2 错误码表 | `internal/errcode/code.go:7-60`、`todo_handler.go:85-113`、`todo_service.go:49-54,86-89` | 5 个错误码齐全且语义一致；缺失 title 走 TODO_002（与「事项名称不合法（为空）」一致），与 TODO_001「缺少必填参数」有交叉，提示项 P2-4 |

### REQ-10: 表结构

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| todo_item 10 字段与索引 | ✅ | design.md §5.1.1.1 | `migrations/20261215_create_todo_item.sql:1-15` | 类型/默认值/NOT NULL/索引列顺序均一致；PK 约束名 MySQL 内建（P2-5） |

### REQ-11: 非功能要求

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 超时（请求 3s / DB 1s） | ✅ | design.md §6.3「接口超时（如 3s）与数据库操作超时（如 1s）」 | `todo_handler.go:62-63` | ctx 3s；DB 1s 未显式设置，由 ctx 兜底（P2 提示） |
| 监控埋点 | ❌ | design.md §6.5「关键监控点：QPS、成功率、错误码分布、P95/P99、DB 写入耗时与失败率」；§7.1 | `todo_handler.go:24-135`、`main.go:16-45`（无 metrics/log 结构化埋点） | 无任何指标埋点与结构化日志（P0-2） |
| 限流（单用户 10 QPS） | ❌ | design.md §6.3「对 /api/todo/create 按租户/用户维度限流（如单用户 10 QPS）」 | `main.go:34-42` | 无实现（P1-2） |
| 功能开关/应急 | ❌ | design.md §7.3「新增待办接口配置功能开关」 | `main.go:34-42` | 无开关（P1-3） |
| 多副本无状态/优雅关闭 | ⚠️ | design.md §6.1/部署说明 | `main.go:42-44` | `ListenAndServe` 无优雅关闭与 Read/Write 超时（P1-4/P2-2） |

---

## 4. Step 3 — 可读性检查

| 结果 | 说明（违规写 Ax.x 与 `path:行`） |
|------|--------------------------------|
| ✅ | 包注释、导出符号注释齐全（A7.1 等价）；文件顺序 package→import→body 符合 `gofmt`；导入分组（标准库/第三方/本地）与 ASCII 排序正确（A2.3/A2.4）；行宽均 ≤120（A3.4）；无空 catch（A5.2，Go error 均处理或返回）（`todo_repository.go:45-51`、`todo_handler.go:101-114`、`todo_service.go:86-89`） |
| ⚠️ P2-1 | `internal/service/todo_service.go:37-40` 与 `internal/repository/todo_repository.go:13-15` 定义了同形的 `TodoRepository` 接口，服务包自造接口却仍导入 repository 包（`todo_service.go:14,43`），增加理解成本 |
| ⚠️ P2-6 | `internal/handler/todo_handler_test.go:97` 使用 `strings.Repeat(" ", 1)+"{...}"` 拼接请求体以触发内部错误，可读性差且实际因 JSON 前导空格仍可解析而走到 stub 错误，意图不清晰（且测试 `TestCreate_InternalError` 断言 TODO_005 仅因 stub 返回 `InternalErrorError()`，未真正覆盖 handler 兜底分支——handler 中非 BizError 才走 TODO_005） |
| N/A(非 Java) | A1.1（文件名=类名）、A1.3 Tab（Go gofmt 用 Tab）、A2.2 import *、A3.1 K&R（gofmt 风格）、A5.1 @Override、A5.4 finalize、A6.1/A6.3/A6.5、A7.2 Javadoc 标签顺序 |

---

## 5. Step 4 — 可靠性检查

| 域 | 参考 | 结果 | 等级 | 说明（列命中 ID 或「已扫无命中」） |
|----|------|------|------|-------------------------------------|
| 可靠性 | `reliability-checklist.md` G1–G17 | ❌ | P0/P1/P2 | **G16.1** 核心链路无成功率/耗时/调用量埋点：`internal/handler/todo_handler.go:24-135`、`main.go:16-45`（P0-2）；**G16.3** 日志级别不分（`log.Printf` 混用成功/失败）：`todo_handler.go:41,108,133`（P1）；**G9.2** `http.ListenAndServe` 未配置 Read/Write/Idle 超时：`main.go:42`（P1-4）；**G17.1** 无功能开关：`main.go:34-42`（P1-3）；**G8.4** 无优雅关闭（信号处理+`srv.Shutdown`）：`main.go:42-44`（P2-2）；**G11.1** `internal/repository/todo_repository.go` 无单测（impl.md 已声明，P2-7）；**G14.4** `GmtCreate.Format("2006-01-02 15:04:05")` 未显式指定时区：`todo_handler.go:123`（P2-6）；**G11.3/G11.4** 入参 nil/空白/边界已防御（`todo_service.go:49-64`）✅；G1/G2（系分 A09 明确不做幂等）/G3/G4/G5/G6/G7/G10/G12/G13/G15/G16.2（错误日志含 tenant/creator/requestId，但失败时未打印 err 的栈在 handler 的 BizError 分支未记日志）/G16.4 已扫无命中 |
| 安全 | `security-checklist.md` S1–S10 | ❌ | P0/P1 | **S8.1** 接口未接入真实鉴权，身份仅信任请求头：`internal/handler/todo_handler.go:65-73`、`main.go:34-35`（P0-1）；**S8.2** 未限定 POST，GET 可触发写操作：`main.go:35`（P1-1）；**S1.1** SQL 全 `?` 占位符：`internal/repository/todo_repository.go:28-44` ✅；**S9.1** 密钥/DSN 来自环境变量：`main.go:17-20` ✅；**S9.2** 不打印 description 全文：`todo_handler.go:108` ✅；**S9.4** `crypto/rand` 生成随机：`todo_service.go:6,100-106` ✅；S2（JSON 输出+前端/网关转义，与系分 §6.4.3.2 一致）/S3/S4/S5/S6/S7/S10 已扫无命中/N/A |
| Bug 模式 | `bug-pattern-checklist.md` B/M/I（120） | ✅（脚本无命中，LLM 复核 Go 等价） | — | 预扫 `scan-all-rules.sh` 输出：`33 findings (P0=0, P1=0, P2=33)`，全部为 `[P2] A1.3 TabCharacter: main.go:*`，复核为 Go 缩进规则误报（N/A）。LLM 复核：错误均判断/包装（`todo_repository.go:45-51`）；无递归/死循环/并发共享状态；`rand.Read` 失败有降级（`todo_service.go:102-104`）；rune 计数与截断避免 UTF-8 截断（`todo_service.go:57,62,109-115`）；时间格式正确（`2006-01-02 15:04:05`）。Java 专属 B042~B044（JUnit）等 N/A |

---

## 6. Step 5 — 自定义扩展检查

| 域 | 参考 | 结果 | 等级 | 说明（列命中 ID 或「未启用自定义规则」） |
|----|------|------|------|------------------------------------------|
| 自定义扩展 | `customized-checklist.md` U* | N/A | — | N/A(未启用自定义规则)；文件仅含示例项 U1.1（Java `@Valid`），本项目未配置 |

---

## 7. 结论

- **合并建议**：**阻止合并**
- **P0**：
  1. **P0-1** `S8.1` / `REQ-2` `internal/handler/todo_handler.go:65-73` — 无登录态认证拦截器，仅凭 `X-Tenant-Id`/`X-Creator-Id` 非空即信任身份，任意调用方可伪造租户/创建人；系分 §6.4.2.3 要求「全局统一拦截器校验登录态，未设置白名单」
  2. **P0-2** `G16.1` / `REQ-11` `internal/handler/todo_handler.go:24-135`、`main.go:16-45` — 核心链路无成功率/耗时/调用量/错误码分布埋点与结构化日志，违反系分 §6.5、§7.1
  3. **P0-3** `G16.4` / `REQ-11` `internal/handler/todo_handler.go:103-107` — 业务错误（BizError）分支未记录任何日志；且 service 层把仓储原始错误吞为 `InternalErrorError()`（`internal/service/todo_service.go:86-89`），DB 异常根因在 handler 日志中仅剩 `TODO_005: 系统内部错误`，无法排障（根因丢失）
- **P1**：
  1. **P1-1** `S8.2` `main.go:35` / `internal/handler/todo_handler.go:61` — 路由未校验 HTTP Method，GET 亦可写入
  2. **P1-2** `REQ-11` `main.go:34-42` — 未实现系分 §6.3 要求的按租户/用户限流（单用户 10 QPS）
  3. **P1-3** `G17.1` `main.go:34-42` — 未实现系分 §7.3 要求的接口功能开关，异常时无法快速关闭入口
  4. **P1-4** `G9.2` `main.go:42` — `http.ListenAndServe` 使用默认 Server，无 Read/Write/Idle 超时，慢连接可耗尽资源
  5. **P1-5** `G16.3` `internal/handler/todo_handler.go:41,108,133` — 日志无级别区分（业务错误 vs 系统错误均 `log.Printf`），干扰告警
- **P2**：
  1. **P2-1** `internal/service/todo_service.go:37-40` — 重复定义 `TodoRepository` 接口并同时依赖 `repository.TodoRepository`，冗余
  2. **P2-2** `main.go:42-44` — 无优雅关闭（`signal` + `srv.Shutdown`），发布时在途请求被中断
  3. **P2-3** `internal/service/todo_service.go:69-71` — 超长 requestId 被静默截断，与系分「长度 ≤ 64」入参约束不一致（宜返回 TODO_001）
  4. **P2-4** `internal/service/todo_service.go:56-59` — 缺失 title 返回 TODO_002 而非 TODO_001，与系分 §5.1.2 错误码表存在交叉，建议统一
  5. **P2-5** `migrations/20261215_create_todo_item.sql:13` — 主键约束名与系分 `pk_todo_item` 不一致（MySQL 内建 `PRIMARY`），文档需备注
  6. **P2-6** `internal/handler/todo_handler.go:123` — `gmtCreate` 格式化未显式指定时区；`internal/handler/todo_handler_test.go:97` 请求体拼接意图不清
  7. **P2-7** `internal/repository/todo_repository.go` — 仓储层无单测，SQL 占位符与插入路径仅静态确认（impl.md 已声明）
- **一句话**：功能最小闭环与参数校验、SQL 参数化、表结构基本符合系分，但身份认证缺失（P0）与可观测性/应急能力未落地（P0/P1），难以在线上安全运行，需修复后合并。

---

## 7.1 问题片段（必填）

> 说明：本次变更无 `.java` 文件，片段均为 Go 源文件（规则 ID 按清单等价映射）。

- **P0** `S8.1` `internal/handler/todo_handler.go:65-73` — 仅检查请求头非空即信任身份，无登录态认证。  
  片段范围：`internal/handler/todo_handler.go:65-73`

```go
L65|tenantID := r.Header.Get(HeaderTenantID)
L66|creatorID := r.Header.Get(HeaderCreatorID)
L67|if tenantID == "" || creatorID == "" {
L68|    writeJSON(w, http.StatusOK, apiResponse{
L69|        Result: errcode.Unauthorized,
L70|        Msg:    errcode.MsgUnauthorized,
L71|    })
L72|    return
L73|}
```

- **P0** `G16.1` `internal/handler/todo_handler.go:116-125` — 成功/失败路径均无耗时、结果码指标埋点。  
  片段范围：`internal/handler/todo_handler.go:116-125`

```go
L116|writeJSON(w, http.StatusOK, apiResponse{
L117|    Result: errcode.ResultOK,
L118|    Msg:    errcode.MsgSuccess,
L119|    Data: createTodoData{
L120|        TodoID:      resp.TodoID,
L121|        Title:       resp.Title,
L122|        Description: resp.Description,
L123|        GmtCreate:   resp.GmtCreate.Format("2006-01-02 15:04:05"),
L124|    },
L125|})
```

- **P0** `G16.4`/`G16.2` `internal/handler/todo_handler.go:101-108` 与 `internal/service/todo_service.go:86-89` — BizError 分支不打日志；仓储原始错误被替换为 `InternalErrorError()`，根因丢失。  
  片段范围：`internal/service/todo_service.go:86-89`

```go
L86|id, err := s.repo.Insert(ctx, item)
L87|if err != nil {
L88|    return nil, errcode.InternalErrorError()   // 问题：丢弃 err，调用方无法记录根因
L89|}
```

- **P1** `S8.2` `main.go:34-35` — 路由未校验 HTTP Method，GET 也可触发写入。  
  片段范围：`main.go:34-35`

```go
L34|mux := http.NewServeMux()
L35|mux.HandleFunc("/api/todo/create", h.Create)   // 问题：未限制 POST
```

- **P1** `G17.1` / `REQ-11` `main.go:34-42` — 无限流、无功能开关。  
  片段范围：`main.go:34-42`

```go
L34|mux := http.NewServeMux()
L35|mux.HandleFunc("/api/todo/create", h.Create)
L37|addr := os.Getenv("TODO_LISTEN_ADDR")
L38|if addr == "" {
L39|    addr = ":8080"
L40|}
L41|log.Printf("todo-service listening on %s", addr)
L42|if err := http.ListenAndServe(addr, mux); err != nil {   // 问题：默认 Server 无超时
L43|    log.Fatalf("server exit: %v", err)
L44|}
```

- **P2** `internal/service/todo_service.go:37-43` — 重复定义仓储接口，字段/构造函数使用另一接口。  
  片段范围：`internal/service/todo_service.go:37-45`

```go
L37|// TodoRepository 服务层依赖的最小仓储能力（与 repository.TodoRepository 兼容）。
L38|type TodoRepository interface {
L39|    Insert(ctx context.Context, item *model.TodoItem) (int64, error)
L40|}
L42|// NewTodoService 创建待办事项服务实例。
L43|func NewTodoService(repo repository.TodoRepository) *TodoServiceImpl {
L44|    return &TodoServiceImpl{repo: repo, now: time.Now}
L45|}
```

- **P2** `internal/service/todo_service.go:66-71` — 超长 requestId 静默截断，与入参约束不符。  
  片段范围：`internal/service/todo_service.go:66-71`

```go
L66|requestID := strings.TrimSpace(req.RequestID)
L67|if requestID == "" {
L68|    requestID = generateRequestID()
L69|} else if utf8.RuneCountInString(requestID) > MaxRequestIDLength {
L70|    requestID = truncateRunes(requestID, MaxRequestIDLength)   // 问题：应返回 TODO_001
L71|}
```

- **P2** `internal/handler/todo_handler_test.go:94-103` — 请求体拼接意图不清且未覆盖 handler 的真实非 BizError 兜底分支。  
  片段范围：`internal/handler/todo_handler_test.go:94-103`

```go
L94|func TestCreate_InternalError(t *testing.T) {
L95|    h := NewTodoHandler(&stubService{err: errcode.InternalErrorError()})
L96|    rec := httptest.NewRecorder()
L97|    h.Create(rec, newRequest(strings.Repeat(" ", 1)+`{"title":"t"}`, "t1", "u1"))
L98|    var out apiResponse
L99|    _ = json.Unmarshal(rec.Body.Bytes(), &out)
L100|    if out.Result != "TODO_005" {
L101|        t.Fatalf("expected TODO_005, got %v", out.Result)
L102|    }
L103|}
```

- **P2** `migrations/20261215_create_todo_item.sql:13-14` — 主键约束名与系分 `pk_todo_item` 不一致（MySQL 内建名）。  
  片段范围：`migrations/20261215_create_todo_item.sql:13-14`

```sql
L13|    PRIMARY KEY (id),
L14|    KEY idx_todo_item_tenant_creator_time (tenant_id, creator_id, gmt_create)
```

---

## 8. 修复任务列表

### P0

- [ ] **P0** `internal/handler/todo_handler.go:65-73` — 接入真实登录态认证（网关/统一拦截器校验签名或会话，解析 tenantId/creatorId），拒绝仅凭明文请求头伪造身份
- [ ] **P0** `internal/handler/todo_handler.go:24-135`、`main.go:16-45` — 为 `/api/todo/create` 补充成功率、耗时、错误码分布、DB 写入耗时/失败率埋点（系分 §6.5/§7.1）
- [ ] **P0** `internal/service/todo_service.go:86-89` — 保留并返回/包装仓储原始错误，使 handler 在非业务错误分支记录根因日志；BizError 分支同时输出结构化日志（含 tenant/creator/requestId/错误码）

### P1

- [ ] **P1** `main.go:35` — 路由仅允许 POST，其他方法返回约定错误码
- [ ] **P1** `main.go:34-42` — 按系分 §6.3 实现租户/用户维度限流（如 10 QPS），超限返回限流提示
- [ ] **P1** `main.go:34-42` — 按系分 §7.3 增加功能开关，异常时可快速关闭入口
- [ ] **P1** `main.go:42` — 使用自定义 `http.Server` 配置 ReadTimeout/WriteTimeout/IdleTimeout
- [ ] **P1** `internal/handler/todo_handler.go:41,108,133` — 区分日志级别（业务失败 WARN，系统异常 ERROR，成功 INFO）

### P2（可选）

- [ ] **P2** `internal/service/todo_service.go:37-40` — 移除重复的 `TodoRepository` 接口定义，统一使用 `repository.TodoRepository`
- [ ] **P2** `main.go:42-44` — 增加信号监听与 `srv.Shutdown` 优雅关闭
- [ ] **P2** `internal/service/todo_service.go:66-71` — requestId 超长返回 TODO_001（或更新系分为截断语义）
- [ ] **P2** `internal/service/todo_service.go:56-59` — 明确缺失 title 与空 title 的错误码归属并同步系分
- [ ] **P2** `migrations/20261215_create_todo_item.sql:13` — 在系分/文档中说明主键名为 MySQL 内建 `PRIMARY`
- [ ] **P2** `internal/handler/todo_handler.go:123` — 格式化 `gmtCreate` 时显式指定时区；`internal/handler/todo_handler_test.go:97` 清理拼接写法并覆盖非 BizError 兜底分支
- [ ] **P2** `internal/repository/todo_repository.go` — 补充仓储层单测或引入 sqlmock（需评估依赖）
