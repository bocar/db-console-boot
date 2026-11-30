# 从参考项目回移

本项目是参考项目 `db-console`（Java 17 + Spring Boot 3.4）的 Java 8 + Spring Boot 2.7.18 回移分支。两边的包名、类名、构造器签名与 `x()` 访问器名保持一致，修复可以逐文件对照回移；参考项目用到的 Java 9+ 语法与 API 需要按下面的约定转换。

回移时不改业务逻辑、不重构；参考项目的既有行为问题不在这里顺手修。

## 源码

- `record` 改为 `final` 类：`private final` 字段、同名 `x()` 访问器、手写 `equals`/`hashCode`；校验注解放在字段上。`sealed` 改为普通接口。
- 到达 JSON 的类型：访问器加 `@JsonProperty("字段名")`；被反序列化的类型，构造器加 `@JsonCreator` 且每个参数加 `@JsonProperty`。`JsonContractTest` 负责检查遗漏。
- Java 9+ API 走 `io.github.dbconsole.util.Java8`（`list`、`listCopy`、`set`、`map`、`hex`、`isBlank`、`repeat`）。
- `instanceof` 模式、箭头 `switch`、`switch` 表达式、`var`、文本块改写为 Java 8 语法。
- `jakarta.*` 改为 `javax.*`；测试里的 `@MockitoBean` 改为 `@MockBean`。

## Spring 装配与路径

- 控制器映射写成 `DbConsolePaths.API_ROOT + "/xxx"`，测试路径以 `/dbconsole/api/` 开头。
- `@Bean` 方法显式命名为 `dbConsoleXxx`，不占用宿主可能已有的 Bean 短名。
- 工作台不从容器取 `Clock`、`ObjectMapper`、`DataSource`，由配置类自行创建。
