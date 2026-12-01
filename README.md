# db-console-boot

基于 Java 8 + Spring Boot 2.7.18 的浏览器数据库客户端：浏览表结构、安全地执行 SQL、管理事务。它作为 Maven 依赖内嵌到其他项目，宿主加上依赖即可拥有独立的数据库维护功能，一般不单独部署。页面随构件分发、由宿主直接提供，不设独立前端服务，也**无需应用库、应用表**。

本项目是独立部署的 [db-console](https://github.com/bocar/db-console)（Java 17 + Spring Boot 3.4）的回移分支：功能范围、业务规则与领域术语以参考项目为准，代码为兼容 Java 8 做了等价回移。功能与验收条件见 [项目需求](docs/REQUIREMENTS.md)，设计取舍见 [ADR-0001](docs/adr/0001-embedded-boot2-java8-port.md)。

> **安全提示**：Spring Boot 2.7 的开源支持已于 2023 年 11 月结束，本组件持有数据库凭据且可执行写入。引入方须自行跟踪并修补依赖漏洞（或购买 Spring 商业支持），不要把它暴露到不可信网络。

## 宿主接入

要求：Spring Boot 2.7.18 的 Servlet Web 应用，运行在 JDK 8 及以上。更早的 Boot 2.x 未作验证。

### 1. 引入依赖

```xml
<dependency>
  <groupId>io.github.dbconsole</groupId>
  <artifactId>db-console-boot</artifactId>
  <version>0.1.0</version>
</dependency>
```

无需任何装配代码：依赖在类路径上即自动挂载。

### 2. 配置

在宿主自己的配置文件中增加 `db-console.*`，完整样例见 [config/db-console.example.yml](config/db-console.example.yml) 与 [config/datasources.example.yml](config/datasources.example.yml)。

```yaml
db-console:
  login:
    username: admin
    password: ${DB_CONSOLE_ADMIN_PASSWORD}
  session:
    timeout: PT8H
  execution:
    timeout: PT30S
    max-sql-length: 20000
    max-concurrency: 4
    default-page-size: 100
    max-page-size: 1000
    max-cell-bytes: 65536
    max-result-bytes: 10485760
  transaction:
    idle-timeout: PT10M
  audit:
    directory: ./audit
    retention: P30D
  data-sources:
    - id: mysql-development
      display-name: MySQL 开发库
      environment: DEVELOPMENT
      database-type: MYSQL
      compatibility-mode: NATIVE
      jdbc-url: jdbc:mysql://127.0.0.1:3306/db_console_example
      username: db_console_example
      credential-ref: DB_CONSOLE_MYSQL_DEVELOPMENT_PASSWORD
```

- 数据库密码不落配置文件：`credential-ref` 指向环境变量名。
- 启动时校验配置；登录配置、必填项或凭据引用缺失时**宿主启动失败**并说明原因。配置通过重启生效。
- `environment` 决定二次确认的严格程度：`PRODUCTION` 下所有增删改都要确认，其他环境只确认最外层没有 `WHERE` 的更新或删除。
- 审计目录相对路径按宿主的工作目录解析。

### 3. 访问

打开 `http://<宿主地址>:<端口>/<context-path>/dbconsole/`。宿主配置了 `server.servlet.context-path` 时无需任何额外设置，页面资源与接口地址都相对页面地址解析。

### 宿主侧需要配合的事项

| 事项 | 说明 |
| --- | --- |
| Spring Security | 自行放行 `/dbconsole/**`。工作台自带登录会话，不接入宿主的登录态。 |
| CSRF 防护 | 工作台接口全部是 `POST`/`DELETE` JSON 请求，开启 CSRF 的宿主需放行 `/dbconsole/**`。 |
| 关闭工作台 | 某环境不需要时设 `db-console.enabled=false`，不注册任何工作台 Bean。 |
| 定时任务 | 事务空闲清理需要调度，`@EnableScheduling` 随依赖开启；宿主未开启时会一并开启。 |
| JSON 定制 | 工作台接口经宿主的 MVC 消息转换器收发，宿主的 Jackson 定制与全局 `ResponseBodyAdvice` 同样作用于它。审计文件与 401 响应使用工作台自持的序列化器，不受影响。 |
| 静态资源缓存 | 工作台自带缓存策略，不随宿主的 `spring.web.resources.cache` 变化：入口页面不缓存，升级依赖后浏览器直接加载新版本；`assets/` 下的资源缓存一年。 |

工作台不占用宿主资源：不注册 `DataSource`，不复用宿主的 `DataSource` 与事务管理器（经 DriverManager 自行建连）；全部 Bean 名带 `dbConsole` 前缀；异常处理只接管工作台自己的控制器；会话 Cookie 路径限定在 `/dbconsole`。

## 独立启动

偶尔需要脱离宿主单独运行时，使用 `-exec` 构件（页面仍在 `/dbconsole/`，根路径会跳转过去）。

```bash
mvn clean package
java -jar target/db-console-boot-exec.jar
```

外部配置放在单独文件中，通过 `SPRING_CONFIG_ADDITIONAL_LOCATION` 引入，并设置登录密码与各数据源的凭据环境变量：

```bash
export DB_CONSOLE_ADMIN_PASSWORD="replace-with-a-login-password"
export SPRING_CONFIG_ADDITIONAL_LOCATION="file:/absolute/path/db-console.yml,file:/absolute/path/datasources.yml"
java -jar target/db-console-boot-exec.jar
```

## 构建与测试

**Java 代码必须兼容 JDK 8 及以上。** 构件以 Java 8 字节码交付，CI 在 JDK 8、11、17、21、25 上各跑一遍测试（前端只在 JDK 8 一档运行）。两处机制让问题不必等到 JDK 8 的宿主上才暴露：

- 用 JDK 9 及以上构建时，编译器按 Java 8 的 API 签名编译，误用新 API 在编译期即失败。
- 构建一开始就由 Enforcer 检查全部依赖的字节码不高于 Java 8，引入用更高版本 Java 编译的依赖即构建失败；跳过测试的构建同样受检。

使用 Maven 3.6.3 及以上版本；构建与测试在上述五个 JDK 上均可进行。

| 用途 | 命令 |
| --- | --- |
| 安装到本机 Maven 仓库（供宿主引用） | `mvn install` |
| 运行全部测试（含前端构建与测试） | `mvn test` |
| 运行单个后端测试类 | `mvn -Dtest=ClassName test` |
| 单独复跑 MySQL 集成验收（共享远程库） | `mvn test -Pmysql-it` |
| 发布前检查 | `mvn clean verify` |

`mvn package` 产出两个构件：主构件 `db-console-boot-0.1.0.jar`（供宿主依赖）与 `db-console-boot-0.1.0-exec.jar`（可独立启动）。Maven 会自动安装锁定版本的 Node.js 与 pnpm，执行前端依赖安装、类型检查与 Vite 构建，再把产物复制到 jar 的 `static/dbconsole/` 目录。

MySQL 集成验收指向共享远程库，默认套件按标签排除：复跑需 `mvn test -Pmysql-it` 且设置 `DB_CONSOLE_MYSQL_WORKNOTE_PASSWORD`，缺失时整类跳过。DM8 集成验收随默认套件，凭据 `DB_CONSOLE_DM8_NAVIC_PASSWORD` 在位时实跑，缺失时跳过。

## 与参考项目的差异

| 方面 | db-console（参考项目） | db-console-boot |
| --- | --- | --- |
| 运行环境 | JDK 17 及以上 + Spring Boot 3.4（jakarta） | JDK 8 及以上 + Spring Boot 2.7.18（javax） |
| 交付形态 | 可执行 JAR、Docker 镜像、离线交付包 | Maven 依赖（自动装配），另保留 `-exec` 构件 |
| 接入方式 | 宿主显式装配 | 加依赖即自动装配 |
| 路径 | `/` 与 `/api/**` | `/dbconsole/` 与 `/dbconsole/api/**` |
| 值类型 | `record`、`sealed` | 等价的不可变类 |
| 数据库驱动 | 随包分发 | 随依赖传递到宿主（MySQL Connector/J 8.0.33、DmJdbcDriver18 8.1.3.140） |
| 静态资源缓存 | 入口页面不缓存；`/assets/` 下按 Vite 命名形态匹配的资源缓存一年（`immutable`） | 入口页面不缓存；`/dbconsole/assets/**` 缓存一年（`public`） |

真实达梦库实测发现的四处问题——达梦超时分类、无响应体接口的状态码、会话历史刷新、入口页面缓存——两个项目都已修复，行为一致；经过与取舍见 [ADR-0002](docs/adr/0002-fix-upstream-gaps-ahead-of-reference.md)。

Docker 镜像与离线交付包没有随本项目回移。

## 从参考项目回移

包名与类名和参考项目保持一致，修复可以逐文件对照回移，但参考项目使用的 Java 9+ 语法与 API 需要按固定约定转换：`record` 改为带 `x()` 访问器的不可变类，JSON 类型显式标注 `@JsonProperty` / `@JsonCreator`，Java 9+ 的集合工厂、十六进制等 API 走 `io.github.dbconsole.util.Java8`。`JsonContractTest` 会检查每个 JSON 类型的字段与 Jackson 注解一一对应，回移漏标时测试失败。约定全文见 [docs/PORTING.md](docs/PORTING.md)。

代码规范：Java 采用 Google Java Style（两空格缩进、显式导入）；Vue 采用单文件组件 + Composition API + TypeScript 严格检查。详见 [开发规范](docs/REQUIREMENTS.md#4-开发规范)。领域术语以 [GLOSSARY.md](GLOSSARY.md) 为准。
