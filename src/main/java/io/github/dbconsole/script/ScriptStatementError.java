package io.github.dbconsole.script;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;

/** 预校验未通过的单条语句（F-13）：序号定位原文，错误码与面向用户的原因逐条报告。 */
public final class ScriptStatementError {

  private final int index;
  private final String sql;
  private final String code;
  private final String message;

  public ScriptStatementError(int index, String sql, String code, String message) {
    this.index = index;
    this.sql = sql;
    this.code = code;
    this.message = message;
  }

  @JsonProperty("index")
  public int index() {
    return index;
  }

  @JsonProperty("sql")
  public String sql() {
    return sql;
  }

  @JsonProperty("code")
  public String code() {
    return code;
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
    if (!(other instanceof ScriptStatementError)) {
      return false;
    }
    ScriptStatementError that = (ScriptStatementError) other;
    return index == that.index
        && Objects.equals(sql, that.sql)
        && Objects.equals(code, that.code)
        && Objects.equals(message, that.message);
  }

  @Override
  public int hashCode() {
    return Objects.hash(index, sql, code, message);
  }
}
