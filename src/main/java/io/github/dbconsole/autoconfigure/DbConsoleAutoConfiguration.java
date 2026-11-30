package io.github.dbconsole.autoconfigure;

import io.github.dbconsole.config.DbConsoleProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication.Type;
import org.springframework.boot.context.TypeExcludeFilter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;

/**
 * 工作台自动装配：宿主引入依赖即挂载 {@code /dbconsole/} 页面与 {@code /dbconsole/api/} 接口。
 *
 * <p>装配范围只在 Servlet Web 应用内生效；{@code db-console.enabled=false} 可整体关闭。
 * 组件经扫描注册（Bean 名统一加 {@code dbConsole} 前缀，避免与宿主重名）；启动类与自动装配
 * 基础设施自身不在扫描结果内。排除过滤器与 {@code @SpringBootApplication} 保持一致，其中
 * {@link TypeExcludeFilter} 让测试切片与 {@code @TestConfiguration} 不被扫描带入。
 */
@Configuration
@ConditionalOnWebApplication(type = Type.SERVLET)
@ConditionalOnProperty(
    prefix = "db-console",
    name = "enabled",
    havingValue = "true",
    matchIfMissing = true)
@EnableConfigurationProperties(DbConsoleProperties.class)
@ComponentScan(
    basePackages = "io.github.dbconsole",
    nameGenerator = DbConsoleBeanNameGenerator.class,
    excludeFilters = {
      @Filter(
          type = FilterType.REGEX,
          pattern = {
            "io\\.github\\.dbconsole\\.DbConsoleApplication",
            "io\\.github\\.dbconsole\\.autoconfigure\\..*"
          }),
      @Filter(type = FilterType.CUSTOM, classes = TypeExcludeFilter.class)
    })
public class DbConsoleAutoConfiguration {}
