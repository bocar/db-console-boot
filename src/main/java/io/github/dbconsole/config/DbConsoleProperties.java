package io.github.dbconsole.config;

import io.github.dbconsole.util.Java8;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.ConstructorBinding;
import org.springframework.validation.annotation.Validated;

/** 应用配置模型（{@code db-console.*}）：不可变值对象，经构造器绑定，改配置需重启。 */
@Validated
@ConstructorBinding
@ConfigurationProperties(prefix = "db-console")
public final class DbConsoleProperties {

  @NotNull @Valid private final LoginProperties login;
  @NotNull @Valid private final SessionProperties session;
  @NotNull @Valid private final ExecutionProperties execution;
  @NotNull @Valid private final TransactionProperties transaction;
  @NotNull @Valid private final AuditProperties audit;
  @Valid private final ScriptProperties script;
  @Valid private final ResultEditProperties resultEdit;
  @Valid private final List<DataSourceProperties> dataSources;

  /** 构造期收口缺省：script/resultEdit 未配置时取默认值，dataSources 未配置时为空列表。 */
  public DbConsoleProperties(
      LoginProperties login,
      SessionProperties session,
      ExecutionProperties execution,
      TransactionProperties transaction,
      AuditProperties audit,
      ScriptProperties script,
      ResultEditProperties resultEdit,
      List<DataSourceProperties> dataSources) {
    this.login = login;
    this.session = session;
    this.execution = execution;
    this.transaction = transaction;
    this.audit = audit;
    this.script = script == null ? ScriptProperties.defaults() : script;
    this.resultEdit = resultEdit == null ? ResultEditProperties.defaults() : resultEdit;
    this.dataSources = dataSources == null ? Collections.emptyList() : Java8.listCopy(dataSources);
    long distinctIds = this.dataSources.stream().map(DataSourceProperties::id).distinct().count();
    if (distinctIds != this.dataSources.size()) {
      throw new IllegalArgumentException("Datasource identifiers must be unique");
    }
  }

  public LoginProperties login() {
    return login;
  }

  public SessionProperties session() {
    return session;
  }

  public ExecutionProperties execution() {
    return execution;
  }

  public TransactionProperties transaction() {
    return transaction;
  }

  public AuditProperties audit() {
    return audit;
  }

  public ScriptProperties script() {
    return script;
  }

  public ResultEditProperties resultEdit() {
    return resultEdit;
  }

  public List<DataSourceProperties> dataSources() {
    return dataSources;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof DbConsoleProperties)) {
      return false;
    }
    DbConsoleProperties that = (DbConsoleProperties) other;
    return Objects.equals(login, that.login)
        && Objects.equals(session, that.session)
        && Objects.equals(execution, that.execution)
        && Objects.equals(transaction, that.transaction)
        && Objects.equals(audit, that.audit)
        && Objects.equals(script, that.script)
        && Objects.equals(resultEdit, that.resultEdit)
        && Objects.equals(dataSources, that.dataSources);
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        login, session, execution, transaction, audit, script, resultEdit, dataSources);
  }

  // 不提供 toString：含登录密码。

  /** 登录账号：应用配置提供的单一账号。 */
  @ConstructorBinding
  public static final class LoginProperties {

    @NotBlank private final String username;
    @NotBlank private final String password;

    public LoginProperties(String username, String password) {
      this.username = username;
      this.password = password;
    }

    public String username() {
      return username;
    }

    public String password() {
      return password;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof LoginProperties)) {
        return false;
      }
      LoginProperties that = (LoginProperties) other;
      return Objects.equals(username, that.username) && Objects.equals(password, that.password);
    }

    @Override
    public int hashCode() {
      return Objects.hash(username, password);
    }

    // 不提供 toString：含登录密码。
  }

  @ConstructorBinding
  public static final class SessionProperties {

    @NotNull private final Duration timeout;

    public SessionProperties(Duration timeout) {
      this.timeout = timeout;
    }

    public Duration timeout() {
      return timeout;
    }

    @Override
    public boolean equals(Object other) {
      return other instanceof SessionProperties
          && Objects.equals(timeout, ((SessionProperties) other).timeout);
    }

    @Override
    public int hashCode() {
      return Objects.hash(timeout);
    }

    @Override
    public String toString() {
      return "SessionProperties[timeout=" + timeout + "]";
    }
  }

  @ConstructorBinding
  public static final class ExecutionProperties {

    @NotNull private final Duration timeout;
    @Positive private final int maxSqlLength;
    @Positive private final int maxConcurrency;
    @Positive private final int defaultPageSize;
    @Positive private final int maxPageSize;
    @Positive private final long maxCellBytes;
    @Positive private final long maxResultBytes;

    public ExecutionProperties(
        Duration timeout,
        int maxSqlLength,
        int maxConcurrency,
        int defaultPageSize,
        int maxPageSize,
        long maxCellBytes,
        long maxResultBytes) {
      this.timeout = timeout;
      this.maxSqlLength = maxSqlLength;
      this.maxConcurrency = maxConcurrency;
      this.defaultPageSize = defaultPageSize;
      this.maxPageSize = maxPageSize;
      this.maxCellBytes = maxCellBytes;
      this.maxResultBytes = maxResultBytes;
      if (defaultPageSize > maxPageSize) {
        throw new IllegalArgumentException("default-page-size must not exceed max-page-size");
      }
    }

    public Duration timeout() {
      return timeout;
    }

    public int maxSqlLength() {
      return maxSqlLength;
    }

    public int maxConcurrency() {
      return maxConcurrency;
    }

    public int defaultPageSize() {
      return defaultPageSize;
    }

    public int maxPageSize() {
      return maxPageSize;
    }

    public long maxCellBytes() {
      return maxCellBytes;
    }

    public long maxResultBytes() {
      return maxResultBytes;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof ExecutionProperties)) {
        return false;
      }
      ExecutionProperties that = (ExecutionProperties) other;
      return Objects.equals(timeout, that.timeout)
          && maxSqlLength == that.maxSqlLength
          && maxConcurrency == that.maxConcurrency
          && defaultPageSize == that.defaultPageSize
          && maxPageSize == that.maxPageSize
          && maxCellBytes == that.maxCellBytes
          && maxResultBytes == that.maxResultBytes;
    }

    @Override
    public int hashCode() {
      return Objects.hash(
          timeout,
          maxSqlLength,
          maxConcurrency,
          defaultPageSize,
          maxPageSize,
          maxCellBytes,
          maxResultBytes);
    }

    @Override
    public String toString() {
      return "ExecutionProperties[timeout="
          + timeout
          + ", maxSqlLength="
          + maxSqlLength
          + ", maxConcurrency="
          + maxConcurrency
          + ", defaultPageSize="
          + defaultPageSize
          + ", maxPageSize="
          + maxPageSize
          + ", maxCellBytes="
          + maxCellBytes
          + ", maxResultBytes="
          + maxResultBytes
          + "]";
    }
  }

  @ConstructorBinding
  public static final class TransactionProperties {

    @NotNull private final Duration idleTimeout;

    public TransactionProperties(Duration idleTimeout) {
      this.idleTimeout = idleTimeout;
    }

    public Duration idleTimeout() {
      return idleTimeout;
    }

    @Override
    public boolean equals(Object other) {
      return other instanceof TransactionProperties
          && Objects.equals(idleTimeout, ((TransactionProperties) other).idleTimeout);
    }

    @Override
    public int hashCode() {
      return Objects.hash(idleTimeout);
    }

    @Override
    public String toString() {
      return "TransactionProperties[idleTimeout=" + idleTimeout + "]";
    }
  }

  /** 脚本上传限制（F-13）：文件大小与语句数上限；配置缺省时取默认值。 */
  @ConstructorBinding
  public static final class ScriptProperties {

    private static final long DEFAULT_MAX_FILE_BYTES = 5_242_880L;
    private static final int DEFAULT_MAX_STATEMENTS = 1_000;

    @Positive private final long maxFileBytes;
    @Positive private final int maxStatements;

    public ScriptProperties(long maxFileBytes, int maxStatements) {
      this.maxFileBytes = maxFileBytes;
      this.maxStatements = maxStatements;
    }

    public static ScriptProperties defaults() {
      return new ScriptProperties(DEFAULT_MAX_FILE_BYTES, DEFAULT_MAX_STATEMENTS);
    }

    public long maxFileBytes() {
      return maxFileBytes;
    }

    public int maxStatements() {
      return maxStatements;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof ScriptProperties)) {
        return false;
      }
      ScriptProperties that = (ScriptProperties) other;
      return maxFileBytes == that.maxFileBytes && maxStatements == that.maxStatements;
    }

    @Override
    public int hashCode() {
      return Objects.hash(maxFileBytes, maxStatements);
    }

    @Override
    public String toString() {
      return "ScriptProperties[maxFileBytes="
          + maxFileBytes
          + ", maxStatements="
          + maxStatements
          + "]";
    }
  }

  /** 结果编辑保存限制（F-17）：单次保存变更数上限；配置缺省时取默认值。 */
  @ConstructorBinding
  public static final class ResultEditProperties {

    private static final int DEFAULT_MAX_CHANGES_PER_SAVE = 200;

    @Positive private final int maxChangesPerSave;

    public ResultEditProperties(int maxChangesPerSave) {
      this.maxChangesPerSave = maxChangesPerSave;
    }

    public static ResultEditProperties defaults() {
      return new ResultEditProperties(DEFAULT_MAX_CHANGES_PER_SAVE);
    }

    public int maxChangesPerSave() {
      return maxChangesPerSave;
    }

    @Override
    public boolean equals(Object other) {
      return other instanceof ResultEditProperties
          && maxChangesPerSave == ((ResultEditProperties) other).maxChangesPerSave;
    }

    @Override
    public int hashCode() {
      return Objects.hash(maxChangesPerSave);
    }

    @Override
    public String toString() {
      return "ResultEditProperties[maxChangesPerSave=" + maxChangesPerSave + "]";
    }
  }

  /** 零或负保留期会在写入当天即删当日审计文件，构造期直接拒绝。 */
  @ConstructorBinding
  public static final class AuditProperties {

    @NotBlank private final String directory;
    @NotNull private final Duration retention;

    public AuditProperties(String directory, Duration retention) {
      this.directory = directory;
      this.retention = retention;
      if (retention == null || retention.compareTo(Duration.ZERO) <= 0) {
        throw new IllegalArgumentException("audit retention must be positive");
      }
    }

    public String directory() {
      return directory;
    }

    public Duration retention() {
      return retention;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof AuditProperties)) {
        return false;
      }
      AuditProperties that = (AuditProperties) other;
      return Objects.equals(directory, that.directory) && Objects.equals(retention, that.retention);
    }

    @Override
    public int hashCode() {
      return Objects.hash(directory, retention);
    }

    @Override
    public String toString() {
      return "AuditProperties[directory=" + directory + ", retention=" + retention + "]";
    }
  }

  @ConstructorBinding
  public static final class DataSourceProperties {

    @NotBlank private final String id;
    @NotBlank private final String displayName;
    @NotNull private final DataSourceEnvironment environment;
    @NotNull private final DatabaseType databaseType;
    @NotNull private final CompatibilityMode compatibilityMode;
    @NotBlank private final String jdbcUrl;
    @NotBlank private final String username;
    @NotBlank private final String credentialRef;

    public DataSourceProperties(
        String id,
        String displayName,
        DataSourceEnvironment environment,
        DatabaseType databaseType,
        CompatibilityMode compatibilityMode,
        String jdbcUrl,
        String username,
        String credentialRef) {
      this.id = id;
      this.displayName = displayName;
      this.environment = environment;
      this.databaseType = databaseType;
      this.compatibilityMode = compatibilityMode;
      this.jdbcUrl = jdbcUrl;
      this.username = username;
      this.credentialRef = credentialRef;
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

    public String credentialRef() {
      return credentialRef;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof DataSourceProperties)) {
        return false;
      }
      DataSourceProperties that = (DataSourceProperties) other;
      return Objects.equals(id, that.id)
          && Objects.equals(displayName, that.displayName)
          && environment == that.environment
          && databaseType == that.databaseType
          && compatibilityMode == that.compatibilityMode
          && Objects.equals(jdbcUrl, that.jdbcUrl)
          && Objects.equals(username, that.username)
          && Objects.equals(credentialRef, that.credentialRef);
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
          credentialRef);
    }

    @Override
    public String toString() {
      return "DataSourceProperties[id="
          + id
          + ", displayName="
          + displayName
          + ", environment="
          + environment
          + ", databaseType="
          + databaseType
          + ", compatibilityMode="
          + compatibilityMode
          + ", jdbcUrl="
          + jdbcUrl
          + ", username="
          + username
          + ", credentialRef="
          + credentialRef
          + "]";
    }
  }

  public enum DataSourceEnvironment {
    DEVELOPMENT,
    TEST,
    PRODUCTION
  }

  public enum DatabaseType {
    MYSQL,
    DM8,
    ORACLE,
    SQL_SERVER,
    TIDB,
    OCEANBASE
  }

  public enum CompatibilityMode {
    NATIVE,
    MYSQL,
    ORACLE
  }
}
