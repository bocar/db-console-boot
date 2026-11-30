package io.github.dbconsole.auth;

import io.github.dbconsole.config.DbConsoleProperties;
import java.time.Clock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 登录会话装配。
 *
 * <p>内嵌说明：时钟取系统时钟而非容器 Bean（宿主可能注册自己的 {@code Clock}）。
 */
@Configuration
public class AuthConfig {

  // 显式命名：避免与宿主的同名 Bean 冲突
  @Bean("dbConsoleSessionService")
  public SessionService sessionService(
      DbConsoleProperties properties, ApplicationEventPublisher eventPublisher) {
    return new SessionService(
        properties.login(), properties.session().timeout(), Clock.systemUTC(), eventPublisher);
  }
}
