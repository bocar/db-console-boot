package io.github.dbconsole.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;

/** 统一错误响应：code 供前端分派，message 面向用户且不泄漏内部细节。 */
public final class ApiError {

  private final String code;
  private final String message;

  public ApiError(String code, String message) {
    this.code = code;
    this.message = message;
  }

  @JsonProperty("code")
  public String code() {
    return code;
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
    if (!(other instanceof ApiError)) {
      return false;
    }
    ApiError that = (ApiError) other;
    return Objects.equals(code, that.code) && Objects.equals(message, that.message);
  }

  @Override
  public int hashCode() {
    return Objects.hash(code, message);
  }

  @Override
  public String toString() {
    return "ApiError[code=" + code + ", message=" + message + "]";
  }
}
