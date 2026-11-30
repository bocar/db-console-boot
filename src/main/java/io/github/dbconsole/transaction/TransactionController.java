package io.github.dbconsole.transaction;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.dbconsole.jdbc.DataSourceRegistry;
import io.github.dbconsole.web.DbConsolePaths;
import io.github.dbconsole.web.SessionAuthInterceptor;
import java.util.Objects;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 手动事务接口（F-16）：开启、提交、回滚与状态查询。 */
@RestController
@RequestMapping(DbConsolePaths.API_ROOT + "/transaction")
public class TransactionController {

  private final TransactionManager transactions;
  private final DataSourceRegistry registry;

  public TransactionController(TransactionManager transactions, DataSourceRegistry registry) {
    this.transactions = transactions;
    this.registry = registry;
  }

  /** 开启当前会话在指定数据源上的手动事务。 */
  @PostMapping("/{sourceId}/begin")
  public TransactionStatus begin(
      @RequestAttribute(SessionAuthInterceptor.SESSION_TOKEN_ATTRIBUTE) String sessionToken,
      @PathVariable String sourceId) {
    transactions.begin(sessionToken, registry.resolve(sourceId));
    return currentStatus(sessionToken);
  }

  @PostMapping("/{sourceId}/commit")
  public TransactionStatus commit(
      @RequestAttribute(SessionAuthInterceptor.SESSION_TOKEN_ATTRIBUTE) String sessionToken,
      @PathVariable String sourceId) {
    transactions.commit(sessionToken, sourceId);
    return currentStatus(sessionToken);
  }

  @PostMapping("/{sourceId}/rollback")
  public TransactionStatus rollback(
      @RequestAttribute(SessionAuthInterceptor.SESSION_TOKEN_ATTRIBUTE) String sessionToken,
      @PathVariable String sourceId) {
    transactions.rollback(sessionToken, sourceId);
    return currentStatus(sessionToken);
  }

  @GetMapping("/{sourceId}")
  public TransactionStatus status(
      @RequestAttribute(SessionAuthInterceptor.SESSION_TOKEN_ATTRIBUTE) String sessionToken,
      @PathVariable String sourceId) {
    return currentStatus(sessionToken);
  }

  private TransactionStatus currentStatus(String sessionToken) {
    return transactions.activeSource(sessionToken)
        .map(source -> new TransactionStatus(true, source))
        .orElseGet(() -> new TransactionStatus(false, null));
  }

  /** 事务状态：活动时携带绑定的数据源标识。 */
  public static final class TransactionStatus {

    private final boolean active;
    private final String sourceId;

    public TransactionStatus(boolean active, String sourceId) {
      this.active = active;
      this.sourceId = sourceId;
    }

    @JsonProperty("active")
    public boolean active() {
      return active;
    }

    @JsonProperty("sourceId")
    public String sourceId() {
      return sourceId;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof TransactionStatus)) {
        return false;
      }
      TransactionStatus that = (TransactionStatus) other;
      return active == that.active && Objects.equals(sourceId, that.sourceId);
    }

    @Override
    public int hashCode() {
      return Objects.hash(active, sourceId);
    }

    @Override
    public String toString() {
      return "TransactionStatus[active=" + active + ", sourceId=" + sourceId + "]";
    }
  }
}
