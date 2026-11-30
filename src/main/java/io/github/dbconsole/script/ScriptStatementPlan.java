package io.github.dbconsole.script;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;

/**
 * 预校验通过的单条语句计划（F-13）：携带语句全文、类型与确认要求；
 * 需确认语句的凭据按「会话 + 数据源 + 语句文本」逐条签发，脚本内容任何改动即全部失效。
 */
public final class ScriptStatementPlan {

  private final int index;
  private final String sql;
  private final String kind;
  private final String confirmationReason;
  private final boolean implicitCommitDdl;
  private final String confirmationToken;

  public ScriptStatementPlan(
      int index,
      String sql,
      String kind,
      String confirmationReason,
      boolean implicitCommitDdl,
      String confirmationToken) {
    this.index = index;
    this.sql = sql;
    this.kind = kind;
    this.confirmationReason = confirmationReason;
    this.implicitCommitDdl = implicitCommitDdl;
    this.confirmationToken = confirmationToken;
  }

  @JsonProperty("index")
  public int index() {
    return index;
  }

  @JsonProperty("sql")
  public String sql() {
    return sql;
  }

  @JsonProperty("kind")
  public String kind() {
    return kind;
  }

  @JsonProperty("confirmationReason")
  public String confirmationReason() {
    return confirmationReason;
  }

  @JsonProperty("implicitCommitDdl")
  public boolean implicitCommitDdl() {
    return implicitCommitDdl;
  }

  @JsonProperty("confirmationToken")
  public String confirmationToken() {
    return confirmationToken;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof ScriptStatementPlan)) {
      return false;
    }
    ScriptStatementPlan that = (ScriptStatementPlan) other;
    return index == that.index
        && implicitCommitDdl == that.implicitCommitDdl
        && Objects.equals(sql, that.sql)
        && Objects.equals(kind, that.kind)
        && Objects.equals(confirmationReason, that.confirmationReason)
        && Objects.equals(confirmationToken, that.confirmationToken);
  }

  @Override
  public int hashCode() {
    return Objects.hash(index, sql, kind, confirmationReason, implicitCommitDdl, confirmationToken);
  }
}
