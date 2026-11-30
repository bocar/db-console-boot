package io.github.dbconsole.script;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.PositiveOrZero;

/**
 * 脚本运行汇总历史请求（F-13）：仅完整执行结束的运行由前端调用；文件名与全文
 * 由服务端按 scriptId 从预校验暂存取回，客户端不重复上传、也不可断言内容。
 */
public final class ScriptHistoryRequest {

  @NotBlank private final String sourceId;
  @NotBlank private final String scriptId;
  @NotNull @PositiveOrZero private final Long durationMs;

  @JsonCreator
  public ScriptHistoryRequest(
      @JsonProperty("sourceId") String sourceId,
      @JsonProperty("scriptId") String scriptId,
      @JsonProperty("durationMs") Long durationMs) {
    this.sourceId = sourceId;
    this.scriptId = scriptId;
    this.durationMs = durationMs;
  }

  @JsonProperty("sourceId")
  public String sourceId() {
    return sourceId;
  }

  @JsonProperty("scriptId")
  public String scriptId() {
    return scriptId;
  }

  @JsonProperty("durationMs")
  public Long durationMs() {
    return durationMs;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof ScriptHistoryRequest)) {
      return false;
    }
    ScriptHistoryRequest that = (ScriptHistoryRequest) other;
    return Objects.equals(sourceId, that.sourceId)
        && Objects.equals(scriptId, that.scriptId)
        && Objects.equals(durationMs, that.durationMs);
  }

  @Override
  public int hashCode() {
    return Objects.hash(sourceId, scriptId, durationMs);
  }
}
