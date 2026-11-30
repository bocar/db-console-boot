package io.github.dbconsole.jdbc;

import io.github.dbconsole.config.DbConsoleProperties.CompatibilityMode;
import io.github.dbconsole.config.DbConsoleProperties.DataSourceEnvironment;
import io.github.dbconsole.config.DbConsoleProperties.DatabaseType;
import io.github.dbconsole.dialect.Dialect;
import java.util.Objects;

/**
 * 解析后的数据源：含连接信息与凭据，只在服务端使用。
 * toString 不输出凭据与 URL，防止日志泄漏。
 */
public final class ResolvedDataSource {

  private final String id;
  private final String displayName;
  private final DataSourceEnvironment environment;
  private final DatabaseType databaseType;
  private final CompatibilityMode compatibilityMode;
  private final String jdbcUrl;
  private final String username;
  private final String password;

  public ResolvedDataSource(
      String id,
      String displayName,
      DataSourceEnvironment environment,
      DatabaseType databaseType,
      CompatibilityMode compatibilityMode,
      String jdbcUrl,
      String username,
      String password) {
    this.id = id;
    this.displayName = displayName;
    this.environment = environment;
    this.databaseType = databaseType;
    this.compatibilityMode = compatibilityMode;
    this.jdbcUrl = jdbcUrl;
    this.username = username;
    this.password = password;
  }

  public String id() {
    return id;
  }

  public String displayName() {
    return displayName;
  }

  public DataSourceEnvironment environment() {
    return environment;
  }

  public DatabaseType databaseType() {
    return databaseType;
  }

  public CompatibilityMode compatibilityMode() {
    return compatibilityMode;
  }

  public String jdbcUrl() {
    return jdbcUrl;
  }

  public String username() {
    return username;
  }

  public String password() {
    return password;
  }

  /** 方言值对象（F-17 深化）：方言知识（族判定/引用/分析器）的取用入口。 */
  public Dialect dialect() {
    return new Dialect(databaseType, compatibilityMode);
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof ResolvedDataSource)) {
      return false;
    }
    ResolvedDataSource that = (ResolvedDataSource) other;
    return Objects.equals(id, that.id)
        && Objects.equals(displayName, that.displayName)
        && environment == that.environment
        && databaseType == that.databaseType
        && compatibilityMode == that.compatibilityMode
        && Objects.equals(jdbcUrl, that.jdbcUrl)
        && Objects.equals(username, that.username)
        && Objects.equals(password, that.password);
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        id,
        displayName,
        environment,
        databaseType,
        compatibilityMode,
        jdbcUrl,
        username,
        password);
  }

  @Override
  public String toString() {
    return "ResolvedDataSource[" + id + "]";
  }
}
