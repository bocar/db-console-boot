package io.github.dbconsole.dialect;

import java.util.Objects;

/** 被拒绝的输入（空白/纯注释/多语句）与面向用户的原因说明。 */
public final class RejectedSql implements SqlAnalysisResult {

  private final String message;

  public RejectedSql(String message) {
    this.message = message;
  }

  public String message() {
    return message;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof RejectedSql)) {
      return false;
    }
    RejectedSql rejected = (RejectedSql) other;
    return Objects.equals(message, rejected.message);
  }

  @Override
  public int hashCode() {
    return Objects.hash(message);
  }
}
