package io.github.dbconsole.resultedit;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.dbconsole.sql.TerminalResponse;
import java.util.List;
import java.util.Objects;

/** 结果编辑保存响应的密封层次（wire 契约与前端 types.ts 对齐，F-17）。 */
public interface ResultEditResponses extends TerminalResponse {

  /** 审计终态（F-10）：由响应变体穷尽定义。 */
  @Override
  String auditStatus();

  /** 全部语句已在单一短事务内提交。 */
  final class Applied implements ResultEditResponses {

    private final String kind;
    private final List<AppliedStatement> statements;
    private final long elapsedMs;

    public Applied(String kind, List<AppliedStatement> statements, long elapsedMs) {
      this.kind = kind;
      this.statements = statements;
      this.elapsedMs = elapsedMs;
    }

    public Applied(List<AppliedStatement> statements, long elapsedMs) {
      this("RESULT_EDIT_APPLIED", statements, elapsedMs);
    }

    @Override
    public String auditStatus() {
      return "SUCCEEDED";
    }

    @JsonProperty("kind")
    public String kind() {
      return kind;
    }

    @JsonProperty("statements")
    public List<AppliedStatement> statements() {
      return statements;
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
      if (!(other instanceof Applied)) {
        return false;
      }
      Applied that = (Applied) other;
      return elapsedMs == that.elapsedMs
          && Objects.equals(kind, that.kind)
          && Objects.equals(statements, that.statements);
    }

    @Override
    public int hashCode() {
      return Objects.hash(kind, statements, elapsedMs);
    }
  }

  /** 单条已应用语句：所属变更段与段内序号，受影响行数。 */
  final class AppliedStatement {

    private final int index;
    private final String section;
    private final int changeIndex;
    private final Integer affectedRows;

    public AppliedStatement(int index, String section, int changeIndex, Integer affectedRows) {
      this.index = index;
      this.section = section;
      this.changeIndex = changeIndex;
      this.affectedRows = affectedRows;
    }

    @JsonProperty("index")
    public int index() {
      return index;
    }

    @JsonProperty("section")
    public String section() {
      return section;
    }

    @JsonProperty("changeIndex")
    public int changeIndex() {
      return changeIndex;
    }

    @JsonProperty("affectedRows")
    public Integer affectedRows() {
      return affectedRows;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof AppliedStatement)) {
        return false;
      }
      AppliedStatement that = (AppliedStatement) other;
      return index == that.index
          && changeIndex == that.changeIndex
          && Objects.equals(section, that.section)
          && Objects.equals(affectedRows, that.affectedRows);
    }

    @Override
    public int hashCode() {
      return Objects.hash(index, section, changeIndex, affectedRows);
    }
  }

  /** 整体回滚：失败定位到某条变更（section=null 且 changeIndex=-1 表示批次级失败）。 */
  final class Failed implements ResultEditResponses {

    private final String kind;
    private final String section;
    private final int changeIndex;
    private final String message;
    private final long elapsedMs;

    public Failed(
        String kind, String section, int changeIndex, String message, long elapsedMs) {
      this.kind = kind;
      this.section = section;
      this.changeIndex = changeIndex;
      this.message = message;
      this.elapsedMs = elapsedMs;
    }

    public Failed(String section, int changeIndex, String message, long elapsedMs) {
      this("RESULT_EDIT_FAILED", section, changeIndex, message, elapsedMs);
    }

    @Override
    public String auditStatus() {
      return "FAILED";
    }

    @JsonProperty("kind")
    public String kind() {
      return kind;
    }

    @JsonProperty("section")
    public String section() {
      return section;
    }

    @JsonProperty("changeIndex")
    public int changeIndex() {
      return changeIndex;
    }

    @JsonProperty("message")
    public String message() {
      return message;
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
      if (!(other instanceof Failed)) {
        return false;
      }
      Failed that = (Failed) other;
      return changeIndex == that.changeIndex
          && elapsedMs == that.elapsedMs
          && Objects.equals(kind, that.kind)
          && Objects.equals(section, that.section)
          && Objects.equals(message, that.message);
    }

    @Override
    public int hashCode() {
      return Objects.hash(kind, section, changeIndex, message, elapsedMs);
    }
  }

  /** 需要执行确认（F-09）：语句与参数的完整预览，需确认项携带新签发凭据。 */
  final class ConfirmationRequired implements ResultEditResponses {

    private final String kind;
    private final List<StatementPreview> statements;

    public ConfirmationRequired(String kind, List<StatementPreview> statements) {
      this.kind = kind;
      this.statements = statements;
    }

    public ConfirmationRequired(List<StatementPreview> statements) {
      this("RESULT_EDIT_CONFIRMATION", statements);
    }

    @Override
    public String auditStatus() {
      return "SUCCEEDED";
    }

    @JsonProperty("kind")
    public String kind() {
      return kind;
    }

    @JsonProperty("statements")
    public List<StatementPreview> statements() {
      return statements;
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
      return Objects.equals(kind, that.kind) && Objects.equals(statements, that.statements);
    }

    @Override
    public int hashCode() {
      return Objects.hash(kind, statements);
    }
  }

  /** 单条语句预览：SQL（占位符）+ 按序参数；reason/token 仅需确认项携带。 */
  final class StatementPreview {

    private final int index;
    private final String section;
    private final int changeIndex;
    private final String sql;
    private final List<Object> params;
    private final String reason;
    private final String confirmationToken;

    public StatementPreview(
        int index,
        String section,
        int changeIndex,
        String sql,
        List<Object> params,
        String reason,
        String confirmationToken) {
      this.index = index;
      this.section = section;
      this.changeIndex = changeIndex;
      this.sql = sql;
      this.params = params;
      this.reason = reason;
      this.confirmationToken = confirmationToken;
    }

    @JsonProperty("index")
    public int index() {
      return index;
    }

    @JsonProperty("section")
    public String section() {
      return section;
    }

    @JsonProperty("changeIndex")
    public int changeIndex() {
      return changeIndex;
    }

    @JsonProperty("sql")
    public String sql() {
      return sql;
    }

    @JsonProperty("params")
    public List<Object> params() {
      return params;
    }

    @JsonProperty("reason")
    public String reason() {
      return reason;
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
      if (!(other instanceof StatementPreview)) {
        return false;
      }
      StatementPreview that = (StatementPreview) other;
      return index == that.index
          && changeIndex == that.changeIndex
          && Objects.equals(section, that.section)
          && Objects.equals(sql, that.sql)
          && Objects.equals(params, that.params)
          && Objects.equals(reason, that.reason)
          && Objects.equals(confirmationToken, that.confirmationToken);
    }

    @Override
    public int hashCode() {
      return Objects.hash(index, section, changeIndex, sql, params, reason, confirmationToken);
    }
  }

  /** 执行结果未知（F-10）：写入或提交超时、断连或取消，不自动重试；与单语句路径同 wire kind。 */
  final class Unknown implements ResultEditResponses {

    private final String kind;
    private final String message;

    public Unknown(String kind, String message) {
      this.kind = kind;
      this.message = message;
    }

    public Unknown(String message) {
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
      if (!(other instanceof Unknown)) {
        return false;
      }
      Unknown that = (Unknown) other;
      return Objects.equals(kind, that.kind) && Objects.equals(message, that.message);
    }

    @Override
    public int hashCode() {
      return Objects.hash(kind, message);
    }
  }
}
