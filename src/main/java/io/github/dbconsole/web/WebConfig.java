package io.github.dbconsole.web;

import io.github.dbconsole.auth.SessionService;
import java.util.concurrent.TimeUnit;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 层装配：登录会话拦截器与工作台静态资源。
 *
 * <p>内嵌隔离：拦截范围与资源路径都限定在 {@code /dbconsole} 之下，宿主自身的请求、
 * 拦截器与静态资源不受影响。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

  private static final String STATIC_ROOT = "classpath:/static/dbconsole/";
  private static final String HASHED_ASSETS = "/assets/";
  private static final long HASHED_ASSET_MAX_AGE_DAYS = 365;

  private final SessionService sessions;

  public WebConfig(SessionService sessions) {
    this.sessions = sessions;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry
        .addInterceptor(new SessionAuthInterceptor(sessions))
        .addPathPatterns(DbConsolePaths.API_PATTERN)
        .excludePathPatterns(
            DbConsolePaths.API_ROOT + "/auth/login", DbConsolePaths.API_ROOT + "/auth/logout");
  }

  /**
   * 工作台静态资源的显式映射：宿主关闭默认静态资源映射（{@code spring.web.resources.add-mappings=false}，
   * 纯接口服务常见）时页面仍可访问，缓存策略也不随宿主的 {@code spring.web.resources.cache} 配置变化。
   *
   * <p>入口页面不允许浏览器存储：构件内文件的修改时间固定为 1980 年（可重现构建），跨版本也不变——
   * 不设缓存头时浏览器按它做启发式缓存，等于永久缓存；设 {@code no-cache} 时浏览器虽会回源校验，
   * 服务端按同一个修改时间仍然回 304。两种情况下升级构件后浏览器都会沿用指向旧资源的旧页面，
   * 所以入口页面用 {@code no-store}（仅 500 余字节）。{@code assets/} 下的文件名带内容哈希，可以长期缓存。
   */
  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    registry
        .addResourceHandler(DbConsolePaths.PAGES + "/**")
        .addResourceLocations(STATIC_ROOT)
        .setCacheControl(CacheControl.noStore());
    registry
        .addResourceHandler(DbConsolePaths.PAGES + HASHED_ASSETS + "**")
        .addResourceLocations(STATIC_ROOT + HASHED_ASSETS)
        .setCacheControl(
            CacheControl.maxAge(HASHED_ASSET_MAX_AGE_DAYS, TimeUnit.DAYS).cachePublic());
  }
}
