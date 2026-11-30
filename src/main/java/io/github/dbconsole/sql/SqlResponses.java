package io.github.dbconsole.sql;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Objects;

/** 执行响应的密封层次（wire 契约与前端 types.ts 对齐）。 */
public interface SqlResponses extends TerminalResponse {

  /** 审计终态（F-10）：由响应变体穷尽定义，调用方不得自行拼装状态串。 */
  @Override
  String auditStatus();

  /** 查询结果：列名 + 按列位置的行（零行保留列名），大整数与高精度小数以字符串保精度。 */
  final class QueryResult implements SqlResponses {

    private final String kind;
    private final List<QueryColumn> columns;
    private final List<List<Object>> rows;
    private final long elapsedMs;
    private final boolean truncated;
    private final Integer page;
    private final Integer pageSize;
    private final Boolean hasNextPage;
    private final Long totalRows;
    private final Integer totalPages;
    private final EditableInfo editable;

    public QueryResult(
        String kind,
        List<QueryColumn> columns,
        List<List<Object>> rows,
        long elapsedMs,
        boolean truncated,
        Integer page,
        Integer pageSize,
        Boolean hasNextPage,
        Long totalRows,
        Integer totalPages,
        EditableInfo editable) {
      this.kind = kind;
      this.columns = columns;
      this.rows = rows;
      this.elapsedMs = elapsedMs;
      this.truncated = truncated;
      this.page = page;
      this.pageSize = pageSize;
      this.hasNextPage = hasNextPage;
      this.totalRows = totalRows;
      this.totalPages = totalPages;
      this.editable = editable;
    }

    @Override
    public String auditStatus() {
      return "SUCCEEDED";
    }

    public QueryResult(
        List<QueryColumn> columns,
        List<List<Object>> rows,
        long elapsedMs,
        boolean truncated) {
      this(
          "QUERY", columns, rows, elapsedMs, truncated,
          null, null, null, null, null, null);
    }

    /** 行集合级结果（mapper 层）：仅携带分页探测标记，页身份与总数由执行层以 wither 补充。 */
    public QueryResult(
        List<QueryColumn> columns,
        List<List<Object>> rows,
        long elapsedMs,
        boolean truncated,
        boolean hasNextPage) {
      this(
          "QUERY", columns, rows, elapsedMs, truncated,
          null, null, hasNextPage, null, null, null);
    }

    /** 页身份补全（执行层）：同值副本追加页码与每页行数。 */
    public QueryResult withPaging(int page, int pageSize) {
      return new QueryResult(
          kind, columns, rows, elapsedMs, truncated, page, pageSize,
          hasNextPage, totalRows, totalPages, editable);
    }

    /** 总数补全（执行层）：同值副本追加总行数与总页数。 */
    public QueryResult withTotals(long totalRows, int totalPages) {
      return new QueryResult(
          kind, columns, rows, elapsedMs, truncated, page, pageSize,
          hasNextPage, totalRows, totalPages, editable);
    }

    /** 可编辑结果标记（F-17）返回带 editable 信息的同值副本。 */
    public QueryResult withEditable(EditableInfo editable) {
      return new QueryResult(
          kind, columns, rows, elapsedMs, truncated, page, pageSize,
          hasNextPage, totalRows, totalPages, editable);
    }

    @JsonProperty("kind")
    public String kind() {
      return kind;
    }

    @JsonProperty("columns")
    public List<QueryColumn> columns() {
      return columns;
    }

    @JsonProperty("rows")
    public List<List<Object>> rows() {
      return rows;
    }

    @JsonProperty("elapsedMs")
    public long elapsedMs() {
      return elapsedMs;
    }

    @JsonProperty("truncated")
    public boolean truncated() {
      return truncated;
    }

    @JsonProperty("page")
    public Integer page() {
      return page;
    }

    @JsonProperty("pageSize")
    public Integer pageSize() {
      return pageSize;
    }

    @JsonProperty("hasNextPage")
    public Boolean hasNextPage() {
      return hasNextPage;
    }

    @JsonProperty("totalRows")
    public Long totalRows() {
      return totalRows;
    }

    @JsonProperty("totalPages")
    public Integer totalPages() {
      return totalPages;
    }

    @JsonProperty("editable")
    public EditableInfo editable() {
      return editable;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof QueryResult)) {
        return false;
      }
      QueryResult that = (QueryResult) other;
      return elapsedMs == that.elapsedMs
          && truncated == that.truncated
          && Objects.equals(kind, that.kind)
          && Objects.equals(columns, that.columns)
          && Objects.equals(rows, that.rows)
          && Objects.equals(page, that.page)
          && Objects.equals(pageSize, that.pageSize)
          && Objects.equals(hasNextPage, that.hasNextPage)
          && Objects.equals(totalRows, that.totalRows)
          && Objects.equals(totalPages, that.totalPages)
          && Objects.equals(editable, that.editable);
    }

    @Override
    public int hashCode() {
      return Objects.hash(
          kind, columns, rows, elapsedMs, truncated, page, pageSize,
          hasNextPage, totalRows, totalPages, editable);
    }
  }

  /**
   * 可编辑结果信息（F-17 / GLOSSARY：可编辑结果）：来源表限定名部分（去引号）、
   * 主键列名组，以及与查询结果列按位置一一对应的表列定义（null = 表达式或重名列，只读）。
   * 缺失（null）表示该查询结果整体只读。
   */
  final class EditableInfo {

    private final List<String> tableParts;
    private final List<String> primaryKeys;
    private final List<EditableColumn> columns;

    public EditableInfo(
        List<String> tableParts, List<String> primaryKeys, List<EditableColumn> columns) {
      this.tableParts = tableParts;
      this.primaryKeys = primaryKeys;
      this.columns = columns;
    }

    @JsonProperty("tableParts")
    public List<String> tableParts() {
      return tableParts;
    }

    @JsonProperty("primaryKeys")
    public List<String> primaryKeys() {
      return primaryKeys;
    }

    @JsonProperty("columns")
    public List<EditableColumn> columns() {
      return columns;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof EditableInfo)) {
        return false;
      }
      EditableInfo that = (EditableInfo) other;
      return Objects.equals(tableParts, that.tableParts)
          && Objects.equals(primaryKeys, that.primaryKeys)
          && Objects.equals(columns, that.columns);
    }

    @Override
    public int hashCode() {
      return Objects.hash(tableParts, primaryKeys, columns);
    }
  }

  /** 可编辑结果中单个结果列对应的表列定义。 */
  final class EditableColumn {

    private final String name;
    private final String type;
    private final boolean nullable;
    private final String defaultValue;
    private final boolean autoIncrement;
    private final boolean primaryKey;

    public EditableColumn(
        String name,
        String type,
        boolean nullable,
        String defaultValue,
        boolean autoIncrement,
        boolean primaryKey) {
      this.name = name;
      this.type = type;
      this.nullable = nullable;
      this.defaultValue = defaultValue;
      this.autoIncrement = autoIncrement;
      this.primaryKey = primaryKey;
    }

    @JsonProperty("name")
    public String name() {
      return name;
    }

    @JsonProperty("type")
    public String type() {
      return type;
    }

    @JsonProperty("nullable")
    public boolean nullable() {
      return nullable;
    }

    @JsonProperty("defaultValue")
    public String defaultValue() {
      return defaultValue;
    }

    @JsonProperty("autoIncrement")
    public boolean autoIncrement() {
      return autoIncrement;
    }

    @JsonProperty("primaryKey")
    public boolean primaryKey() {
      return primaryKey;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof EditableColumn)) {
        return false;
      }
      EditableColumn that = (EditableColumn) other;
      return nullable == that.nullable
          && autoIncrement == that.autoIncrement
          && primaryKey == that.primaryKey
          && Objects.equals(name, that.name)
          && Objects.equals(type, that.type)
          && Objects.equals(defaultValue, that.defaultValue);
    }

    @Override
    public int hashCode() {
      return Objects.hash(name, type, nullable, defaultValue, autoIncrement, primaryKey);
    }
  }

  /** 变更结果：受影响行数（null=驱动未提供）；implicitCommitDdl 标识 DDL 语句。 */
  final class UpdateResult implements SqlResponses {

    private final String kind;
    private final Integer affectedRows;
    private final long elapsedMs;
    private final boolean uncommitted;
    private final boolean implicitCommitDdl;

    public UpdateResult(
        String kind,
        Integer affectedRows,
        long elapsedMs,
        boolean uncommitted,
        boolean implicitCommitDdl) {
      this.kind = kind;
      this.affectedRows = affectedRows;
      this.elapsedMs = elapsedMs;
      this.uncommitted = uncommitted;
      this.implicitCommitDdl = implicitCommitDdl;
    }

    @Override
    public String auditStatus() {
      return "SUCCEEDED";
    }

    public UpdateResult(
        Integer affectedRows, long elapsedMs, boolean uncommitted, boolean implicitCommitDdl) {
      this("UPDATE", affectedRows, elapsedMs, uncommitted, implicitCommitDdl);
    }

    @JsonProperty("kind")
    public String kind() {
      return kind;
    }

    @JsonProperty("affectedRows")
    public Integer affectedRows() {
      return affectedRows;
    }

    @JsonProperty("elapsedMs")
    public long elapsedMs() {
      return elapsedMs;
    }

    @JsonProperty("uncommitted")
    public boolean uncommitted() {
      return uncommitted;
    }

    @JsonProperty("implicitCommitDdl")
    public boolean implicitCommitDdl() {
      return implicitCommitDdl;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof UpdateResult)) {
        return false;
      }
      UpdateResult that = (UpdateResult) other;
      return elapsedMs == that.elapsedMs
          && uncommitted == that.uncommitted
          && implicitCommitDdl == that.implicitCommitDdl
          && Objects.equals(kind, that.kind)
          && Objects.equals(affectedRows, that.affectedRows);
    }

    @Override
    public int hashCode() {
      return Objects.hash(kind, affectedRows, elapsedMs, uncommitted, implicitCommitDdl);
    }
  }

  /** 确认要求：携带与「会话 + 数据源 + SQL」绑定的确认凭据。 */
  final class ConfirmationRequired implements SqlResponses {

    private final String kind;
    private final String reason;
    private final boolean implicitCommitDdl;
    private final String confirmationToken;

    public ConfirmationRequired(
        String kind, String reason, boolean implicitCommitDdl, String confirmationToken) {
      this.kind = kind;
      this.reason = reason;
      this.implicitCommitDdl = implicitCommitDdl;
      this.confirmationToken = confirmationToken;
    }

    @Override
    public String auditStatus() {
      return "SUCCEEDED";
    }

    public ConfirmationRequired(
        String reason, boolean implicitCommitDdl, String confirmationToken) {
      this("CONFIRMATION_REQUIRED", reason, implicitCommitDdl, confirmationToken);
    }

    @JsonProperty("kind")
    public String kind() {
      return kind;
    }

    @JsonProperty("reason")
    public String reason() {
      return reason;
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
      if (!(other instanceof ConfirmationRequired)) {
        return false;
      }
      ConfirmationRequired that = (ConfirmationRequired) other;
      return implicitCommitDdl == that.implicitCommitDdl
          && Objects.equals(kind, that.kind)
          && Objects.equals(reason, that.reason)
          && Objects.equals(confirmationToken, that.confirmationToken);
    }

    @Override
    public int hashCode() {
      return Objects.hash(kind, reason, implicitCommitDdl, confirmationToken);
    }
  }

  /** 执行结果未知（F-10）：写入或提交超时/断连且状态无法确认，不自动重试。 */
  final class UnknownOutcome implements SqlResponses {

    private final String kind;
    private final String message;

    public UnknownOutcome(String kind, String message) {
      this.kind = kind;
      this.message = message;
    }

    public UnknownOutcome(String message) {
      this("UNKNOWN_OUTCOME", message);
    }

    @Override
    public String auditStatus() {
      return "UNKNOWN";
    }

    @JsonProperty("kind")
    public String kind() {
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
      if (!(other instanceof UnknownOutcome)) {
        return false;
      }
      UnknownOutcome that = (UnknownOutcome) other;
      return Objects.equals(kind, that.kind) && Objects.equals(message, that.message);
    }

    @Override
    public int hashCode() {
      return Objects.hash(kind, message);
    }
  }

  /** 查询已取消（F-14）：本会话取消成功后的查询终态，结果不保留。 */
  final class Cancelled implements SqlResponses {

    private final String kind;
    private final long elapsedMs;

    public Cancelled(String kind, long elapsedMs) {
      this.kind = kind;
      this.elapsedMs = elapsedMs;
    }

    public Cancelled(long elapsedMs) {
      this("CANCELLED", elapsedMs);
    }

    @Override
    public String auditStatus() {
      return "CANCELLED";
    }

    @JsonProperty("kind")
    public String kind() {
      return kind;
    }

    @JsonProperty("elapsedMs")
    public long elapsedMs() {
      return elapsedMs;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof Cancelled)) {
        return false;
      }
      Cancelled that = (Cancelled) other;
      return elapsedMs == that.elapsedMs && Objects.equals(kind, that.kind);
    }

    @Override
    public int hashCode() {
      return Objects.hash(kind, elapsedMs);
    }
  }

  final class QueryColumn {

    private final String name;
    private final String type;

    public QueryColumn(String name, String type) {
      this.name = name;
      this.type = type;
    }

    @JsonProperty("name")
    public String name() {
      return name;
    }

    @JsonProperty("type")
    public String type() {
      return type;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof QueryColumn)) {
        return false;
      }
      QueryColumn that = (QueryColumn) other;
      return Objects.equals(name, that.name) && Objects.equals(type, that.type);
    }

    @Override
    public int hashCode() {
      return Objects.hash(name, type);
    }
  }
}
