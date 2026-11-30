package io.github.dbconsole.jdbc;

import java.sql.SQLException;
import java.sql.SQLTimeoutException;
import java.util.Locale;

/** 连接测试失败分类：区分认证失败、超时与不可达（F-02）。 */
public enum ConnectionFailureKind {
  NONE,
  AUTHENTICATION,
  TIMEOUT,
  UNAVAILABLE,
  UNKNOWN;

  /**
   * 达梦 JDBC 驱动的执行超时错误码。驱动在执行超时时不抛 {@link SQLTimeoutException}，而是抛
   * SQLState 为 22000、此错误码、消息为「请求执行超时」的 {@code DMException}。
   */
  private static final int DM_DRIVER_TIMEOUT_ERROR_CODE = -608;

  /** 达梦驱动超时消息的关键字；与错误码同时满足才认定为超时，避免同码的其他错误被误判。 */
  private static final String DM_DRIVER_TIMEOUT_MESSAGE_KEYWORD = "超时";

  /** 写入或提交超时/断连且状态无法确认（F-10「执行结果未知」）。 */
  public boolean isOutcomeUnknown() {
    return this == TIMEOUT || this == UNAVAILABLE;
  }

  /**
   * 驱动以超时异常报告的执行超时：标准 {@link SQLTimeoutException}，或达梦驱动的超时形态。
   * 数据库侧的锁等待超时（消息含 timeout）不在此列——那是确定的执行失败，不是执行时限到期。
   */
  public static boolean isExecutionTimeout(SQLException exception) {
    return exception instanceof SQLTimeoutException || isDmDriverTimeout(exception);
  }

  /** 按驱动异常特征分类；只依赖 SQLState、错误码与消息文本，不回传原始细节。 */
  public static ConnectionFailureKind classify(SQLException exception) {
    if (isExecutionTimeout(exception)) {
      return TIMEOUT;
    }
    String sqlState = exception.getSQLState();
    if (sqlState != null && sqlState.startsWith("08")) {
      return UNAVAILABLE;
    }
    if (sqlState != null && sqlState.startsWith("28")) {
      return AUTHENTICATION;
    }
    String rawMessage = exception.getMessage();
    String message =
        (rawMessage == null ? "" : rawMessage).toLowerCase(Locale.ROOT);
    if (message.contains("access denied")
        || message.contains("用户名或密码")
        || message.contains("登录失败")
        || message.contains("login failed")
        || message.contains("invalid username/password")) {
      return AUTHENTICATION;
    }
    if (message.contains("timed out") || message.contains("timeout")) {
      return TIMEOUT;
    }
    if (message.contains("connection refused")
        || message.contains("communications link failure")
        || message.contains("connection reset")
        || message.contains("broken pipe")
        || message.contains("connection is closed")) {
      return UNAVAILABLE;
    }
    return message.isEmpty() ? UNAVAILABLE : UNKNOWN;
  }

  private static boolean isDmDriverTimeout(SQLException exception) {
    String message = exception.getMessage();
    return exception.getErrorCode() == DM_DRIVER_TIMEOUT_ERROR_CODE
        && message != null
        && message.contains(DM_DRIVER_TIMEOUT_MESSAGE_KEYWORD);
  }
}
