package io.github.dbconsole.jdbc;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.dbconsole.config.DbConsoleProperties.CompatibilityMode;
import io.github.dbconsole.config.DbConsoleProperties.DataSourceEnvironment;
import io.github.dbconsole.config.DbConsoleProperties.DatabaseType;
import java.util.Objects;

/** 浏览器可见的数据源公开信息：不含连接信息与凭据（F-02）。 */
public final class DataSourceSummary {

  private final String id;
  private final String displayName;
  private final DataSourceEnvironment environment;
  private final DatabaseType databaseType;
  private final CompatibilityMode compatibilityMode;

  public DataSourceSummary(
      String id,
      String displayName,
      DataSourceEnvironment environment,
      DatabaseType databaseType,
      CompatibilityMode compatibilityMode) {
    this.id = id;
    this.displayName = displayName;
    this.environment = environment;
    this.databaseType = databaseType;
    this.compatibilityMode = compatibilityMode;
  }

  @JsonProperty("id")
  public String id() {
    return id;
  }

  @JsonProperty("displayName")
  public String displayName() {
    return displayName;
  }

  @JsonProperty("environment")
  public DataSourceEnvironment environment() {
    return environment;
  }

  @JsonProperty("databaseType")
  public DatabaseType databaseType() {
    return databaseType;
  }

  @JsonProperty("compatibilityMode")
  public CompatibilityMode compatibilityMode() {
    return compatibilityMode;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof DataSourceSummary)) {
      return false;
    }
    DataSourceSummary that = (DataSourceSummary) other;
    return Objects.equals(id, that.id)
        && Objects.equals(displayName, that.displayName)
        && environment == that.environment
        && databaseType == that.databaseType
        && compatibilityMode == that.compatibilityMode;
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, displayName, environment, databaseType, compatibilityMode);
  }

  @Override
  public String toString() {
    return "DataSourceSummary[id="
        + id
        + ", displayName="
        + displayName
        + ", environment="
        + environment
        + ", databaseType="
        + databaseType
        + ", compatibilityMode="
        + compatibilityMode
        + "]";
  }
}
