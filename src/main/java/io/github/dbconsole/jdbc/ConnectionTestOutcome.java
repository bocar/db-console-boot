package io.github.dbconsole.jdbc;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;

/** 连接测试结果：面向用户的诊断，message 不含凭据与连接细节。 */
public final class ConnectionTestOutcome {

  private final boolean ok;
  private final ConnectionFailureKind kind;
  private final String message;

  public ConnectionTestOutcome(boolean ok, ConnectionFailureKind kind, String message) {
    this.ok = ok;
    this.kind = kind;
    this.message = message;
  }

  public static ConnectionTestOutcome success() {
    return new ConnectionTestOutcome(true, ConnectionFailureKind.NONE, "连接正常");
  }

  public static ConnectionTestOutcome failure(ConnectionFailureKind kind) {
    String message;
    switch (kind) {
      case AUTHENTICATION:
        message = "认证失败：数据库账号或密码不正确";
        break;
      case TIMEOUT:
        message = "连接超时：目标数据库未在时限内响应";
        break;
      case UNAVAILABLE:
        message = "无法连接到数据库服务器";
        break;
      default:
        message = "连接失败，原因未知";
        break;
    }
    return new ConnectionTestOutcome(false, kind, message);
  }

  @JsonProperty("ok")
  public boolean ok() {
    return ok;
  }

  @JsonProperty("kind")
  public ConnectionFailureKind kind() {
    return kind;
  }

  @JsonProperty("message")
  public String message() {
    return message;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof ConnectionTestOutcome)) {
      return false;
    }
    ConnectionTestOutcome that = (ConnectionTestOutcome) other;
    return ok == that.ok && kind == that.kind && Objects.equals(message, that.message);
  }

  @Override
  public int hashCode() {
    return Objects.hash(ok, kind, message);
  }

  @Override
  public String toString() {
    return "ConnectionTestOutcome[ok=" + ok + ", kind=" + kind + ", message=" + message + "]";
  }
}
