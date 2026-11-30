package io.github.dbconsole.sql;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/** SQL 执行请求：浏览器只传数据源标识与语句文本，确认凭据可选。空白 SQL 由分析器判定。 */
public final class SqlRequest {

  @NotBlank private final String sourceId;
  @NotNull private final String sql;
  private final String confirmationToken;

  @JsonCreator
  public SqlRequest(
      @JsonProperty("sourceId") String sourceId,
      @JsonProperty("sql") String sql,
      @JsonProperty("confirmationToken") String confirmationToken) {
    this.sourceId = sourceId;
    this.sql = sql;
    this.confirmationToken = confirmationToken;
  }

  @JsonProperty("sourceId")
  public String sourceId() {
    return sourceId;
  }

  @JsonProperty("sql")
  public String sql() {
    return sql;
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
    if (!(other instanceof SqlRequest)) {
      return false;
    }
    SqlRequest that = (SqlRequest) other;
    return Objects.equals(sourceId, that.sourceId)
        && Objects.equals(sql, that.sql)
        && Objects.equals(confirmationToken, that.confirmationToken);
  }

  @Override
  public int hashCode() {
    return Objects.hash(sourceId, sql, confirmationToken);
  }
}
