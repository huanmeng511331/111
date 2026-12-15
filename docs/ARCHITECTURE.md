# ARCHITECTURE.md

> todo-app 待办事项应用架构说明（需求：1215对话创建任务-多仓，最小闭环：仅创建，系分见 `.agents/20261215-1215对话创建任务-多仓_目标_帮助用/design.md`）

## 模块边界与依赖方向

common（公共基础包） <- todo.api（Web 层） <- todo.service（Service 层） <- todo.dao（DAO 层） <- MySQL

| 模块 | 职责 | 不得包含 |
|------|------|----------|
| todoapp.common | 通用响应（ApiResponse）、公共结果码、BusinessException、登录态上下文、Web 公共组件（拦截器/全局异常处理） | 业务规则、SQL、模块错误码 |
| todoapp.todo.api | REST Controller（W01）、JSR-303 参数校验、VO 转换、模块异常兜底 | DB 操作、业务计算 |
| todoapp.todo.service | 待办事项创建业务规则校验（R01~R04）、结果组装 | HTTP 处理、直接 SQL |
| todoapp.todo.dao | MyBatis Mapper、DO 实体（todo_item 表访问） | Controller、业务编排 |

## 分层调用链

TodoItemController（Web 层）→ TodoItemService（Service 层）→ TodoItemMapper（DAO 层）→ MySQL

- 上层依赖下层，禁止反向依赖与循环依赖
- common 为公共基础包：模块（todo）可依赖 common，common 不得依赖模块（模块错误码 TODO_xxx 归属 todo 模块的 TodoResultCodeEnum，兜底处理器 TodoSystemExceptionHandler 因此放在 todo 模块）
- 异常处理器优先级：GlobalExceptionHandler（common，@Order 最高）先处理 BusinessException/参数校验/请求体不可读；TodoSystemExceptionHandler（todo，@Order 最低）兜底未知异常为 TODO_999

## 配置分层

application.yml < 环境变量 < 启动参数

敏感配置（DB 密码）通过环境变量注入（MYSQL_HOST / MYSQL_PORT / MYSQL_DATABASE / MYSQL_USERNAME / MYSQL_PASSWORD），禁止写入明文凭证。

模块配置：`todo.create.enabled`（应急止损开关，关闭后 /api/todo/items 快速拒绝；变更需重启/滚动发布生效，当前未接入配置中心动态刷新）。

## 错误处理

业务异常统一为 `BusinessException`（code + msg），由 `GlobalExceptionHandler` 统一转换为出参；禁止吞掉异常。

出参契约：`{code, msg, data}`，code = "OK" 表示成功；业务错误以 HTTP 200 + 出参 code 承载（oneapi 契约）；登录态缺失（X-User-Id 请求头缺失）由 LoginUserInterceptor 返回 401。

## 安全约束

- 归属用户标识取自登录态请求头 X-User-Id（LoginUserInterceptor 注入 ThreadLocal 上下文），请求体 userId 字段一律忽略（水平权限 R04）
- MyBatis 全部使用 #{} 预编译参数绑定，禁止 ${} 拼接
- 日志不输出 description 全文（仅长度与前 16 字符摘要）；不输出 SQL 明文参数
- 参数校验双层：Controller JSR-303 注解（PARAM_ERROR）+ Service 业务规则兜底（TODO_001~003）
- 生产经由内部统一登录网关访问，网关须剥离客户端伪造的 X-User-Id / X-Trace-Id 同名请求头（防绕过网关伪造身份）

## 监控埋点

- Micrometer（spring-boot-starter-actuator）：`todo.create.request`（Counter，tag code=结果码）/ `todo.create.request.duration`（Timer），详见 docs/modules/todo/README.md
- 日志 traceId：LoginUserInterceptor 写入 MDC（网关注入 X-Trace-Id，缺失时自行生成），logging.pattern.level 携带 traceId

## 测试策略

- Service 层：JUnit 5 + Mockito + AssertJ 单元测试（AAA 模式，Mock Mapper）
- API 层：MockMvc standalone 测试（参数校验、错误码路由、应急开关）
- DAO 层：依赖 MySQL 实库（todo_item），环境具备后执行 mvn test 验证

## AI 编码约束

- 改动前先读本文件与 docs/modules/todo/README.md
- 不跨模块边界修改（common 不引入 todo 模块依赖）
- 新增接口须同步模块文档 API 列表
- 数据库 Schema 变更同步 src/main/resources/sql/todo_item.sql
