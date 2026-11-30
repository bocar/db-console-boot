package io.github.dbconsole.transaction;

import io.github.dbconsole.audit.AuditService;
import io.github.dbconsole.auth.SessionService;
import io.github.dbconsole.config.DbConsoleProperties;
import io.github.dbconsole.jdbc.ConnectionFactory;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 事务层装配：手动事务管理器与空闲清理调度。
 *
 * <p>内嵌说明：时钟取系统时钟而非容器 Bean（宿主可能注册自己的 {@code Clock}）；
 * {@code @EnableScheduling} 是容器级开关，宿主若尚未开启会随本配置一并开启。
 */
@Configuration
@EnableScheduling
public class TransactionConfig {

  // 显式命名：宿主通常自带名为 transactionManager 的事务管理器 Bean，默认方法名会与之冲突
  @Bean("dbConsoleTransactionManager")
  public TransactionManager transactionManager(
      ConnectionFactory connections,
      SessionService sessions,
      AuditService audit,
      DbConsoleProperties properties) {
    return new TransactionManager(
        connections, sessions, audit, properties.transaction().idleTimeout(), Clock.systemUTC());
  }
}
