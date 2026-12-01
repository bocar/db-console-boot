# 从参考项目回移

本项目是参考项目 `db-console`（Java 17 + Spring Boot 3.4）的 Java 8 + Spring Boot 2.7.18 回移分支。两边的包名、类名、构造器签名与 `x()` 访问器名保持一致，修复可以逐文件对照回移；参考项目用到的 Java 9+ 语法与 API 需要按下面的约定转换。

回移时不改业务逻辑、不重构。参考项目的既有行为问题默认不在这里顺手修。

## 同步修复

参考项目的提交按文件对照搬过来：路径从 `/api/` 变为 `/dbconsole/api/`，`jakarta.*` 变为 `javax.*`，用到的 Java 9+ 语法与 API 按下面的约定转换。套用之后逐行核对新增代码都已落地。个别文件两边结构不同，同步时手工处理而不要整体覆盖，目前是 `WebConfig`（本项目的资源映射限定在 `/dbconsole` 下）。

## 源码

- `record` 改为 `final` 类：`private final` 字段、同名 `x()` 访问器、手写 `equals`/`hashCode`；校验注解放在字段上。`sealed` 改为普通接口。
- 到达 JSON 的类型：访问器加 `@JsonProperty("字段名")`；被反序列化的类型，构造器加 `@JsonCreator` 且每个参数加 `@JsonProperty`。`JsonContractTest` 负责检查遗漏。
- Java 9+ API 走 `io.github.dbconsole.util.Java8`（`list`、`listCopy`、`set`、`map`、`hex`、`isBlank`、`repeat`）。
- `instanceof` 模式、箭头 `switch`、`switch` 表达式、`var`、文本块改写为 Java 8 语法。
- `jakarta.*` 改为 `javax.*`；测试里的 `@MockitoBean` 改为 `@MockBean`。

## Spring 装配与路径

- 控制器映射写成 `DbConsolePaths.API_ROOT + "/xxx"`，测试路径以 `/dbconsole/api/` 开头。
- `@Bean` 方法显式命名为 `dbConsoleXxx`，不占用宿主可能已有的 Bean 短名。
- 不返回响应体的接口必须设 204（`response.setStatus(SC_NO_CONTENT)`）：前端对无返回值调用只接受 204，200 空响应体会被当作失败。
- 驱动异常的超时判定：`ConnectionFailureKind.isExecutionTimeout` 只认驱动的超时异常形态（含达梦），查询路径用它；数据库侧的锁等待超时按执行失败回显原因。不要另写 `instanceof SQLTimeoutException`。
- 工作台不从容器取 `Clock`、`ObjectMapper`、`DataSource`，由配置类自行创建。
