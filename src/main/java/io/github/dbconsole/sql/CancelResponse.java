package io.github.dbconsole.sql;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;

/** 取消请求结果（F-14）：kind 区分取消成功、查询先完成与取消失败。 */
public final class CancelResponse {

  public static final String KIND_CANCELLED = "CANCELLED";
  public static final String KIND_COMPLETED = "COMPLETED";
  public static final String KIND_FAILED = "FAILED";

  private final String kind;
  private final String message;

  public CancelResponse(String kind, String message) {
    this.kind = kind;
    this.message = message;
  }

  public static CancelResponse cancelled() {
    return new CancelResponse(KIND_CANCELLED, null);
  }

  public static CancelResponse completed() {
    return new CancelResponse(KIND_COMPLETED, null);
  }

  public static CancelResponse failed(String message) {
    return new CancelResponse(KIND_FAILED, message);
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
    if (!(other instanceof CancelResponse)) {
      return false;
    }
    CancelResponse that = (CancelResponse) other;
    return Objects.equals(kind, that.kind) && Objects.equals(message, that.message);
  }

  @Override
  public int hashCode() {
    return Objects.hash(kind, message);
  }
}
