package io.github.dbconsole.auth;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;
import javax.validation.constraints.NotBlank;

/** 登录请求体。 */
public final class LoginRequest {

  @NotBlank private final String username;
  @NotBlank private final String password;

  @JsonCreator
  public LoginRequest(
      @JsonProperty("username") String username, @JsonProperty("password") String password) {
    this.username = username;
    this.password = password;
  }

  public String username() {
    return username;
  }

  public String password() {
    return password;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof LoginRequest)) {
      return false;
    }
    LoginRequest that = (LoginRequest) other;
    return Objects.equals(username, that.username) && Objects.equals(password, that.password);
  }

  @Override
  public int hashCode() {
    return Objects.hash(username, password);
  }

  // 不提供 toString：含登录密码。
}
