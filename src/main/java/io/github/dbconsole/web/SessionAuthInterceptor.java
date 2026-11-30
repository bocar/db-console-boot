package io.github.dbconsole.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.dbconsole.auth.SessionCookies;
import io.github.dbconsole.auth.SessionService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.HandlerInterceptor;

/** 受保护接口的登录会话校验：无有效会话一律 401。 */
public final class SessionAuthInterceptor implements HandlerInterceptor {

  /** 认证通过后写入请求属性的登录账号名。 */
  public static final String USERNAME_ATTRIBUTE = "auth.username";

  /** 认证通过后写入请求属性的会话令牌（确认凭据绑定用，F-09）。 */
  public static final String SESSION_TOKEN_ATTRIBUTE = "auth.sessionToken";

  // 工作台自持的序列化器：401 响应结构不随宿主的 Jackson 定制（命名策略、包含策略等）变化
  private static final ObjectMapper ERROR_WRITER = new ObjectMapper();

  private final SessionService sessions;

  public SessionAuthInterceptor(SessionService sessions) {
    this.sessions = sessions;
  }

  @Override
  public boolean preHandle(
      HttpServletRequest request, HttpServletResponse response, Object handler)
      throws IOException {
    Optional<String> token = SessionCookies.sessionToken(request);
    Optional<String> username = sessions.authenticate(token.orElse(null));
    if (token.isPresent() && username.isPresent()) {
      request.setAttribute(USERNAME_ATTRIBUTE, username.get());
      request.setAttribute(SESSION_TOKEN_ATTRIBUTE, token.get());
      return true;
    }
    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response
        .getWriter()
        .write(
            ERROR_WRITER.writeValueAsString(
                new ApiError("UNAUTHENTICATED", "未登录或会话已失效，请重新登录")));
    return false;
  }
}
