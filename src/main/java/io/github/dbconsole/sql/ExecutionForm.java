package io.github.dbconsole.sql;

import io.github.dbconsole.jdbc.ResolvedDataSource;
import io.github.dbconsole.resultedit.ResultEditResponses;
import java.util.List;
import java.util.Objects;

/**
 * 执行形态（语句执行编舞深化）：一次「把语句跑到终态」的请求载体。
 * sealed 层级让每种形态只携带自己的事实——批次形态无法携带分页参数、
 * 翻页形态无法携带确认凭据（类型上不可表示）；形态本身即策略，
 * 编舞收口在 {@link ExecutionOrchestrator#run} 一处。泛型 {@code R} 声明该形态的终态响应族。
 *
 * @param <R> 该形态的终态响应族（形状不跨形态合并）
 */
public interface ExecutionForm<R extends TerminalResponse> {

  /** 工作台首次执行（F-04）：SELECT 走首页分页 + 可编辑标记 + 历史；写语句走确认门。 */
  final class WorkbenchQueryForm implements ExecutionForm<SqlResponses> {

    private final String sessionToken;
    private final String username;
    private final String sourceId;
    private final String sql;
    private final String confirmationToken;

    public WorkbenchQueryForm(
        String sessionToken,
        String username,
        String sourceId,
        String sql,
        String confirmationToken) {
      this.sessionToken = sessionToken;
      this.username = username;
      this.sourceId = sourceId;
      this.sql = sql;
      this.confirmationToken = confirmationToken;
    }

    public String sessionToken() {
      return sessionToken;
    }

    public String username() {
      return username;
    }

    public String sourceId() {
      return sourceId;
    }

    public String sql() {
      return sql;
    }

    public String confirmationToken() {
      return confirmationToken;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof WorkbenchQueryForm)) {
        return false;
      }
      WorkbenchQueryForm that = (WorkbenchQueryForm) other;
      return Objects.equals(sessionToken, that.sessionToken)
          && Objects.equals(username, that.username)
          && Objects.equals(sourceId, that.sourceId)
          && Objects.equals(sql, that.sql)
          && Objects.equals(confirmationToken, that.confirmationToken);
    }

    @Override
    public int hashCode() {
      return Objects.hash(sessionToken, username, sourceId, sql, confirmationToken);
    }
  }

  /** 脚本单语句（F-13）：恒自动提交（与手动事务互斥）、不分页、不写会话历史。 */
  final class ScriptStatementForm implements ExecutionForm<SqlResponses> {

    private final String sessionToken;
    private final String username;
    private final String sourceId;
    private final String sql;
    private final String confirmationToken;

    public ScriptStatementForm(
        String sessionToken,
        String username,
        String sourceId,
        String sql,
        String confirmationToken) {
      this.sessionToken = sessionToken;
      this.username = username;
      this.sourceId = sourceId;
      this.sql = sql;
      this.confirmationToken = confirmationToken;
    }

    public String sessionToken() {
      return sessionToken;
    }

    public String username() {
      return username;
    }

    public String sourceId() {
      return sourceId;
    }

    public String sql() {
      return sql;
    }

    public String confirmationToken() {
      return confirmationToken;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof ScriptStatementForm)) {
        return false;
      }
      ScriptStatementForm that = (ScriptStatementForm) other;
      return Objects.equals(sessionToken, that.sessionToken)
          && Objects.equals(username, that.username)
          && Objects.equals(sourceId, that.sourceId)
          && Objects.equals(sql, that.sql)
          && Objects.equals(confirmationToken, that.confirmationToken);
    }

    @Override
    public int hashCode() {
      return Objects.hash(sessionToken, username, sourceId, sql, confirmationToken);
    }
  }

  /** 翻页取数（F-11）：仅只读查询，不重复标记、不写历史、不新开连接。 */
  final class PageForm implements ExecutionForm<SqlResponses> {

    private final String sessionToken;
    private final String username;
    private final String sourceId;
    private final String sql;
    private final int page;
    private final int pageSize;

    public PageForm(
        String sessionToken,
        String username,
        String sourceId,
        String sql,
        int page,
        int pageSize) {
      this.sessionToken = sessionToken;
      this.username = username;
      this.sourceId = sourceId;
      this.sql = sql;
      this.page = page;
      this.pageSize = pageSize;
    }

    public String sessionToken() {
      return sessionToken;
    }

    public String username() {
      return username;
    }

    public String sourceId() {
      return sourceId;
    }

    public String sql() {
      return sql;
    }

    public int page() {
      return page;
    }

    public int pageSize() {
      return pageSize;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof PageForm)) {
        return false;
      }
      PageForm that = (PageForm) other;
      return page == that.page
          && pageSize == that.pageSize
          && Objects.equals(sessionToken, that.sessionToken)
          && Objects.equals(username, that.username)
          && Objects.equals(sourceId, that.sourceId)
          && Objects.equals(sql, that.sql);
    }

    @Override
    public int hashCode() {
      return Objects.hash(sessionToken, username, sourceId, sql, page, pageSize);
    }
  }

  /** 暂存更改批次（F-17）：无条件汇总确认、逐条凭据、独立短事务执行。 */
  final class EditBatchForm implements ExecutionForm<ResultEditResponses> {

    private final ResolvedDataSource source;
    private final String sessionToken;
    private final String username;
    private final List<ResultEditExecutor.PlannedStatement> planned;
    private final List<String> confirmationTokens;

    public EditBatchForm(
        ResolvedDataSource source,
        String sessionToken,
        String username,
        List<ResultEditExecutor.PlannedStatement> planned,
        List<String> confirmationTokens) {
      this.source = source;
      this.sessionToken = sessionToken;
      this.username = username;
      this.planned = planned;
      this.confirmationTokens = confirmationTokens;
    }

    public ResolvedDataSource source() {
      return source;
    }

    public String sessionToken() {
      return sessionToken;
    }

    public String username() {
      return username;
    }

    public List<ResultEditExecutor.PlannedStatement> planned() {
      return planned;
    }

    public List<String> confirmationTokens() {
      return confirmationTokens;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof EditBatchForm)) {
        return false;
      }
      EditBatchForm that = (EditBatchForm) other;
      return Objects.equals(source, that.source)
          && Objects.equals(sessionToken, that.sessionToken)
          && Objects.equals(username, that.username)
          && Objects.equals(planned, that.planned)
          && Objects.equals(confirmationTokens, that.confirmationTokens);
    }

    @Override
    public int hashCode() {
      return Objects.hash(source, sessionToken, username, planned, confirmationTokens);
    }
  }
}
