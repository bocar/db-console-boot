package io.github.dbconsole.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;

/** 登录会话信息。 */
public final class SessionInfo {

  private final String username;

  public SessionInfo(String username) {
    this.username = username;
  }

  @JsonProperty("username")
  public String username() {
    return username;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof SessionInfo
        && Objects.equals(username, ((SessionInfo) other).username);
  }

  @Override
  public int hashCode() {
    return Objects.hash(username);
  }

  @Override
  public String toString() {
    return "SessionInfo[username=" + username + "]";
  }
}
