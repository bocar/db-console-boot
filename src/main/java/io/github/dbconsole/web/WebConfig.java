package io.github.dbconsole.web;

import io.github.dbconsole.auth.SessionService;
import org.springframework.context.annotation.Configuration;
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
   * 纯接口服务常见）时页面仍可访问。
   */
  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    registry
        .addResourceHandler(DbConsolePaths.PAGES + "/**")
        .addResourceLocations("classpath:/static/dbconsole/");
  }
}
