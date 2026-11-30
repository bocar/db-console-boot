package io.github.dbconsole.auth;

import io.github.dbconsole.web.DbConsolePaths;
import java.util.Optional;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseCookie;

/**
 * 会话 Cookie 的统一构造与读取：HttpOnly、SameSite=Strict。
 *
 * <p>会话 Cookie 不设 maxAge：浏览器会话存续期间始终携带，闲置超时由服务端滑动续期兜底
 * （否则活跃用户会在固定时限点被浏览器丢弃 Cookie，尽管服务端会话仍有效）。
 *
 * <p>内嵌隔离：Cookie 路径限定为工作台路径（含宿主 context-path），宿主自己的页面与接口
 * 不会收到工作台的会话令牌。
 */
public final class SessionCookies {

  public static final String SESSION_COOKIE = "DB_CONSOLE_SESSION";

  private SessionCookies() {}

  /** 从请求中取出会话令牌；无 Cookie 或无此名字时为空。 */
  public static Optional<String> sessionToken(HttpServletRequest request) {
    Cookie[] cookies = request.getCookies();
    if (cookies == null) {
      return Optional.empty();
    }
    for (Cookie cookie : cookies) {
      if (SESSION_COOKIE.equals(cookie.getName())) {
        return Optional.of(cookie.getValue());
      }
    }
    return Optional.empty();
  }

  public static String sessionCookie(String token, HttpServletRequest request) {
    return base(token, request).build().toString();
  }

  public static String clearedCookie(HttpServletRequest request) {
    return base("", request).maxAge(0).build().toString();
  }

  private static ResponseCookie.ResponseCookieBuilder base(
      String token, HttpServletRequest request) {
    return ResponseCookie.from(SESSION_COOKIE, token)
        .httpOnly(true)
        .sameSite("Strict")
        .path(request.getContextPath() + DbConsolePaths.PAGES);
  }
}
