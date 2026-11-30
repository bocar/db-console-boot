package io.github.dbconsole.script;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Objects;

/**
 * 脚本预校验响应（F-13）：valid=false 时 errors 逐条给出原因，整份脚本不执行且 scriptId
 * 为 null；valid=true 时 statements 按执行顺序携带类型与确认要求，scriptId 用于汇总历史
 * 端点取回文件名与全文（浏览器免二次上传）。预校验失败的语句不进入 statements。
 */
public final class ScriptAnalyzeResponse {

  private final String sourceId;
  private final String filename;
  private final String scriptId;
  private final boolean valid;
  private final List<ScriptStatementPlan> statements;
  private final List<ScriptStatementError> errors;

  public ScriptAnalyzeResponse(
      String sourceId,
      String filename,
      String scriptId,
      boolean valid,
      List<ScriptStatementPlan> statements,
      List<ScriptStatementError> errors) {
    this.sourceId = sourceId;
    this.filename = filename;
    this.scriptId = scriptId;
    this.valid = valid;
    this.statements = statements;
    this.errors = errors;
  }

  @JsonProperty("sourceId")
  public String sourceId() {
    return sourceId;
  }

  @JsonProperty("filename")
  public String filename() {
    return filename;
  }

  @JsonProperty("scriptId")
  public String scriptId() {
    return scriptId;
  }

  @JsonProperty("valid")
  public boolean valid() {
    return valid;
  }

  @JsonProperty("statements")
  public List<ScriptStatementPlan> statements() {
    return statements;
  }

  @JsonProperty("errors")
  public List<ScriptStatementError> errors() {
    return errors;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof ScriptAnalyzeResponse)) {
      return false;
    }
    ScriptAnalyzeResponse that = (ScriptAnalyzeResponse) other;
    return valid == that.valid
        && Objects.equals(sourceId, that.sourceId)
        && Objects.equals(filename, that.filename)
        && Objects.equals(scriptId, that.scriptId)
        && Objects.equals(statements, that.statements)
        && Objects.equals(errors, that.errors);
  }

  @Override
  public int hashCode() {
    return Objects.hash(sourceId, filename, scriptId, valid, statements, errors);
  }
}
