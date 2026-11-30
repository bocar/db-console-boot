package io.github.dbconsole.dialect;

import java.util.Objects;

/** 合法单条语句的分析结果：操作类别与最外层 WHERE 有无。 */
public final class SqlStatement implements SqlAnalysisResult {

  private final StatementKind kind;
  private final boolean hasOuterWhere;

  public SqlStatement(StatementKind kind, boolean hasOuterWhere) {
    this.kind = kind;
    this.hasOuterWhere = hasOuterWhere;
  }

  public StatementKind kind() {
    return kind;
  }

  public boolean hasOuterWhere() {
    return hasOuterWhere;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof SqlStatement)) {
      return false;
    }
    SqlStatement statement = (SqlStatement) other;
    return hasOuterWhere == statement.hasOuterWhere && kind == statement.kind;
  }

  @Override
  public int hashCode() {
    return Objects.hash(kind, hasOuterWhere);
  }
}
