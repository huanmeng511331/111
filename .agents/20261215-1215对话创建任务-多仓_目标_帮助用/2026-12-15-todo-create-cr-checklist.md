# Code Review Checklist

> **Change** `1215对话创建任务-多仓 / 待办事项创建（最小闭环）` · **分支/Commit** `task/DEV-d885ee0d-78e2-11f1-8f3f-75954cb1c56f-4e9d53d3-b2fb-411e-9222-b54a9a06f74f` / `b0a8f13`（编码实现，+1864 行，32 文件） · **日期** `2026-12-15`
>
> **AI**：唯一进度源；状态仅用 `⬜` `✅` `❌` `⚠️` `N/A`。
> **完成标准**：所有核销项必须从 `⬜` 变为其他状态；`N/A` 需写原因。
>
> **执行顺序（强制）**：已在目标仓库对变更路径运行 `references/script/scan-all-rules.sh`（目标：`src/main/java/com/antdigital/todoapp`、`src/test/java/com/antdigital/todoapp`、`src/main/resources`），输出已并入 Step 3/Step 4 备注；脚本未覆盖项由 LLM 逐文件复核补全。
>
> **预扫结果（scan-all-rules.sh，引擎 ripgrep）**：
> - `[P0] G16.2 — CatchWithoutLogging: src/main/java/com/antdigital/todoapp/todo/service/impl/TodoItemServiceImpl.java:55` → **人工复核为误报**：catch 块内 L57-58 存在 `LOGGER.error(..., e)` 含 userId 上下文与堆栈，且异常转 `BusinessException` 继续抛出，非吞异常。
> - `[P1] M016 — JavaTimeDefaultTimeZone: src/main/java/com/antdigital/todoapp/todo/service/impl/TodoItemServiceImpl.java:110` → **人工复核为真命中**：`LocalDateTime.now()` 未显式时区，详见 §4.1 M016 与报告 P1-1。
> - **动态验证（2026-12-15，OpenJDK 17.0.21.1 + Maven 3.9.9，依赖缓存 /tmp/m2）**：`mvn test` **编译失败** — `TodoItemController.java:[72,33] incompatible types: TodoItemCreateVO cannot be converted to ApiResponse<TodoItemCreateVO>`（返回 VO 未包装为 `ApiResponse.success(...)`）→ **P0**（报告 P0-1）；impl.md 声称的确定性静态校验（括号平衡/包名一致性）不含类型检查，未能发现该错误。修复方案已在 /tmp 副本验证（见报告 §5 动态验证结论）。

---

## Step 1 — 执行队列（产物 A）

> **Step4 列语义**：每个 **Sn / Gn** 表示「**本文件**在 Step4 审查中，对 `reliability-checklist.md` 第 **G*n*** 节、`security-checklist.md` 第 **S*n*** 节的扫描结论」。**Bug 模式（B/M/I）** 在 §4.1 按清单 ID 核销。与变更无关填 `N/A`；已扫无命中填 `✅`；命中风险填 `⚠️` 或 `❌`。
> 本变更整体场景说明（适用于全部行的 N/A 判定）：纯新增单接口（POST /api/todo/items）+ 单表 INSERT；无锁/事务/MQ/缓存/调度/外部 HTTP/金额/文件操作；幂等不做为设计假设 A05；仓库 212 零改动（无跨仓契约）。

| # | 文件（仓库相对路径） | 归属原因 | Step2 | Step3 | G1 | G2 | G3 | G4 | G5 | G6 | G7 | G8 | G9 | G10 | G11 | G12 | G13 | G14 | G15 | G16 | G17 | S1 | S2 | S3 | S4 | S5 | S6 | S7 | S8 | S9 | S10 | 总状态 |
|---|----------------------|----------|-------|-------|----|----|----|----|----|----|----|----|----|----|----|----|----|----|----|----|----|----|----|----|----|----|----|----|----|----|----|--------|
| 1 | src/main/java/com/antdigital/todoapp/TodoAppApplication.java | design 骨架/REQ-1 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |
| 2 | src/main/java/com/antdigital/todoapp/common/constant/CommonResultCodeEnum.java | design §5 错误码/REQ-6 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |
| 3 | src/main/java/com/antdigital/todoapp/common/constant/DateConstants.java | design §5 出参格式/REQ-6 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |
| 4 | src/main/java/com/antdigital/todoapp/common/constant/LoginConstants.java | design R04/REQ-5 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |
| 5 | src/main/java/com/antdigital/todoapp/common/context/LoginUserContext.java | design R04/REQ-5 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |
| 6 | src/main/java/com/antdigital/todoapp/common/exception/BusinessException.java | design §5 异常/REQ-6 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |
| 7 | src/main/java/com/antdigital/todoapp/common/model/ApiResponse.java | design §5 出参契约/REQ-6 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |
| 8 | src/main/java/com/antdigital/todoapp/common/web/GlobalExceptionHandler.java | design §5 异常/REQ-6 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | ⚠️ | N/A | N/A | ✅ | N/A | N/A | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ⚠️ |
| 9 | src/main/java/com/antdigital/todoapp/common/web/LoginUserInterceptor.java | design R04/6.4.2.3/REQ-5 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | N/A | ⚠️ | N/A | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ⚠️ | N/A | N/A | ⚠️ |
| 10 | src/main/java/com/antdigital/todoapp/common/web/WebMvcConfig.java | design R04/REQ-5 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | N/A | ✅ |
| 11 | src/main/java/com/antdigital/todoapp/todo/api/controller/TodoItemController.java | design W01/REQ-1,2,5,9 | ❌ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ❌ | N/A | ✅ | N/A | ✅ | ⚠️ | ⚠️ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | N/A | ❌ |
| 12 | src/main/java/com/antdigital/todoapp/todo/api/controller/TodoSystemExceptionHandler.java | design §5 兜底/REQ-6 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | ⚠️ | N/A | N/A | ✅ | N/A | N/A | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ⚠️ |
| 13 | src/main/java/com/antdigital/todoapp/todo/api/request/TodoItemCreateRequest.java | design W01 入参/REQ-2,3,4 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | ✅ | N/A | N/A | ✅ |
| 14 | src/main/java/com/antdigital/todoapp/todo/api/response/TodoItemCreateVO.java | design W01 出参/REQ-1 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |
| 15 | src/main/java/com/antdigital/todoapp/todo/config/TodoProperties.java | design §7.3/REQ-9 | ⚠️ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ⚠️ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ⚠️ |
| 16 | src/main/java/com/antdigital/todoapp/todo/constant/TodoConstants.java | design R02/R03/REQ-2,3 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |
| 17 | src/main/java/com/antdigital/todoapp/todo/constant/TodoResultCodeEnum.java | design 错误码表/REQ-6 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |
| 18 | src/main/java/com/antdigital/todoapp/todo/dao/entity/TodoItemDO.java | design §5.1.1.1/REQ-7 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | ✅ |
| 19 | src/main/java/com/antdigital/todoapp/todo/dao/mapper/TodoItemMapper.java | design S01 持久化/REQ-1,7,8 | ✅ | ✅ | N/A | N/A | N/A | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |
| 20 | src/main/java/com/antdigital/todoapp/todo/service/TodoItemService.java | design S01/REQ-1 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |
| 21 | src/main/java/com/antdigital/todoapp/todo/service/dto/TodoItemCreateResult.java | design S01 出参/REQ-1 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |
| 22 | src/main/java/com/antdigital/todoapp/todo/service/impl/TodoItemServiceImpl.java | design S01/R01~R04/REQ-1,2,3,4,8 | ✅ | ✅ | N/A | N/A | N/A | ✅ | N/A | N/A | N/A | ✅ | ✅ | N/A | ✅ | N/A | ✅ | ⚠️ | N/A | ⚠️ | N/A | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | N/A | ⚠️ |
| 23 | src/test/java/com/antdigital/todoapp/todo/api/controller/TodoItemControllerTest.java | impl.md TEST/REQ-1,2,6 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |
| 24 | src/test/java/com/antdigital/todoapp/todo/service/impl/TodoItemServiceImplTest.java | impl.md TEST/REQ-1,2,3 | ✅ | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | N/A | ✅ |

- 队列来源：`git show --name-only b0a8f13`（编码实现提交）与 `<inputs_content>` 文件清单；24 个 `.java` 全部入队；非 Java 变更文件（`.gitignore`、`pom.xml`、`application.yml`、`mapper/TodoItemMapper.xml`、`sql/todo_item.sql`、`docs/*.md`、`impl.md`）标 **跳过**（Java 规则不适用），其中 `TodoItemMapper.xml`/`todo_item.sql`/`application.yml` 已按 S1/G4/G9/G15/S9 维度人工复核（结论并入 §4.2/§4.3 与报告）。
- **守卫**：存在 `.java`（24 个）→ 继续。
- **收口**：每文件各 Sn/Gn 列均非 `⬜`，与 §4.2/§4.3 逐条 ID 表核对一致。

---

## Step 2 — 功能（产物 B）

> REQ 提取自 design.md（`.agents/20261215-1215对话创建任务-多仓_目标_帮助用/design.md`）与需求描述；未臆造。不符 spec 标 **P0**。

| REQ | Scenario | Spec证据（原文/章节） | 关联文件 | 状态 | 代码证据（文件/测试/接口） |
|-----|----------|----------------------|----------|------|----------------------------|
| REQ-1 创建待办最小闭环 | Given 登录用户 When POST /api/todo/items 提交 name+description Then 落库并返回 data.id、data.gmtCreate（yyyy-MM-dd HH:mm:ss） | design §1「目标：…持久化保存并返回创建结果」；§4.1 W01；§5.1.2 出参表 | TodoItemController.java / TodoItemServiceImpl.java / TodoItemMapper.java(+xml) | ❌ | **TodoItemController.java:72 返回类型不匹配（TodoItemCreateVO 未包装为 ApiResponse），`mvn compile` 实测失败（OpenJDK 17.0.21.1 + Maven 3.9.9）→ P0**；逻辑设计本身正确（TodoItemServiceImpl.java:43-67；TodoItemMapper.xml:17-20）；TodoItemControllerTest.java:76-91 因编译失败未执行。修复：`return ApiResponse.success(convertToCreateVO(result));` |
| REQ-2 R01 名称必填 | Given name 为 null/空/纯空白 When 提交 Then 拒绝（PARAM_ERROR/TODO_001，提示"事项名称不能为空"） | design §5.1.3.1 R01「name 必填、去除首尾空白后长度 ≥ 1」 | TodoItemCreateRequest.java / TodoItemServiceImpl.java | ✅ | TodoItemCreateRequest.java:20（@NotBlank）；TodoItemServiceImpl.java:77-80（isBlank 兜底→TODO_001）；TodoItemServiceImplTest.java:121-137（参数化 null/空/空白） |
| REQ-3 R02/R03 长度上限 | Given name > 64 或 description > 512 When 提交 Then TODO_002/TODO_003 | design §5.1.3.1 R02/R03 | TodoItemCreateRequest.java / TodoItemServiceImpl.java | ✅ | TodoItemCreateRequest.java:21,25（@Size max）；TodoItemServiceImpl.java:82-91；测试 54 字符边界与 64/512 上限（TodoItemServiceImplTest.java:79-119）+ 超限（139-167） |
| REQ-4 R04 归属取登录态 | Given 请求体含 userId 字段或未登录 When 请求 Then userId 一律取服务端登录态（缺失 401/兜底 PARAM_ERROR） | design §5.1.3.1 R04「user_id 必须来自服务端登录态，禁止取请求体」；§6.4.2.1 | LoginUserInterceptor.java / WebMvcConfig.java / TodoItemCreateRequest.java / TodoItemController.java | ✅ | WebMvcConfig.java:24（/api/** 拦截）；LoginUserInterceptor.java:45-57（X-User-Id 缺失→401）；TodoItemCreateRequest.java:16（@JsonIgnoreProperties 忽略 body userId）；TodoItemController.java:62（取 LoginUserContext） |
| REQ-5 出参与错误码契约 | Given 各类失败场景 When 处理 Then {code,msg,data}，成功 OK/SUCCESS，失败 PARAM_ERROR/TODO_001/002/003/999，HTTP 200 承载业务码 | design §5 全局约定；§5.1.2 错误码表；§4.1 响应示例 | ApiResponse.java / CommonResultCodeEnum.java / TodoResultCodeEnum.java / GlobalExceptionHandler.java / TodoSystemExceptionHandler.java | ✅ | ApiResponse.java:31-52；CommonResultCodeEnum.java:16-19；TodoResultCodeEnum.java:12-21；GlobalExceptionHandler.java:41-79；TodoSystemExceptionHandler.java:33-38；TodoItemControllerTest.java:93-160（断言各错误码） |
| REQ-6 表结构一致 | Given DDL When 对照系分 Then todo_item 字段/索引/默认值与 §5.1.1.1 一致 | design §5.1.1.1 todo_item 表结构、索引 | todo_item.sql / TodoItemDO.java / TodoItemMapper.xml | ✅ | todo_item.sql:6-16（id/name/description/user_id/is_deleted/gmt_create/gmt_modified + pk/idx 命名一致）；TodoItemMapper.xml:6-14（resultMap 列属性映射一致） |
| REQ-7 SQL 注入防护与日志脱敏 | Given 用户输入 When 落库/记日志 Then 预编译参数绑定；日志不落 description 全文（长度+前 16 字符摘要） | design §1「写入需防 SQL 注入」；§6.4.3.2 | TodoItemMapper.xml / TodoItemServiceImpl.java / TodoItemCreateRequest.java / TodoItemDO.java | ✅ | TodoItemMapper.xml:18-19（6 个 #{}，无 ${}）；TodoItemServiceImpl.java:100-105、128-136；TodoItemCreateRequest.java:44-53；TodoItemDO.java:92-98 |
| REQ-8 数据库超时上限 | Given DB 慢/不可用 When 请求 Then 连接池与连接超时受控（P95<500ms 目标） | design §6.3「数据库连接池超时与插入超时设置上限」 | application.yml（跳过行，契约关联） | ✅ | application.yml:8-14（connectTimeout=3000&socketTimeout=5000、hikari connection-timeout=3000、maximum-pool-size=10） |
| REQ-9 应急开关 | Given 紧急情况 When 配置 todo.create.enabled=false Then /api/todo/items 快速下线（设计要求：配置中心动态生效） | design §7.3「保留功能开关 todo.create.enabled（配置中心可动态下线…快速止损入口）」 | TodoProperties.java / TodoItemController.java / application.yml | ⚠️ | TodoProperties.java:11-15（开关存在）；TodoItemController.java:67-70（开关拦截生效）；**但** 无配置中心客户端/动态刷新机制（无 spring-cloud-context/@RefreshScope），注释宣称"可由配置中心动态下线"超前于实际能力，当前需重启/滚动发布生效 → 见报告 P1-3（G17.1） |
| REQ-10 监控埋点 | Given 上线后 When 观测 Then 接口调用量/成功率/TODO_999 计数、日志含 traceId | design §6.5；§7.1「创建接口入口埋点…TODO_999 异常独立计数…支持按 traceId 串联」 | （横切关注点，关联全部入口/异常类） | ⚠️ | 仅有 INFO/WARN/ERROR 结构化日志（含 code、userId），无 Micrometer/Actuator 计数埋点与 traceId/MDC（impl.md 已知风险第 3 条仅覆盖 traceId） → 见报告 P1-2（G16.1） |

---

## Step 3 — 可读性检查（产物 C）

> 对照 `references/readability-checklist.md` A1–A7 逐节核销（24 个 Java 文件全量扫描 + 确定性脚本检查）。

| ID | 检查项 | 状态 | 备注（命中写 `path:line`） |
|----|--------|------|----------------------------|
| A1 | 源文件格式 | ✅ | 24 文件 UTF-8（iconv 校验通过）；文件名=顶层类名；无 Tab 字符（awk 扫描无命中）；行尾无空白 |
| A2 | 源文件结构/import 顺序 | ⚠️ | A2.1 ✅（package→import→单顶层类）；A2.2 ✅（无 `import *`）；A2.3 ✅（静态 import 独立成组，仅测试类使用）；**A2.4 ⚠️**：多个文件将 `java.*` import 置于 `org.*` 之后（如 `TodoItemController.java:21`、`TodoItemServiceImpl.java:17`、`LoginUserInterceptor.java:16-17`），非 ASCII 字典序（java < org），全库风格统一但与清单规则不一致 → P2（报告 P2-1） |
| A3 | 代码样式 | ✅ | K&R 大括号、4 空格缩进；行宽按字符复测全部 ≤120（awk 字节计数对 CJK 注释误报，python 字符级复测 0 命中） |
| A4 | 命名规范 | ✅ | 包名全小写；类名 UpperCamelCase（DO/VO/Impl/Test 后缀规范）；常量 UPPER_SNAKE_CASE（TodoConstants）；方法/字段 lowerCamelCase；布尔属性无 is 前缀（deleted） |
| A5 | 编码实践 | ✅ | 重写方法均带 @Override（含 toString、preHandle、afterCompletion、addInterceptors、createTodoItem）；无空 catch；无 finalize 重写 |
| A6 | 特定元素样式 | ✅ | 无数组声明/switch/修饰符顺序问题；注解每行一个；无 long 字面量 |
| A7 | Javadoc 规范 | ✅ | public 类与 public/protected 方法均有 Javadoc；@param/@return/@throws 顺序规范；简单 getter 按 A7.3 豁免 |

---

## Step 4 — 可靠性检查（产物 D）

> **逐条核销（强制）**：G/S 每个 ID 独占一行；Bug 模式按 B*/M*/I* 每条独占一行核销。等级映射：Blocker→P0、Major→P1、Info→P2。

### 4.1 Bug 模式（`bug-pattern-checklist.md`）

> 预扫：`scan-all-rules.sh` 已覆盖 52/222 条程序化规则；下列结论 = 脚本结果 + LLM 对其余条目的逐条人工核销。

| ID | 状态 | 备注 |
|----|------|------|
| B001 | ✅ | 无字面量调用必定抛异常的 parse/of 方法 |
| B002 | N/A | 无数组比较 |
| B003 | N/A | 无 Arrays.fill |
| B004 | N/A | 无数组 toString |
| B005 | N/A | 无 Arrays.asList |
| B006 | N/A | 未使用 JUnit assertEquals（AssertJ assertThat 断言） |
| B007 | ✅ | 无 catch(Throwable/Error) |
| B008 | N/A | 无 Executors 线程池 |
| B009 | N/A | 无移位运算 |
| B010 | N/A | 无 BigDecimal |
| B011 | ✅ | 无包装类型 == 比较 |
| B012 | N/A | 无 Calendar |
| B013 | N/A | 无 Calendar |
| B014 | ✅ | 无集合泛型不兼容类型调用 |
| B015 | N/A | 无 toArray |
| B016 | N/A | 无 Comparable 实现 |
| B017 | ✅ | 无 this == null |
| B018 | ✅ | 三目分支同型（int/int、String/null 引用结果） |
| B019 | N/A | 无 Money API |
| B020 | N/A | 无常量乘法表达式 |
| B021 | N/A | 无 Jedis |
| B022 | ✅ | 使用不可变 DateTimeFormatter（TodoItemController.java:36-37） |
| B023 | ✅ | 无创建未抛出的异常实例 |
| B024 | N/A | 无手工 Thread |
| B025 | ✅ | 无双括号集合初始化 |
| B026 | ✅ | 判 null 均用 ==（TodoItemServiceImpl.java:77,87,93；Controller:65） |
| B027 | N/A | 未重写 equals |
| B028 | N/A | 无 commons-httpclient DateUtil |
| B029 | ✅ | 6 个 POJO setter 逐一核对均赋值对应字段 |
| B030 | N/A | 无浮点数比较 |
| B031 | ✅ | 日志占位符与参数数量一致（TodoItemServiceImpl.java:57-58：3 占位符+3 参数+异常对象） |
| B032 | N/A | 无注解实例 getClass() |
| B033 | N/A | 无 Unsafe |
| B034 | N/A | 无 Hashtable |
| B035 | ✅ | 无同对象二元运算 |
| B036 | N/A | 无 IdentityHashMap |
| B037 | N/A | 无可变参数条件表达式 |
| B038 | ✅ | 无无条件自递归 |
| B039 | N/A | 无 indexOf(ch, fromIndex) |
| B040 | N/A | 无 Class.isInstance |
| B041 | N/A | 无手工 JDBC 连接（连接由 MyBatis/Hikari 托管） |
| B042 | ✅ | JUnit 5 注解式测试，非 JUnit3 命名约定 |
| B043 | ✅ | 无内部类 @Test |
| B044 | ✅ | 无 JUnit3/4 混用 |
| B045 | N/A | 无 synchronized 块 |
| B046 | N/A | 无循环 |
| B047 | N/A | 无跨类型数值 compare |
| B048 | N/A | 无 Math.round |
| B049 | ✅ | 日期模式小写 dd（DateConstants.java:16） |
| B050 | ✅ | HH 24 小时制，未混用 a 标记 |
| B051 | N/A | 无 Boolean.getBoolean |
| B052 | ✅ | 年份小写 yyyy |
| B053 | ✅ | 无"期望抛异常的 try/catch"写法，采用 catchThrowableOfType |
| B054 | N/A | 无 EqualsTester |
| B055 | ✅ | when().thenReturn()/doThrow/doReturn/doAnswer 语法规范，verify 无嵌套调用 |
| B056 | N/A | 无 Arrays.asList 列表修改 |
| B057 | N/A | 无增强 for 内修改集合 |
| B058 | N/A | 无集合传入自身 |
| B059 | N/A | 无 Collections.nCopies |
| B060 | ✅ | 三目 null 分支均为引用类型结果，无拆箱 NPE |
| B061 | N/A | 无 Base64 |
| B062 | N/A | 无 ClassLoader 强转 |
| B063 | ✅ | 无 javax.xml.bind 等 JDK11 移除类 |
| B064 | N/A | 无 Optional |
| B065 | ✅ | setter 均为 this.x = 入参，无 Pojo 自赋值 |
| B066 | N/A | 无 Math.random |
| B067 | N/A | 无 Random |
| B068 | ✅ | 构造器/setter 均 this.x = x |
| B069 | N/A | 无 compareTo |
| B070 | N/A | 未重写 equals |
| B071 | N/A | 无 size() >= 0 判断 |
| B072 | N/A | 无 Stream.toString |
| B073 | N/A | 无 StringBuilder |
| B074 | ✅ | substring(0, 16) 携带长度参数做有效截断（TodoItemServiceImpl.java:135） |
| B075 | N/A | 无 for 循环（测试数据用 String.repeat 构造） |
| B076 | N/A | 无 @Transactional（设计决策：单条 INSERT 不加显式事务） |
| B077 | ✅ | 测试未捕获 Throwable |
| B078 | ✅ | assertThat(x).isEqualTo(y) 两参数均为不同对象/值（TodoItemServiceImplTest.java:66,71-76,93 等） |
| B079 | ✅ | @Mock 字段无显式初始化赋值 |
| B080 | ✅ | 16 个测试方法均含断言/verify（jsonPath/catchThrowableOfType+assertThat/verify/verifyNoInteractions） |
| B081 | N/A | 无集合原地排序/复制后弃用 |
| M001 | ✅ | 无同条件变量重复判断 |
| M002 | N/A | 无 instanceof |
| M003 | N/A | 无包装类构造器调用 |
| M004 | ✅ | 无 printStackTrace（LOGGER.error 携带异常对象输出堆栈） |
| M005 | ✅ | 无非静态内部类 |
| M006 | ✅ | 无编译期可定值布尔表达式 |
| M007 | ✅ | catch 块均记日志并转业务异常重抛（TodoItemServiceImpl.java:55-61） |
| M008 | N/A | 未重写 equals（仅 toString，无 Hash 容器使用） |
| M009 | N/A | 无不可能类型 equals |
| M010 | N/A | 无位运算 |
| M011 | N/A | 无 switch |
| M012 | N/A | 无 finally 内 return/throw |
| M013 | N/A | 无浮点强转 |
| M014 | N/A | 枚举实例无 getClass() 调用 |
| M015 | ✅ | 无子类隐藏父类字段（无继承层次） |
| M016 | ❌ | **命中（Major→P1）**：`TodoItemServiceImpl.java:110` `LocalDateTime.now()` 依赖 JVM 默认时区；JDBC 会话时区固定 `serverTimezone=Asia/Shanghai`（application.yml:8），容器 JVM 常见默认 UTC → 落库 gmt_create 存在 8 小时偏移风险；与 DDL 的 `DEFAULT CURRENT_TIMESTAMP`（DB 时区）也不一致。预扫与人工复核均为真命中 → 报告 P1-1 |
| M017 | ✅ | 测试方法均有 @Test 注解（JUnit 5） |
| M018 | N/A | 无显式锁 |
| M019 | N/A | 无 switch |
| M020 | ✅ | 全部重写方法（toString/preHandle/afterCompletion/addInterceptors/createTodoItem）均带 @Override |
| M021 | N/A | 未定义 equals |
| M022 | N/A | 无 Optional |
| M023 | ✅ | POJO 均重写 toString |
| M024 | N/A | 无 Optional.get |
| M025 | ✅ | final 工具类无 protected 成员（TodoConstants/LoginConstants/DateConstants/LoginUserContext 均 final + 私有构造） |
| M026 | ✅ | @Mock 均为实例字段（非 static） |
| M027 | ✅ | ThreadLocal 声明为 static final（LoginUserContext.java:14） |
| I001 | ✅ | 异常断言包含错误码与消息（TodoItemServiceImplTest.java:134-135,150,165,182,199,215） |
| I002 | N/A | 无 @DoNotMock 注解类 |
| I003 | N/A | 无 @AutoValue 类 |
| I004 | ✅ | 全部使用 java.time.LocalDateTime，无 java.util.Date |
| I005 | N/A | 纯 JUnit 5 |
| I006 | N/A | setUp 为 JUnit5 @BeforeEach（TodoItemControllerTest.java:55） |
| I007 | N/A | tearDown 为 JUnit5 @AfterEach（TodoItemControllerTest.java:68） |
| I008 | N/A | 参数化用 @ParameterizedTest + @NullAndEmptySource/@ValueSource（JUnit 5 原生） |
| I009 | ✅ | 统计：16 个测试方法（3 组参数化共展开 22 次执行） |
| I010 | ✅ | 纯 Mockito 单测，未启动 Spring/容器 |

### 4.2 可靠性（`reliability-checklist.md`）

| ID | 状态 | 备注 |
|----|------|------|
| G1.1 | N/A | 无事务内先读后写/共享资源竞争（单条 INSERT，自增主键，设计 §5.1.3.1 并发控制） |
| G1.2 | N/A | 无锁场景 |
| G1.3 | N/A | 无乐观锁 |
| G1.4 | N/A | 无多资源加锁流程 |
| G2.1 | N/A | 设计假设 A05：本期不做幂等（网络重试产生重复待办为预期语义，已写入设计异常场景表） |
| G2.2 | N/A | 无重试/定时/MQ 重投路径 |
| G2.3 | N/A | 无幂等键约定 |
| G3.1 | N/A | 无分布式事务 |
| G3.2 | N/A | 无 @Transactional（单条 INSERT 自动提交，设计决策） |
| G4.1 | ✅ | SQL 仅单表 6 列 INSERT，业务逻辑在 Java 层（TodoItemMapper.xml:17-20） |
| G4.2 | N/A | 无 WHERE 条件（本期仅创建） |
| G4.3 | N/A | 无列表查询/分页 |
| G5.1 | N/A | 无 MQ |
| G6.1 | N/A | 无缓存（设计 §6.1：Redis 本期不引入） |
| G6.2 | N/A | 无缓存双写 |
| G7.1 | N/A | 无调度任务 |
| G7.2 | N/A | 无调度任务 |
| G8.1 | ✅ | 异常路径均记 ERROR 日志并转业务异常（TodoItemServiceImpl.java:55-61；TodoSystemExceptionHandler.java:35） |
| G8.2 | ✅ | 唯一外部依赖 MySQL 已设超时与连接池上限（application.yml:8-14） |
| G8.3 | N/A | 无手工 I/O 流/连接/锁（资源由框架托管） |
| G8.4 | N/A | 无自建线程池/调度器 |
| G8.5 | ✅ | ThreadLocal 在 afterCompletion 中 remove()（LoginUserInterceptor.java:62-66 → LoginUserContext.java:41-43）；测试侧 @AfterEach 亦清理（TodoItemControllerTest.java:68-71） |
| G8.6 | N/A | 无 Executors 默认线程池 |
| G9.1 | ✅ | DB 异常统一映射 TODO_999（DataAccessException 捕获转业务码），区分成功/失败 |
| G9.2 | ✅ | DB 超时已设置：URL connectTimeout=3000/socketTimeout=5000 + hikari connection-timeout=3000（application.yml:8-14） |
| G9.3 | N/A | 无重试逻辑（失败直接返回 TODO_999，不自动重试） |
| G10.1 | ⚠️ | `TodoSystemExceptionHandler.java:33` `@ExceptionHandler(Exception.class)` 无包作用域限定：①框架级异常（如 405 方法不支持、406）也被统一为 HTTP 200 + TODO_999，弱化 HTTP 语义；②未来新增第二模块时其未知异常也会被标为 TODO_999 → P2（报告 P2-2） |
| G10.2 | N/A | 全新接口纯增量，无旧调用方（设计 §7.2/兼容性检查通过） |
| G11.1 | ❌ | 单测存在且均含断言（16 个用例，覆盖 R01~R04、边界 64/512、DB 异常、影响行数异常、开关下线），**但主代码编译失败（TodoItemController.java:72），`mvn test` 未执行到测试阶段**；impl.md「编译验证 ⚠️ 环境受限」掩盖了真实编译错误（其静态校验不含类型检查）→ P0-1 |
| G11.2 | ⚠️ | LoginUserInterceptor（401 兜底、afterCompletion 清理）与 WebMvcConfig 无直接单测（Controller 测试手工 set LoginUserContext 模拟） → P2（报告 P2-6） |
| G11.3 | ✅ | 入参空值防御完整（request/name null、description null、userId blank 均有分支，TodoItemServiceImpl.java:75-96） |
| G11.4 | N/A | 无数值运算/金额（name/description 纯字符串） |
| G12.1 | N/A | 无资金相关场景 |
| G12.2 | N/A | 无资损风险面（开关止损入口存在，见 G17.1） |
| G13.1 | ✅ | 日志级别正确：业务异常 WARN（GlobalExceptionHandler.java:43-44,61-62,75-76）、系统异常 ERROR（TodoItemServiceImpl.java:51,57；TodoSystemExceptionHandler.java:35）、正常流程 INFO |
| G14.1 | N/A | 无金额字段 |
| G14.2 | N/A | 单租户内部应用，按 user_id 隔离（设计假设 A03）；user_id 取服务端上下文非用户可控参数 |
| G14.3 | ⚠️ | `TodoItemServiceImpl.java:110` LocalDateTime.now() 依赖 JVM 默认时区落库；DB 会话时区固定 Asia/Shanghai（application.yml:8），跨时区不一致风险 → 与 M016 同源，报告 P1-1 |
| G14.4 | N/A | 无 SimpleDateFormat/用户输入时间解析；DateTimeFormatter 仅用于 LocalDateTime 格式化（无时区语义） |
| G15.1 | ✅ | 全新表 todo_item 纯增量（CREATE TABLE IF NOT EXISTS，不删列不改列） |
| G15.2 | N/A | 无旧接口共存期（接口为新增，旧调用方为零） |
| G15.3 | ✅ | 不兼容逻辑（开关切换）通过 todo.create.enabled 配置控制（TodoProperties.java:11-15） |
| G16.1 | ⚠️ | 无 Micrometer/Actuator 依赖与指标埋点（调用量/成功率/耗时/TODO_999 计数），traceId/MDC 未接入；设计 §6.5/§7.1 承诺监控埋点，当前仅结构化日志可聚合。清单行内等级 P0，结合内部最小闭环 + 日志已含 code/userId 可告警聚合，本评审定为 P1（如团队严格执行军规可按 P0 处理）→ 报告 P1-2 |
| G16.2 | ✅ | 异常路径日志含 userId/nameLength 上下文与堆栈（TodoItemServiceImpl.java:57-58）；**脚本 P0 命中为误报**（catch 行正则未关联下一行日志调用）；traceId 缺失归入 G16.1 |
| G16.3 | ✅ | 业务异常 WARN、系统异常 ERROR、正常流程 INFO，无错级 |
| G16.4 | ✅ | 无空 catch、无仅 printStackTrace、无关键路径吞异常继续执行 |
| G17.1 | ⚠️ | 应急开关 todo.create.enabled 存在且生效（TodoItemController.java:67-70），但无配置中心客户端/@RefreshScope 动态刷新机制，变更需重启/滚动发布生效，与设计 §7.3"配置中心可动态下线（不需重启）"存在差距。清单行内等级 P0，结合开关可用 + 容器化滚动重启分钟级生效 + 内部低频应用，本评审定为 P1（严格口径可按 P0）→ 报告 P1-3 |
| G17.2 | N/A | 纯新增功能，无核心链路降级预案需求（DB 故障返回 TODO_999 兜底已实现） |
| G17.3 | ✅ | 全新表无存量数据，代码回滚即可（设计 §7.3 回滚兜底说明成立） |
| G18.1 | N/A | reliability-checklist.md 未定义 G18 独立条目（模板保留行）；无安全补强命中 |
| G18.2 | N/A | 同上 |
| G18.3 | N/A | 同上 |

### 4.3 安全（`security-checklist.md`）

| ID | 状态 | 备注 |
|----|------|------|
| S1.1 | ✅ | 全部 SQL 参数使用 #{} 预编译（TodoItemMapper.xml:19，6 个占位符，无 ${} 拼接） |
| S1.2 | N/A | 无 order by/group by/动态表名字段名 |
| S1.3 | N/A | 无 like/in 查询 |
| S2.1 | N/A | 纯 JSON API（Jackson 序列化编码），无 HTML/JS/模板输出 |
| S2.2 | N/A | 无富文本 |
| S2.3 | N/A | 无模板引擎 |
| S3.1 | N/A | 无外部 URL 请求 |
| S3.2 | N/A | 无 302 跳转 |
| S3.3 | N/A | 无外部调用（DB 超时见 G9.2） |
| S4.1 | N/A | 无系统命令执行 |
| S4.2 | N/A | 无文件/图片操作 |
| S5.1 | N/A | 无用户输入 XML 解析（mapper XML 为静态资源） |
| S5.2 | N/A | 无 XPath |
| S6.1 | ✅ | 反序列化输入为 JSON 请求体，Jackson 默认无多态激活；@JsonIgnoreProperties(ignoreUnknown) 忽略未知字段（TodoItemCreateRequest.java:16） |
| S6.2 | ✅ | 无 @JsonTypeInfo 多态反序列化 |
| S6.3 | N/A | 无敏感字段实体 |
| S7.1 | N/A | 无文件上传 |
| S7.2 | N/A | 无文件下载/路径拼接 |
| S7.3 | N/A | 无文件重命名存储 |
| S8.1 | ⚠️ | /api/** 已接入登录态拦截（401 兜底 + 网关前置鉴权，R04 满足）；但 `LoginUserInterceptor.java:45` 直接信任 X-User-Id 请求头，若绕过网关直连应用端口可伪造身份 → 部署约束需网关剥离客户端携带的同名头（P2，报告 P2-3） |
| S8.2 | ✅ | 创建使用 POST（无 GET 增删改） |
| S8.3 | N/A | 本期无资源读取接口（出参仅返回新建 id，无按 id 查询） |
| S8.4 | N/A | 无 Cookie 使用（无会话） |
| S9.1 | ⚠️ | application.yml:10 `password: ${MYSQL_PASSWORD:todo_app}` 含开发默认回退凭证；生产必须环境变量覆盖，建议生产 profile 移除默认值（P2，报告 P2-4；非 Java 文件，片段标 N/A） |
| S9.2 | ✅ | 日志不落敏感信息：description 仅长度+前 16 字符摘要（TodoItemServiceImpl.java:100-105）；无密码/token 类字段 |
| S9.3 | ⚠️ | MySQL 连接 useSSL=false（application.yml:8，内网部署决策）；传输未加密，建议按环境启用 TLS（P2，报告 P2-5；非 Java 文件） |
| S9.4 | N/A | 无随机数使用 |
| S10.1 | N/A | JSON API + 网关统一登录（无应用侧 Cookie 会话，CSRF 面不在本应用） |
| S10.2 | ✅ | 无 CORS 配置（默认不开放跨域；后续控制台接入时需白名单） |
| S10.3 | N/A | 无 URL 跳转 |

---

## Step 5 — 自定义扩展检查（产物 E）

> 按 `customized-checklist.md` 逐条核销；项目未配置私有规则（U2 为空表，U1 仅示例项）。

### 5.1 自定义扩展（`customized-checklist.md`）

| ID | 状态 | 备注 |
|----|------|------|
| U1.1 | ✅ | 示例项语义已满足：Controller 入参使用统一校验注解（@Valid + JSR-303，TodoItemController.java:61） |
| U1.2 | N/A | 未启用自定义规则 |
| U1.3 | N/A | 未启用自定义规则 |
| U2.1 | N/A | 未启用自定义规则 |
| U2.2 | N/A | 未启用自定义规则 |
| U2.3 | N/A | 未启用自定义规则 |

---

## 终检（防漏检）

- [x] 执行队列 24 个文件 Step2/Step3/S1–S10/G1–G17 各列均非 `⬜`（非 Java 文件标跳过并人工复核结论并入 §4.2/§4.3）；
- [x] Step 2 的 10 个 REQ/Scenario 均非 `⬜`（8 ✅ + 2 ⚠️）；
- [x] Step 3 的 A1–A7 均非 `⬜`（A2.4 ⚠️，其余 ✅）；
- [x] Step 4 全部 G/S 与 B001–B081 / M001–M027 / I001–I010 共 203 个 ID 均非 `⬜`（允许 N/A，均有原因）；
- [x] Step 5 全部 U* ID 均非 `⬜`（N/A(未启用自定义规则) + 示例项核销）；
- [x] 所有 ❌/⚠️ 已写入报告（`cr_report.md`），且包含 `ID + path:line`。
