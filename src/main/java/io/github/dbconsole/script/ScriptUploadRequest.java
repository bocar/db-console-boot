package io.github.dbconsole.script;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/** 脚本上传请求（F-13）：浏览器只传数据源标识、文件名与 UTF-8 脚本文本，不含连接信息。 */
public final class ScriptUploadRequest {

  @NotBlank private final String sourceId;
  @NotBlank private final String filename;
  @NotNull private final String content;

  @JsonCreator
  public ScriptUploadRequest(
      @JsonProperty("sourceId") String sourceId,
      @JsonProperty("filename") String filename,
      @JsonProperty("content") String content) {
    this.sourceId = sourceId;
    this.filename = filename;
    this.content = content;
  }

  @JsonProperty("sourceId")
  public String sourceId() {
    return sourceId;
  }

  @JsonProperty("filename")
  public String filename() {
    return filename;
  }

  @JsonProperty("content")
  public String content() {
    return content;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof ScriptUploadRequest)) {
      return false;
    }
    ScriptUploadRequest that = (ScriptUploadRequest) other;
    return Objects.equals(sourceId, that.sourceId)
        && Objects.equals(filename, that.filename)
        && Objects.equals(content, that.content);
  }

  @Override
  public int hashCode() {
    return Objects.hash(sourceId, filename, content);
  }
}
