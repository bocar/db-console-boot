# 以 Java 8 + Spring Boot 2.7.18 回移并经自动装配内嵌，全部路径挂在 /dbconsole 下

参考项目 db-console（Java 17 + Spring Boot 3.4）无法被 Boot 2 宿主同 JVM 引入：字节码、jakarta 命名空间与 Spring 版本三重不兼容，其 ADR-0005 / ADR-0007 当时否决了降级分支，并把「必须与 Boot 2 宿主同 JVM」留作重评触发条件。该条件现已成立，本项目即为那条分支：**回移到 Java 8 + Spring Boot 2.7.18（Boot 2 的最后一个补丁版），以 Maven 依赖交付、宿主加依赖即自动装配，页面与接口统一挂在 `/dbconsole` 前缀下，同时保留 `-exec` 构件供偶发独立运行。** 参考项目主线不动，回移放在独立仓库、独立版本线。

## Considered Options

- **宿主显式装配**（组件扫描 + 排除启动类 + 启用属性绑定，即参考项目 README 的接缝）：每个宿主都要重复同样的装配并容易漏掉排除项。交付形态既然是「加依赖」，装配责任应收在本项目内 → 自动装配。
- **复用宿主的 DataSource / JdbcTemplate**：会把工作台的连接生命周期、事务与超时策略耦合到宿主配置，且没有数据源的宿主会因数据源自动装配启动失败 → 经 DriverManager 自行建连，不依赖 `spring-boot-starter-jdbc`。
- **路径前缀做成配置项**：前缀一旦可变，文档、安全放行规则与 Cookie 路径都随之变化，而当前只有一个约定值 → 固定为 `dbconsole`（`DbConsolePaths`）。
- **页面改为服务端模板渲染**：前端是约 8000 行的 Vue 单页应用，改写等于重做而非回移 → 沿用，构建产物随 jar 分发并由宿主直接提供。
- **用 Lombok 生成回移后的样板代码**：引入注解处理器，并让源码与参考项目进一步分叉，抬高回移修复的成本 → 手写等价类。

## Consequences

- 值类型由 `record` 改为等价的不可变类（`x()` 访问器、手写 `equals`/`hashCode`），Jackson 需显式 `@JsonProperty` / `@JsonCreator`；从参考项目回移修复时须按同样约定手工转换。
- 为不干扰宿主而定的规则：工作台 Bean 名统一加 `dbConsole` 前缀；不从容器取 `Clock`、`ObjectMapper`；异常处理只接管 `io.github.dbconsole` 的控制器并排在最前；会话 Cookie 路径限定为 `/dbconsole`。
- 仍然作用于宿主的全局行为：`@EnableScheduling`（事务空闲清理）随依赖开启；宿主的 Jackson 定制、参数解析器与 `ResponseBodyAdvice` 同样作用于工作台接口；宿主的 Spring Security / CSRF 需自行放行 `/dbconsole/**`。
- Spring Boot 2.7 的开源支持已于 2023-11 结束，而本组件持有数据库凭据并可执行写入：使用方须自行承担依赖漏洞的跟踪与修补，或购买商业支持。仅在 Spring Boot 2.7.18 上验证，更早的 Boot 2.x 未作承诺。
- Docker 镜像与离线交付包未随本项目回移：独立部署不是主要形态。

## 重评触发器

- 宿主升级到 Spring Boot 3 → 改用参考项目主线构件，本项目随之退役；
- 出现 Boot 2.7.18 之外的宿主版本成为主力 → 补该版本的内嵌验收，再决定是否放宽承诺。
