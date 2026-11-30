package io.github.dbconsole.jdbc;

import io.github.dbconsole.config.DbConsoleProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** JDBC 层装配：数据源注册表与连接测试。 */
@Configuration
public class JdbcConfig {

  // 显式命名：避免与宿主的同名 Bean 冲突
  @Bean("dbConsoleCredentialSource")
  public CredentialSource credentialSource() {
    return CredentialSource.fromEnvironment();
  }

  @Bean("dbConsoleDataSourceRegistry")
  public DataSourceRegistry dataSourceRegistry(
      DbConsoleProperties properties, CredentialSource credentials) {
    return new DataSourceRegistry(properties, credentials);
  }

  @Bean("dbConsoleConnectionFactory")
  public ConnectionFactory connectionFactory(DbConsoleProperties properties) {
    return new ConnectionFactory(properties);
  }

  @Bean("dbConsoleConnectionTester")
  public ConnectionTester connectionTester(
      DataSourceRegistry registry, ConnectionFactory connections) {
    return new ConnectionTester(registry, connections);
  }
}
