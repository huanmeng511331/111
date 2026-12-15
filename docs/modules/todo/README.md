# todo 模块

## 职责

待办事项管理模块，本期为最小闭环：待办事项创建的参数校验（R01~R03）、登录态归属（R04）、落库与创建结果返回。后续查询/编辑/完成等功能在本模块内增量扩展。

## 关键类

| 类 | 职责 |
|----|------|
| TodoItemController | W01 新增待办事项接口（POST /api/todo/items），JSR-303 参数校验入口、VO 转换、应急开关检查与调用量/结果码/耗时指标埋点 |
| TodoItemService / TodoItemServiceImpl | S01 创建待办事项业务规则校验（R01~R04）与结果组装，数据库异常转 TODO_999；落库时间显式取业务时区 Asia/Shanghai（与 serverTimezone 对齐） |
| TodoItemMapper | todo_item 表数据访问（INSERT，自增主键回填） |
| TodoItemDO | 待办事项数据对象（对应表 todo_item，布尔属性 deleted 对应列 is_deleted） |
| TodoItemCreateRequest | W01 入参（name 1~64 必填不允许纯空白、description ≤512 选填；userId 字段一律忽略） |
| TodoItemCreateVO | W01 出参 data（id、gmtCreate，时间格式 yyyy-MM-dd HH:mm:ss） |
| TodoItemCreateResult | S01 出参（id、gmtCreate） |
| TodoConstants | 模块常量（名称/描述长度上限、日志摘要长度、插入成功行数） |
| TodoResultCodeEnum | 模块错误码（TODO_001/002/003/999） |
| TodoProperties | 模块配置（todo.create.enabled 应急止损开关；变更需重启/滚动发布生效，当前未接入配置中心动态刷新） |
| TodoSystemExceptionHandler | 模块系统异常兜底（作用域限定 todo 模块包，未知异常统一 TODO_999 并计数） |

## 依赖

- 向下依赖：todoapp.common（通用响应、公共结果码、BusinessException、登录态上下文、全局异常处理）
- 数据依赖：MySQL 8（表 todo_item，DDL 见 `src/main/resources/sql/todo_item.sql`）
- 不得依赖：其他业务模块（当前应用单模块）、common 不得反向依赖本模块

## 监控埋点（系分 6.5/7.1）

- `todo.create.request`（Counter，tag `code`）：W01 调用量与结果码分布；`code=TODO_999` 独立计数，成功率 = code=OK 占比
- `todo.create.request.duration`（Timer）：W01 处理耗时（含 DB 插入，P95 观测）
- 日志 traceId：LoginUserInterceptor 将网关注入的 X-Trace-Id（缺失时自行生成）写入 MDC，日志 pattern 携带 traceId
- 依赖 spring-boot-starter-actuator（Micrometer）；接入监控平台时按平台增加对应 registry（如 Prometheus）并暴露端点
- 口径说明：JSR-303 前置校验失败（PARAM_ERROR）在进入 Controller 方法前被拦截，未计入指标，可经 WARN 日志聚合观测

## 部署与安全约束

- 生产必须经由内部统一登录网关访问，网关须剥离客户端伪造的 X-User-Id / X-Trace-Id 同名请求头（防绕过网关直连伪造身份）
- 生产启用 prod profile：数据库密码仅允许环境变量 MYSQL_PASSWORD 注入（无开发默认回退）
- MySQL useSSL=false 为内网部署决策（传输未加密）；启用 TLS 时调整 JDBC URL 并配置证书

## API 接口列表

| 编号 | 方法 | 路径 | 说明 | 成功出参 | 主要错误码 |
|------|------|------|------|----------|------------|
| W01 | POST | /api/todo/items | 新增待办事项（入参 name 必填 1~64 字符、description 选填 ≤512 字符；归属取登录态） | data: {id: Long, gmtCreate: String} | PARAM_ERROR / TODO_001 / TODO_002 / TODO_003 / TODO_999 |

未登录（X-User-Id 请求头缺失）返回 HTTP 401（LoginUserInterceptor，应用侧兜底；生产由统一登录网关前置拦截）。
