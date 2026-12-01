package com.example.host;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.dbconsole.auth.SessionService;
import io.github.dbconsole.autoconfigure.DbConsoleAutoConfiguration;
import io.github.dbconsole.jdbc.UnknownDataSourceException;
import io.github.dbconsole.transaction.TransactionManager;
import io.github.dbconsole.web.AuthTestSupport;
import java.io.IOException;
import java.time.Clock;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.TransactionStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.NestedServletException;

/**
 * 内嵌形态验收：模拟一个只开启自动装配、不扫描工作台包的 Boot 2.7 宿主，验证「加依赖即可用」、
 * 路径前缀 {@code /dbconsole}，以及与宿主容器之间的隔离。
 *
 * <p>本类放在 {@code io.github.dbconsole} 之外：工作台的异常处理按包名限定作用范围，宿主的
 * 控制器必须真的在别的包里，隔离才是被验证过的。
 */
@SpringBootTest(classes = EmbeddedConsoleTest.HostApplication.class)
@AutoConfigureMockMvc
class EmbeddedConsoleTest {

  private static final String STATIC_ROOT = "classpath:static/dbconsole/";
  private static final String ENTRY_PAGE_RESOURCE = STATIC_ROOT + "index.html";
  private static final ResourcePatternResolver RESOLVER = new PathMatchingResourcePatternResolver();

  /** 模拟宿主：除自动装配外不做任何装配，并带有宿主自己的 {@code clock} 与 {@code transactionManager}。 */
  @Configuration
  @EnableAutoConfiguration
  static class HostApplication {

    /** 宿主自己的时钟，与工作台无关。 */
    @Bean
    Clock clock() {
      return Clock.systemDefaultZone();
    }

    /** 宿主自己的事务管理器：用 JDBC / JPA 的宿主普遍有这个 Bean 名。 */
    @Bean
    PlatformTransactionManager transactionManager() {
      return new HostTransactionManager();
    }

    /** 宿主自己的接口：工作台的异常处理不得接管它。 */
    @Bean
    HostController hostController() {
      return new HostController();
    }
  }

  /** 宿主事务管理器的占位实现：一旦被工作台调用即失败。 */
  static class HostTransactionManager implements PlatformTransactionManager {

    @Override
    public TransactionStatus getTransaction(TransactionDefinition definition)
        throws TransactionException {
      throw new IllegalStateException("宿主事务管理器不应被工作台调用");
    }

    @Override
    public void commit(TransactionStatus status) throws TransactionException {
      throw new IllegalStateException("宿主事务管理器不应被工作台调用");
    }

    @Override
    public void rollback(TransactionStatus status) throws TransactionException {
      throw new IllegalStateException("宿主事务管理器不应被工作台调用");
    }
  }

  @RestController
  static class HostController {

    @GetMapping("/host/failure")
    public String failure() {
      throw new UnknownDataSourceException("host-source");
    }
  }

  @Autowired private ApplicationContext context;

  @Autowired private MockMvc mockMvc;

  @Test
  @DisplayName("宿主仅靠自动装配即挂载工作台：接口在 /dbconsole/api 下，原 /api 不再有映射")
  void mountsConsoleUnderPrefixWithoutComponentScan() throws Exception {
    mockMvc
        .perform(get("/dbconsole/api/auth/session"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));

    mockMvc.perform(get("/api/auth/session")).andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("工作台 Bean 统一加 dbConsole 前缀：宿主的 clock、transactionManager 原样保留")
  void prefixesBeanNamesAndLeavesHostBeansUntouched() {
    assertThat(context.getBeanNamesForType(SessionService.class))
        .containsExactly("dbConsoleSessionService");
    assertThat(context.getBeanNamesForType(TransactionManager.class))
        .containsExactly("dbConsoleTransactionManager");
    assertThat(context.getBean("transactionManager")).isInstanceOf(HostTransactionManager.class);
    assertThat(context.getBeanNamesForType(Clock.class)).containsExactly("clock");
  }

  @Test
  @DisplayName("首页入口：无尾斜杠重定向到带尾斜杠地址，带尾斜杠转发到前端页面")
  void routesConsolePages() throws Exception {
    mockMvc
        .perform(get("/dbconsole"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/dbconsole/"));

    mockMvc
        .perform(get("/dbconsole/"))
        .andExpect(status().isOk())
        .andExpect(forwardedUrl("/dbconsole/index.html"));
  }

  @Test
  @DisplayName("入口页面不允许浏览器存储：构件内文件的修改时间固定为 1980 年，回源校验也会得到 304")
  void entryPageIsNeverStored() throws Exception {
    assumeConsoleBundleIsBuilt();

    MvcResult entry =
        mockMvc.perform(get("/dbconsole/index.html")).andExpect(status().isOk()).andReturn();

    assertThat(entry.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
  }

  @Test
  @DisplayName("文件名带内容哈希的静态资源可以长期缓存")
  void hashedAssetsAreCachedForLongTerm() throws Exception {
    assumeConsoleBundleIsBuilt();
    Resource bundle = consoleBundleScript();

    // 不用 andExpect(header()...): 失败时它会把几 MB 的脚本内容整个打进报告
    MvcResult asset =
        mockMvc
            .perform(get("/dbconsole/assets/" + bundle.getFilename()))
            .andExpect(status().isOk())
            .andReturn();

    assertThat(asset.getResponse().getHeader("Cache-Control"))
        .isEqualTo("max-age=31536000, public");
  }

  /** 前端产物由 Maven 的 generate-resources 阶段生成；IDE 内未构建前端时跳过依赖它的用例。 */
  private static void assumeConsoleBundleIsBuilt() {
    Assumptions.assumeTrue(
        RESOLVER.getResource(ENTRY_PAGE_RESOURCE).exists(), "未找到前端构建产物，跳过静态资源相关断言");
  }

  private static Resource consoleBundleScript() throws IOException {
    Resource[] scripts = RESOLVER.getResources(STATIC_ROOT + "assets/index-*.js");
    assertThat(scripts).as("Vite 产出的带哈希主脚本").isNotEmpty();
    return scripts[0];
  }

  @Test
  @DisplayName("宿主配置 context-path 时，首页重定向与接口路径相对上下文路径生效")
  void worksUnderServletContextPath() throws Exception {
    mockMvc
        .perform(get("/app/dbconsole").contextPath("/app").servletPath("/dbconsole"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/app/dbconsole/"));

    mockMvc
        .perform(
            get("/app/dbconsole/api/auth/session")
                .contextPath("/app")
                .servletPath("/dbconsole/api/auth/session"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("异常处理只接管工作台控制器：宿主接口抛出同类异常时不会得到工作台的错误结构")
  void exceptionHandlerIsScopedToConsoleControllers() throws Exception {
    // 宿主接口：异常原样抛给容器的错误处理（MockMvc 下即向上抛出），未被工作台的 advice 改写
    assertThatThrownBy(() -> mockMvc.perform(get("/host/failure")).andReturn())
        .isInstanceOf(NestedServletException.class)
        .hasCauseInstanceOf(UnknownDataSourceException.class);

    // 工作台接口：同一类异常由工作台的 advice 映射为 ApiError
    mockMvc
        .perform(
            post("/dbconsole/api/data-sources/no-such-source/connection-test")
                .cookie(AuthTestSupport.loginSession(mockMvc)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("UNKNOWN_DATA_SOURCE"));
  }

  @Test
  @DisplayName("db-console.enabled=false 时整体关闭，宿主容器中不出现任何工作台 Bean")
  void canBeSwitchedOff() {
    new WebApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(DbConsoleAutoConfiguration.class))
        .withPropertyValues("db-console.enabled=false")
        .run(
            assertable ->
                assertThat(assertable)
                    .hasNotFailed()
                    .doesNotHaveBean(SessionService.class)
                    .doesNotHaveBean("dbConsoleSessionService"));
  }
}
