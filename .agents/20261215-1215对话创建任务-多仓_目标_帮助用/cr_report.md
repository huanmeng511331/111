# Code Review Report

> **Change** `1215对话创建任务-多仓 / 待办事项创建（最小闭环）` · **分支/Commit** `task/DEV-d885ee0d-78e2-11f1-8f3f-75954cb1c56f-4e9d53d3-b2fb-411e-9222-b54a9a06f74f` / `b0a8f13` · **日期** `2026-12-15` · **审查者** AI
>
> **AI**：等级 **P0 / P1 / P2**；G/S 以 checklist 行内定义为准；Bug 模式 Blocker→P0、Major→P1、Info→P2。已先运行 `scan-all-rules.sh` 并将要点并入 §5，再写 LLM 结论。问题均含 `path:line` 或清单 ID；每个 ❌/⚠️ 问题在 §7.1 附 `.java` 片段。
>
> **配套产物**：审查清单 `2026-12-15-todo-create-cr-checklist.md`（同目录，Step 1–5 全量核销）。

---

## 1. 审查范围

| 项 | 值 |
|----|-----|
| `.java` 文件数 | 24（main 22 + test 2） |
| 变更行数 | `+1864 / -0`（提交 `b0a8f13`，32 个文件；其中非 Java：pom.xml、application.yml、mapper XML、DDL、docs、.gitignore、impl.md） |
| 审查依据 | `.agents/20261215-1215对话创建任务-多仓_目标_帮助用/design.md`（系分 v1.0）+ 需求描述 |
| 跨仓情况 | 仓库 212 零改动（git status/diff 干净），与系分 §2「两仓无接口契约依赖」一致；无跨库契约检查项 |

| 类/接口 | 路径 | 角色 |
|---------|------|------|
| TodoAppApplication | src/main/java/com/antdigital/todoapp/TodoAppApplication.java | 启动类（@ConfigurationPropertiesScan） |
| CommonResultCodeEnum | common/constant/CommonResultCodeEnum.java | 公共结果码（OK/PARAM_ERROR） |
| DateConstants | common/constant/DateConstants.java | 时间格式常量 |
| LoginConstants | common/constant/LoginConstants.java | 登录头常量（X-User-Id） |
| LoginUserContext | common/context/LoginUserContext.java | 登录上下文（static ThreadLocal） |
| BusinessException | common/exception/BusinessException.java | 业务异常（code+msg） |
| ApiResponse | common/model/ApiResponse.java | 通用出参 {code,msg,data} |
| GlobalExceptionHandler | common/web/GlobalExceptionHandler.java | 公共异常处理（最高优先级） |
| LoginUserInterceptor | common/web/LoginUserInterceptor.java | 登录态拦截（401 兜底） |
| WebMvcConfig | common/web/WebMvcConfig.java | 拦截器注册（/api/**） |
| TodoItemController | todo/api/controller/TodoItemController.java | W01 接口层 |
| TodoSystemExceptionHandler | todo/api/controller/TodoSystemExceptionHandler.java | 模块兜底异常处理（最低优先级） |
| TodoItemCreateRequest | todo/api/request/TodoItemCreateRequest.java | W01 入参（JSR-303） |
| TodoItemCreateVO | todo/api/response/TodoItemCreateVO.java | W01 出参 data |
| TodoProperties | todo/config/TodoProperties.java | 应急开关配置 |
| TodoConstants | todo/constant/TodoConstants.java | 模块常量 |
| TodoResultCodeEnum | todo/constant/TodoResultCodeEnum.java | 模块错误码（TODO_001~999） |
| TodoItemDO | todo/dao/entity/TodoItemDO.java | 表 todo_item 数据对象 |
| TodoItemMapper | todo/dao/mapper/TodoItemMapper.java | 数据访问接口 |
| TodoItemService | todo/service/TodoItemService.java | S01 服务契约 |
| TodoItemCreateResult | todo/service/dto/TodoItemCreateResult.java | S01 出参 DTO |
| TodoItemServiceImpl | todo/service/impl/TodoItemServiceImpl.java | S01 实现（校验/落库） |
| TodoItemControllerTest | src/test/java/.../TodoItemControllerTest.java | Controller 单测（7 用例） |
| TodoItemServiceImplTest | src/test/java/.../TodoItemServiceImplTest.java | Service 单测（9 用例，含 3 组参数化） |

---

## 2. 问题计数

| P0 | P1 | P2 |
|----|----|-----|
| 1 | 3 | 6 |

> P0：①`TodoItemController.java:72` 编译错误（返回 `TodoItemCreateVO` 未包装为 `ApiResponse`，`mvn compile` 实测失败；一行修复已在 /tmp 副本验证，修复后 21/21 测试全部通过）。
> P1：②M016/G14.3 时间一致性（LocalDateTime 默认时区）③G16.1 监控埋点缺失 ④G17.1 应急开关动态性未落地。
> P2：A2.4 import 顺序、G10.1 兜底处理器作用域/HTTP 语义、S8.1 X-User-Id 网关信任约束、S9.1 默认凭证回退、S9.3 useSSL=false、G11.2 拦截器无单测。
> 说明：G16.1/G17.1 清单行内等级为 P0，本评审结合上下文（内部最小闭环、开关已具备、容器化滚动重启分钟级生效、日志可聚合告警）定为 P1，并在 §5/§7.1 说明判定理由；如团队按军规严格执行，可升级为 P0 处理。

---

## 3. Step 2 — 功能（REQ）

> 全部 REQ 提取自 design.md 与需求描述（见清单 Step 2 全表，含 Spec 原文与代码证据）。

### REQ-1: 新增待办事项（F01/W01/S01）

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 登录用户提交 name+description → 落库并返回 data.id、data.gmtCreate | ❌ | design §1/§4.1 W01/§5.1.2 出参表 | TodoItemController.java:72（**编译失败**：`TodoItemCreateVO` 未包装为 `ApiResponse`）；TodoItemServiceImpl.java:43-67；TodoItemMapper.xml:17-20 | 契约设计（POST /api/todo/items、{code,msg,data}、OK/SUCCESS、时间格式）全部对齐，但**代码不可编译**（javac 实测：`incompatible types: TodoItemCreateVO cannot be converted to ApiResponse<TodoItemCreateVO>`）→ P0-1；修复 `return ApiResponse.success(convertToCreateVO(result));` 后在 /tmp 副本 `mvn test` **BUILD SUCCESS，Tests run: 21, Failures: 0, Errors: 0** |

### REQ-2~4: 参数校验 R01/R02/R03

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| name null/空/纯空白 → TODO_001 | ✅ | design §5.1.3.1 R01 | TodoItemCreateRequest.java:20（@NotBlank）；TodoItemServiceImpl.java:77-80；测试参数化 4 组 | Controller JSR-303（PARAM_ERROR）+ Service 兜底（TODO_001）双层实现，符合设计"双层兜底"约定 |
| name > 64 → TODO_002 | ✅ | R02 | TodoItemCreateRequest.java:21；TodoItemServiceImpl.java:82-85 | 边界 64 通过、65 拒绝（测试覆盖） |
| description > 512 → TODO_003 | ✅ | R03 | TodoItemCreateRequest.java:25；TodoItemServiceImpl.java:87-91 | 边界 512 通过、513 拒绝（测试覆盖）；Java length() ≥ MySQL 字符数，校验保守安全 |

### REQ-5: 归属取登录态（R04）

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 请求体携带 userId 被忽略 / 未登录 401 / 应用侧兜底 | ✅ | design §5.1.3.1 R04、§6.4.2 | TodoItemCreateRequest.java:16（@JsonIgnoreProperties）；WebMvcConfig.java:24；LoginUserInterceptor.java:45-57；TodoItemController.java:62 | user_id 全链路取服务端上下文，无水平越权写入面（设计 6.4.2.1 达成） |

### REQ-6/7/8: 错误码契约、表结构一致、SQL 注入防护与脱敏

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 错误码/出参契约（PARAM_ERROR、TODO_001~003/999、HTTP 200 承载业务码） | ✅ | design §5 全局约定、§5.1.2 错误码表 | ApiResponse.java:31-52；GlobalExceptionHandler.java:41-79；TodoSystemExceptionHandler.java:33-38；TodoItemControllerTest.java:93-160 | 全部错误码与提示语逐一比对一致 |
| DDL 与系分表结构一致 | ✅ | design §5.1.1.1 | todo_item.sql:6-16；TodoItemMapper.xml:6-14 | 字段/索引/默认值/engine/charset 一致；is_deleted 语义位预留与设计 §1 排除范围说明一致 |
| SQL 预编译 + 日志脱敏 | ✅ | design §1、§6.4.3.2 | TodoItemMapper.xml:18-19（全 #{}）；TodoItemServiceImpl.java:100-105、128-136；TodoItemCreateRequest.java:44-53；TodoItemDO.java:92-98 | 无 ${} 拼接；description 日志仅长度+前 16 字符摘要 |

### REQ-9: 应急开关（todo.create.enabled）

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 开关置 false → 创建入口快速下线 | ⚠️ | design §7.3「配置中心可动态下线…快速止损」 | TodoProperties.java:11-15；TodoItemController.java:67-70；TodoItemControllerTest.java:163-175 | 拦截逻辑正确且有测试；但无配置中心客户端/@RefreshScope，动态生效（不需重启）未落地 → P1-3（G17.1） |

### REQ-10: 监控埋点（traceId/指标计数）

| Scenario | 结果 | Spec证据 | 代码证据 | 说明 |
|----------|------|----------|----------|------|
| 上线观测：调用量/成功率/TODO_999 计数、traceId 串联 | ⚠️ | design §6.5、§7.1 | 仅有结构化 INFO/WARN/ERROR 日志（含 code、userId）；无 Micrometer/Actuator、无 MDC traceId | → P1-2（G16.1） |

---

## 4. Step 3 — 可读性检查

| 结果 | 说明（违规写 Ax.x 与 `path:行`） |
|------|--------------------------------|
| ⚠️ | A1/A3/A4/A5/A6/A7 全部通过（UTF-8、无 Tab、行宽字符级复测 ≤120、命名/注解/Javadoc 规范、@Override 完整）；**A2.4 ⚠️**：`java.*` import 置于 `org.*` 之后，非 ASCII 字典序（`TodoItemController.java:13-21`、`TodoItemServiceImpl.java:12-17`、`LoginUserInterceptor.java:8-17`、`GlobalExceptionHandler.java:3-14` 等），全库风格统一但违反清单规则 → P2-1。另：A2.1/A2.2/A2.3 ✅（结构完整、无通配 import、静态 import 分组） |

---

## 5. Step 4 — 可靠性检查

| 域 | 参考 | 结果 | 等级 | 说明（列命中 ID 或「已扫无命中」） |
|----|------|------|------|-------------------------------------|
| 可靠性 | `reliability-checklist.md` G1–G17 | ❌ | P0–P2 | 命中：**G11.1（P0，主代码编译失败→单测未执行）**、G14.3（P1，与 M016 同源）、G16.1（P1，无指标埋点/traceId）、G17.1（P1，开关需重启生效）、G10.1（P2，兜底处理器作用域/HTTP 语义）、G11.2（P2，拦截器无单测）；其余 N/A（无锁/事务/MQ/缓存/调度/金额/分页场景，详见清单 §4.2） |
| 安全 | `security-checklist.md` S1–S10 | ⚠️ | P1–P2 | 命中：S8.1（P2，X-User-Id 直接信任需网关剥离约束）、S9.1（P2，MYSQL_PASSWORD 默认回退值）、S9.3（P2，useSSL=false）；✅：S1.1（全 #{}）、S6.1/S6.2、S8.2、S9.2、S10.2；其余 N/A |
| Bug 模式 | `bug-pattern-checklist.md` B/M/I（120） | ❌ | P0–P2 | 命中：**M016（P1，`TodoItemServiceImpl.java:110` LocalDateTime 默认时区，人工确认真命中）**；脚本 `G16.2`（P0）经人工复核为**误报**（catch 内 L57-58 有 `LOGGER.error` 含上下文与堆栈，异常已转业务码重抛）；其余 202 条 ✅/N/A（逐条核销见清单 §4.1） |

### 预扫要点（`scan-all-rules.sh`，引擎 ripgrep，目标为三个变更目录）

```text
[P0] G16.2 — CatchWithoutLogging: src/main/java/com/antdigital/todoapp/todo/service/impl/TodoItemServiceImpl.java:55
[P1] M016 — JavaTimeDefaultTimeZone: src/main/java/com/antdigital/todoapp/todo/service/impl/TodoItemServiceImpl.java:110
退出码 1（存在 P0 级脚本命中）
```

人工复核结论：G16.2 为误报（见上表）；M016 为真命中（P1-1）。

### 动态验证（本次评审实际执行，非降级臆测）

- 工具链：OpenJDK 17.0.21.1 + Maven 3.9.9（/tmp 便携版；本环境 apt 被沙箱拒绝、系统无 JDK，故采用免安装方式恢复构建能力）。
- 第 1 次 `mvn -B -Dmaven.repo.local=/tmp/m2 test`（**仓库原始代码**）：`Compiling 22 source files` 后 **COMPILATION ERROR** —— `TodoItemController.java:[72,33] incompatible types: TodoItemCreateVO cannot be converted to ApiResponse<TodoItemCreateVO>`，`BUILD FAILURE`（总耗时 01:57，首次含依赖下载）→ **P0-1**。
- 第 2 次（**/tmp 副本 + 一行修复** `return ApiResponse.success(convertToCreateVO(result));`）：`BUILD SUCCESS`，**Tests run: 21, Failures: 0, Errors: 0, Skipped: 0**（TodoItemServiceImplTest 14 + TodoItemControllerTest 7，参数化按展开计）。
- 结论：P0-1 是唯一阻断编译的缺陷，修复仅一行且已验证；修复后全部单测通过（REQ-2~4 校验、错误码路由、开关下线等行为符合系分契约）。
- 过程说明：impl.md 声称"环境无 JDK/Maven 无法编译"属实，但其确定性静态校验（括号平衡/包名一致）不含类型检查，未能发现该编译错误——编码节点的"已完成"结论建立在未编译的代码上（G11.1 命中依据）。
- 评审遵循只读约束：仓库 111/212 源码**零修改**（git status 复核见 §7）；副本与依赖缓存均位于 /tmp，验证后清理。

---

## 6. Step 5 — 自定义扩展检查

| 域 | 参考 | 结果 | 等级 | 说明 |
|----|------|------|------|------|
| 自定义扩展 | `customized-checklist.md` U* | N/A | — | N/A(未启用自定义规则)；示例项 U1.1（Controller 入参统一校验注解）语义已满足：`@Valid` + JSR-303（TodoItemController.java:61） |

---

## 7. 结论

- **合并建议**：**阻止合并**（P0 编译错误修复并复跑 `mvn test` 通过后可合并；P1 建议同批修复或明确排期，P2 可随后迭代）
- **P0**：1. `TodoItemController.java:72` 返回类型不兼容导致**无法编译**（`convertToCreateVO` 返回 VO 直接 return 给 `ApiResponse<TodoItemCreateVO>` 方法；一行修复 `ApiResponse.success(...)` 已在 /tmp 副本验证：BUILD SUCCESS、21/21 测试通过）——impl.md 的静态校验未能发现，编码节点交付物未经真实编译。
- **P1/P2**：
  2.（P1，M016/G14.3）`TodoItemServiceImpl.java:110` `LocalDateTime.now()` 未显式时区，与 `serverTimezone=Asia/Shanghai`（application.yml:8）存在跨时区偏移风险（容器 JVM 常见默认 UTC，gmt_create 将偏移 8 小时）；
  3.（P1，G16.1）无 Micrometer/Actuator 指标埋点与 traceId/MDC（设计 §6.5/§7.1 承诺），当前仅结构化日志可聚合；
  4.（P1，G17.1）应急开关 `todo.create.enabled` 生效需重启/滚动发布，"配置中心动态下线"注释超前于实际能力（无配置中心客户端/@RefreshScope）；
  5.（P2，A2.4）`java.*` import 置于 `org.*` 之后，非 ASCII 字典序；
  6.（P2，G10.1）`TodoSystemExceptionHandler` 兜底 `Exception` 无包作用域限定，框架异常（405/406 等）被统一为 HTTP 200+TODO_999，且未来多模块时作用域过宽；
  7.（P2，S8.1）`X-User-Id` 直接信任请求头，依赖网关剥离客户端伪造同名头（部署约束需文档化）；
  8.（P2，S9.1）application.yml:10 含 MYSQL_PASSWORD 开发默认回退值；
  9.（P2，S9.3）MySQL useSSL=false，内网传输未加密；
  10.（P2，G11.2）LoginUserInterceptor/WebMvcConfig 无直接单测（401 兜底与 ThreadLocal 清理路径未验证）。
- **一句话**：分层、契约、安全与测试设计与系分高度对齐，但存在一处一行即可修复的阻断性编译错误（副本验证修复后 21/21 单测通过），外加时区一致性、监控埋点、应急开关动态性三项非功能性缺口。

> 评审合规说明：本次评审为只读执行——两仓源码与配置零修改（仓库 111/212 `git status` 复核仅新增 `.agents` 评审产物文件，见下方核对）；无任何 Git 写操作（仅 status/log/diff/show）；跨仓对齐：仓库 212 零改动，与系分 §2"两仓无接口契约依赖、212 保持基线"一致，无跨库契约风险项。

---

## 7.1 问题片段（必填）

### P0-1 编译错误（返回类型不兼容）

- **P0** `G11.1/Step2-REQ1` `src/main/java/com/antdigital/todoapp/todo/api/controller/TodoItemController.java:72` — `convertToCreateVO(result)` 返回 `TodoItemCreateVO`，直接 return 给声明为 `ApiResponse<TodoItemCreateVO>` 的方法，javac 报 `incompatible types`，构建失败。
  片段范围：`src/main/java/com/antdigital/todoapp/todo/api/controller/TodoItemController.java:67-73`

```java
L67|        if (!todoProperties.isCreateEnabled()) {
L68|            // 应急止损：配置中心动态下线 /api/todo/items（系分 7.3）
L69|            throw new BusinessException(TodoResultCodeEnum.SYSTEM_ERROR.getCode(), CREATE_DISABLED_MSG);
L70|        }
L71|        TodoItemCreateResult result = todoItemService.createTodoItem(request, userId);
L72|        return convertToCreateVO(result); // ← P0：应改为 return ApiResponse.success(convertToCreateVO(result));
L73|    }
```

### P1-1 时区一致性（M016 / G14.3）

- **P1** `M016`/`G14.3` `src/main/java/com/antdigital/todoapp/todo/service/impl/TodoItemServiceImpl.java:110` — `LocalDateTime.now()` 依赖 JVM 默认时区；JDBC 会话时区固定 `Asia/Shanghai`（application.yml:8），容器 JVM 默认 UTC 时落库 gmt_create 偏移 8 小时，且与 DDL `DEFAULT CURRENT_TIMESTAMP`（DB 时区）不一致。
  片段范围：`src/main/java/com/antdigital/todoapp/todo/service/impl/TodoItemServiceImpl.java:109-118`

```java
L109|    private TodoItemDO buildTodoItemDO(TodoItemCreateRequest request, String userId) {
L110|        LocalDateTime now = LocalDateTime.now(); // ← P1：未显式时区，依赖 JVM 默认值
L111|        TodoItemDO todoItemDO = new TodoItemDO();
L112|        todoItemDO.setName(request.getName());
L113|        todoItemDO.setDescription(request.getDescription());
L114|        todoItemDO.setUserId(userId);
L115|        // 本期仅创建，逻辑删除标记恒为 false（is_deleted 为后续删除功能预留语义位）
L116|        todoItemDO.setDeleted(Boolean.FALSE);
L117|        todoItemDO.setGmtCreate(now);
L118|        todoItemDO.setGmtModified(now);
```

### P1-2 监控埋点缺失（G16.1）

- **P1** `G16.1` `src/main/java/com/antdigital/todoapp/todo/api/controller/TodoItemController.java:63-66` — 入口仅有 INFO 日志，无调用量/成功率/耗时/TODO_999 计数埋点，也无 traceId/MDC；pom.xml 未引入 actuator/micrometer。
  片段范围：`src/main/java/com/antdigital/todoapp/todo/api/controller/TodoItemController.java:60-71`

```java
L60|    @PostMapping("/items")
L61|    public ApiResponse<TodoItemCreateVO> createTodoItem(@Valid @RequestBody TodoItemCreateRequest request) {
L62|        String userId = LoginUserContext.getCurrentUserId();
L63|        if (LOGGER.isInfoEnabled()) {
L64|            LOGGER.info("收到新增待办事项请求, userId: {}, nameLength: {}",
L65|                    userId, request.getName() == null ? 0 : request.getName().length());
L66|        } // ← P1：仅日志，无指标埋点与 traceId（设计 §6.5/§7.1 承诺）
L67|        if (!todoProperties.isCreateEnabled()) {
```

### P1-3 应急开关动态性未落地（G17.1）

- **P1** `G17.1` `src/main/java/com/antdigital/todoapp/todo/config/TodoProperties.java:14-15` — 注释宣称"可由配置中心动态下线"，但普通 `@ConfigurationProperties` 无动态刷新机制（无配置中心客户端/@RefreshScope），开关变更需重启/滚动发布。
  片段范围：`src/main/java/com/antdigital/todoapp/todo/config/TodoProperties.java:11-15`

```java
L11|@ConfigurationProperties(prefix = "todo")
L12|public class TodoProperties {
L13|
L14|    /** 是否启用待办创建功能（应急止损开关，对应配置项 todo.create.enabled，可由配置中心动态下线） */
L15|    private boolean createEnabled = true; // ← P1：注释超前，当前无动态刷新能力
```

### P2-1 import 顺序（A2.4）

- **P2** `A2.4` `src/main/java/com/antdigital/todoapp/todo/api/controller/TodoItemController.java:13-21` — `java.time.format.DateTimeFormatter`（L21）置于 `org.*`（L14-19）之后，违反组内 ASCII 字典序（java < org）；同模式见 TodoItemServiceImpl.java:17、LoginUserInterceptor.java:16-17。
  片段范围：`src/main/java/com/antdigital/todoapp/todo/api/controller/TodoItemController.java:13-21`

```java
L13|import jakarta.validation.Valid;
L14|import org.slf4j.Logger;
L15|import org.slf4j.LoggerFactory;
L16|import org.springframework.web.bind.annotation.PostMapping;
L17|import org.springframework.web.bind.annotation.RequestBody;
L18|import org.springframework.web.bind.annotation.RequestMapping;
L19|import org.springframework.web.bind.annotation.RestController;
L20|
L21|import java.time.format.DateTimeFormatter; // ← P2：ASCII 序应在 org.* 之前
```

### P2-2 兜底处理器作用域与 HTTP 语义（G10.1）

- **P2** `G10.1` `src/main/java/com/antdigital/todoapp/todo/api/controller/TodoSystemExceptionHandler.java:33` — `@ExceptionHandler(Exception.class)` 未限定 `basePackages`，框架异常（405/406 类）也统一为 HTTP 200+TODO_999；未来新增模块时其未知异常会被误标 TODO_999。
  片段范围：`src/main/java/com/antdigital/todoapp/todo/api/controller/TodoSystemExceptionHandler.java:21-38`

```java
L21|@RestControllerAdvice
L22|@Order(Ordered.LOWEST_PRECEDENCE)
L23|public class TodoSystemExceptionHandler {
L24|
L25|    private static final Logger LOGGER = LoggerFactory.getLogger(TodoSystemExceptionHandler.class);
...
L33|    @ExceptionHandler(Exception.class) // ← P2：无包作用域限定，吞框架异常的 HTTP 语义
L34|    public ApiResponse<Void> handleUnexpectedException(Exception e) {
L35|        LOGGER.error("系统内部异常, errorMessage: {}", e.getMessage(), e);
```

### P2-3 X-User-Id 信任约束（S8.1）

- **P2** `S8.1` `src/main/java/com/antdigital/todoapp/common/web/LoginUserInterceptor.java:45` — 直接信任 `X-User-Id` 请求头；鉴权成立的前提是网关剥离客户端伪造的同名头，该部署约束未在代码/文档中强制。
  片段范围：`src/main/java/com/antdigital/todoapp/common/web/LoginUserInterceptor.java:43-59`

```java
L43|    @Override
L44|    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
L45|            throws IOException {
L46|        String userId = request.getHeader(LoginConstants.HEADER_USER_ID); // ← P2：直接信任请求头
L47|        if (userId == null || userId.isBlank()) {
L48|            // 未携带用户标识直接拒绝，不进入业务（网关 401 拦截的应用侧兜底）
L49|            if (LOGGER.isInfoEnabled()) {
L50|                LOGGER.info("请求未携带登录用户标识, uri: {}", request.getRequestURI());
L51|            }
```

### P2-4 默认凭证回退（S9.1） — N/A(非 Java)

- **P2** `S9.1` `src/main/resources/application.yml:10` — `password: ${MYSQL_PASSWORD:todo_app}` 含开发默认回退凭证，生产必须由环境变量覆盖；建议生产 profile 移除默认值。`N/A(非 Java)`，配置原文：

```yaml
L9 |     username: ${MYSQL_USERNAME:todo_app}
L10|    password: ${MYSQL_PASSWORD:todo_app}
```

### P2-5 MySQL 未启用 TLS（S9.3） — N/A(非 Java)

- **P2** `S9.3` `src/main/resources/application.yml:8` — JDBC URL `useSSL=false`（内网部署决策），数据库传输未加密；建议按环境评估启用 TLS。`N/A(非 Java)`。

### P2-6 拦截器无单测（G11.2）

- **P2** `G11.2` `src/test/java/com/antdigital/todoapp/todo/api/controller/TodoItemControllerTest.java:55-66` — Controller 测试在 setUp 中手工 `LoginUserContext.setUserId`，LoginUserInterceptor（401 兜底、afterCompletion 清理）与 WebMvcConfig 无直接单测。
  片段范围：`src/test/java/com/antdigital/todoapp/todo/api/controller/TodoItemControllerTest.java:55-66`

```java
L55|    @BeforeEach
L56|    void setUp() {
L57|        todoProperties = new TodoProperties();
L58|        todoProperties.setCreateEnabled(true);
L59|        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
L60|        validator.afterPropertiesSet();
L61|        mockMvc = MockMvcBuilders.standaloneSetup(new TodoItemController(todoItemService, todoProperties))
L62|                .setControllerAdvice(new GlobalExceptionHandler())
L63|                .setValidator(validator)
L64|                .build();
L65|        LoginUserContext.setUserId("u0001"); // ← P2：绕过拦截器，LoginUserInterceptor 路径未测
L66|    }
```

---

## 8. 修复任务列表

### P0

- [ ] **P0** `src/main/java/com/antdigital/todoapp/todo/api/controller/TodoItemController.java:72` — 将 `return convertToCreateVO(result);` 改为 `return ApiResponse.success(convertToCreateVO(result));`，并在仓库内复跑 `mvn test` 确认 BUILD SUCCESS（/tmp 副本已验证 21/21 通过）。

### P1

- [ ] **P1** `src/main/java/com/antdigital/todoapp/todo/service/impl/TodoItemServiceImpl.java:110` — 显式指定时区（如 `LocalDateTime.now(ZoneId.of("Asia/Shanghai"))`）或统一固定 JVM/DB 时区（Docker TZ / JVM -Duser.timezone），保证 gmt_create 与 serverTimezone=Asia/Shanghai 一致。
- [ ] **P1** `G16.1` — 引入 `spring-boot-starter-actuator`/Micrometer 为 /api/todo/items 增加调用量、成功率、耗时与 TODO_999 计数指标，并接入 MDC traceId（对齐设计 §6.5/§7.1）。
- [ ] **P1** `G17.1` — 接入配置中心客户端实现 `todo.create.enabled` 动态刷新，或修正 TodoProperties 注释与文档为"需重启/滚动发布生效"，并同步更新设计 §7.3 承诺。

### P2

- [ ] **P2** `A2.4` — 统一 import 排序为 ASCII 字典序（`java.*` 先于 `org.*`）或引入格式化规则固化现有风格。
- [ ] **P2** `src/main/java/com/antdigital/todoapp/todo/api/controller/TodoSystemExceptionHandler.java:33` — 限定 `@RestControllerAdvice(basePackages = "com.antdigital.todoapp.todo")`，并评估将 `ErrorResponseException` 类框架异常排除出兜底以保留 HTTP 语义。
- [ ] **P2** `S8.1` — 在部署清单/网关配置中强制剥离客户端携带的 `X-User-Id` 请求头（文档化部署约束）。
- [ ] **P2** `src/main/resources/application.yml:10` — 生产 profile 移除 `MYSQL_PASSWORD` 默认回退值（仅保留环境变量注入）。
- [ ] **P2** `src/main/resources/application.yml:8` — 按环境评估启用 MySQL TLS（移除 useSSL=false 或按环境覆盖）。
- [ ] **P2** `G11.2` — 为 LoginUserInterceptor/WebMvcConfig 补充单测（X-User-Id 缺失返回 401、afterCompletion 清理 ThreadLocal、/api/** 路径注册）。
