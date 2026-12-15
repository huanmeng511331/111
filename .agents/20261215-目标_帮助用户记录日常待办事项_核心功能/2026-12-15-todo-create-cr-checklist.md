# Code Review Checklist — todo-create（2026-12-15）

> Change：`20261215-目标_帮助用户记录日常待办事项_核心功能`（stage: coding / round 1，commit `b29a9b9`）
> 审查技能：`dtazziboot-java-code-review`
> **Java 守卫说明**：本次变更**不含任何 `.java` 文件**（仓库为 Go 1.23 单体工程 `todo-service`，`go.mod`）。按技能要求「无 `.java` 文件则终止」，但本节点交付物硬约束要求产出 `cr_report.md` 与 `blocker_count`，故按 Go 等价规则（分层/命名/错误处理/G/S/A 规则平移）完成结构化评审，Java 专属条目（A1.1/A3.1/Javadoc/B042~B044 等）标 `N/A(非 Java)`。同时已记录：**仓库内不存在 Java 实现**，与 `design.md` 假设 A01（Go 单体工程）一致。

## Step 1 文件列表与执行队列

| # | 文件 | 归属原因 | 状态 |
|---|------|----------|------|
| 1 | `main.go` | 进程入口，装配 DB/Repo/Service/Handler 并注册路由 | ✅ 已审 |
| 2 | `internal/model/todo.go` | TodoItem 实体与出入参 | ✅ 已审 |
| 3 | `internal/errcode/code.go` | 错误码 TODO_001~TODO_005 与 BizError | ✅ 已审 |
| 4 | `internal/repository/todo_repository.go` | MySQL 参数化 INSERT 实现 | ✅ 已审 |
| 5 | `internal/service/todo_service.go` | 业务规则 R01~R07 与审计字段填充 | ✅ 已审 |
| 6 | `internal/handler/todo_handler.go` | POST /api/todo/create 协议适配 | ✅ 已审 |
| 7 | `internal/service/todo_service_test.go` | Service 单测（9 用例） | ✅ 已审 |
| 8 | `internal/handler/todo_handler_test.go` | Handler 单测（5 用例） | ✅ 已审 |
| 9 | `migrations/20261215_create_todo_item.sql` | todo_item 建表脚本（对照系分 5.1.1.1） | ✅ 已审 |
| 10 | `go.mod` / `go.sum` | 依赖声明与锁定 | ✅ 已审 |
| 11 | `docs/ARCHITECTURE.md` | 架构文档（非代码） | ✅ 已审 |
| 12 | `docs/modules/todo/README.md` | 模块文档（非代码） | ✅ 已审 |
| 13 | `.agents/.../design.md` / `impl.md` | 系分与实现报告（规格依据） | N/A(规格) |

- Java 文件数：0（`git show --name-only b29a9b9` 无 `.java`）

## 自动化预扫（scan-all-rules.sh）

命令（仓库根目录执行）：

```bash
bash /root/.agentix/skills/managed/dtazziboot-java-code-review/references/script/scan-all-rules.sh \
  main.go internal/model internal/errcode internal/repository internal/service internal/handler migrations
```

完整终端输出摘要：`=== Summary: 33 findings (P0=0, P1=0, P2=33) | 52/222 rules scanned ===`，全部为
`[P2] A1.3 — TabCharacter: main.go:4,5,6,...`（main.go 共 33 处缩进 Tab）。

复核结论：Go 官方 `gofmt` 强制使用 Tab 缩进，A1.3 为 Java 风格规则，对本 Go 变更判为 **误报（N/A）**。
脚本未命中其他规则；以下 Step 2~5 由 LLM 按清单补全。

## Step 2 功能性检查（REQ）

| REQ | 来源（design.md 原文/章节） | 关联文件 | 结论 |
|-----|------------------------------|----------|------|
| REQ-1 新增待办接口 `POST /api/todo/create`，入参 title/description/requestId | §4.1 W01；§5.1.2 W01 | `main.go:34-35`、`internal/handler/todo_handler.go:60-126` | ⚠️ 路由未限制 HTTP 方法（S8.2），GET 也可触发写入；路径与入参字段一致 |
| REQ-2 创建人与租户由服务端从登录态上下文获取，禁止客户端传入 | §5.1.2 W01 业务规则；§6.4.2.1 | `todo_handler.go:65-73`、`todo_service.go:52-54`、`todo_handler.go:93-99` | ❌ 仅取请求头存在性检查，无登录态认证拦截器；请求体不接收 tenantId/creatorId（符合），但身份可伪造（P0-1） |
| REQ-3 title 必填，trim 后 1~128 字符，纯空白非法 → TODO_002 | §5.1.3.1 R02 | `todo_service.go:56-59` | ✅ 使用 `utf8.RuneCountInString` 计数，单测覆盖 128/129/空白/中文 |
| REQ-4 description 选填，≤1024，trim，null 视为空串 → TODO_003 | §5.1.3.1 R03/R04 | `todo_service.go:61-64` | ✅ JSON 缺省字段为空串，超出返回 TODO_003 |
| REQ-5 审计字段服务端生成（tenant_id/creator_id/is_deleted/version/时间） | §5.1.3.1 R05 | `todo_service.go:73-84` | ✅ is_deleted=0、version=0、gmt_create=gmt_modified=now |
| REQ-6 允许同名重复创建（无唯一约束） | §5.1.3.1 R06；§3 模型说明 | `todo_service.go`、`migrations/...sql:13-14` | ✅ 表与代码均无唯一键 |
| REQ-7 requestId 缺省由服务端生成（≤64），仅日志追踪 | §5.1.3.1 R07 | `todo_service.go:66-71,100-106` | ⚠️ 生成 32 位 hex 满足；但调用方传超长 requestId 时被静默截断（P2-3） |
| REQ-8 出参 `{result,msg,data}`，成功 `OK/SUCCESS`，data 含 todoId/title/description/gmtCreate（yyyy-MM-dd HH:mm:ss） | §5.1.2 W01 出参/响应示例 | `todo_handler.go:31-44,116-125` | ✅ 字段与格式一致 |
| REQ-9 错误码 TODO_001~TODO_005 语义 | §5.1.1.2 枚举表；§5.1.2 错误码表 | `errcode/code.go:7-60`、`todo_handler.go:85-113`、`todo_service.go:49-54,86-89` | ⚠️ 空 title 返回 TODO_002（与 TODO_002「为空」一致），缺失 title 未返回 TODO_001，系分两处描述有交叉，按 TODO_002 处理可接受（P2 提示） |
| REQ-10 表结构 todo_item 10 字段 + `idx_todo_item_tenant_creator_time` | §5.1.1.1 | `migrations/20261215_create_todo_item.sql:1-15` | ✅ 字段类型/默认值/索引列顺序与系分一致；PK 名 `PRIMARY`（MySQL 内建名，与 `pk_todo_item` 文档名略有差异，P2） |
| REQ-11 非功能：P95≤300ms、限流 10 QPS、监控埋点、功能开关、灰度 | §1 约束；§6.3；§6.5；§7 | `handler/todo_handler.go`、`main.go` | ❌ 监控埋点缺失（P0-2）、限流与功能开关未落地（P1-2、P1-3） |

## Step 3 可读性检查（A1–A7）

| 结果 | 说明 |
|------|------|
| ✅ 基本通过 | 包注释、导出类型/函数注释齐全（A7.1 等价）；命名 Go 惯例（ExportCamelCase/未导出 lowerCamel）；K&R 大括号、import 分组符合 gofmt；行宽均 ≤120 |
| ⚠️ P2 | `internal/service/todo_service.go:37-40` 重复定义 `TodoRepository` 接口（与 `internal/repository/todo_repository.go:13-15` 同形），同包双接口易混淆（A4/可维护性） |
| N/A(非 Java) | A1.1/A2.2/A5.1/A5.4/A6.x/Javadoc @param 顺序等 Java 专属条目 |

## Step 4 可靠性 / 安全 / Bug 模式

| 域 | 参考 | 结果 | 等级 | 说明 |
|----|------|------|------|------|
| 可靠性 | G1–G17 | ❌ | P1/P2 | G16.3 日志无级别区分（错误走 `log.Printf`）`todo_handler.go:108,133`（P1）；G9.2 HTTP Server 无 Read/Write/Idle 超时 `main.go:42`（P1）；G8.4 无优雅关闭 `main.go:42-44`（P2）；G11.1 repository 无单测（impl.md 已声明，P2）；G11.2 边界已覆盖（128/129、1024/1025）✅；G14.4 gmtCreate 格式化未显式指定时区 `todo_handler.go:123`（P2）；G16.1 核心链路无成功率/耗时/调用量埋点 P0 见 §3（P0-2）；G1/G2/G3/G4/G5/G6/G7/G10/G12/G13/G15/G17 已扫（无幂等属系分 A09 明确不做，N/A；G17.1 功能开关未实现见 P1-3） |
| 安全 | S1–S10 | ❌ | P0/P1 | S8.1 接口未接入鉴权，仅检查请求头非空，身份可伪造（P0-1）`todo_handler.go:65-73`；S8.2 未限制 POST，GET 可触发写操作（P1-1）`main.go:35`/`todo_handler.go:61`；S1.1 SQL 全部 `?` 占位符 ✅ `todo_repository.go:28-44`；S9.2 日志不打印 description 全文 ✅ `todo_handler.go:108`；S9.1 密钥未硬编码，DSN 来自环境变量 ✅ `main.go:17-20`；S2/S3/S4/S5/S6/S7/S10 已扫（无相关输入面，N/A） |
| Bug 模式 | B/M/I（120） | ✅（Go 等价） | — | 脚本无命中；LLM 复核 Go 等价缺陷模式：无忽略 error（`result.LastInsertId` 已判错）、无循环/递归、无并发共享状态、`rand.Read` 失败有降级（`todo_service.go:102-104`）、Unicode 按 rune 计数无截断错位、时间 layout 正确（`2006-01-02 15:04:05`）。Java 专属 B042~B044（JUnit）等 N/A |

## Step 5 自定义扩展检查

N/A(未启用自定义规则) — `customized-checklist.md` 仅含示例项 U1.1（Java `@Valid`），本项目未配置自定义规则。

## 执行队列收口

- 待审 `⬜` 数量：0
- 已审文件数：12（含 2 个文档、2 个依赖文件、1 个 SQL、1 个入口、6 个 Go 源文件/测试）；跳过项：`.agents` 下规格文档 2 个（规格依据）
- 动态验证：本环境 `go`/`gofmt` 不可用（`command not found`），编译/单测无法执行，已降级为静态审查（见 cr_report.md 降级说明）
