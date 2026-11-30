package io.github.dbconsole.sql;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

/** 翻页请求：携带原只读查询与目标页，不持有跨请求游标。 */
public final class SqlPageRequest {

  @NotBlank private final String sourceId;
  @NotNull private final String sql;
  @Positive private final int page;
  @Positive private final int pageSize;

  @JsonCreator
  public SqlPageRequest(
      @JsonProperty("sourceId") String sourceId,
      @JsonProperty("sql") String sql,
      @JsonProperty("page") int page,
      @JsonProperty("pageSize") int pageSize) {
    this.sourceId = sourceId;
    this.sql = sql;
    this.page = page;
    this.pageSize = pageSize;
  }

  @JsonProperty("sourceId")
  public String sourceId() {
    return sourceId;
  }

  @JsonProperty("sql")
  public String sql() {
    return sql;
  }

  @JsonProperty("page")
  public int page() {
    return page;
  }

  @JsonProperty("pageSize")
  public int pageSize() {
    return pageSize;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof SqlPageRequest)) {
      return false;
    }
    SqlPageRequest that = (SqlPageRequest) other;
    return page == that.page
        && pageSize == that.pageSize
        && Objects.equals(sourceId, that.sourceId)
        && Objects.equals(sql, that.sql);
  }

  @Override
  public int hashCode() {
    return Objects.hash(sourceId, sql, page, pageSize);
  }
}
