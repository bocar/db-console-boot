package io.github.dbconsole.auth;

import io.github.dbconsole.web.ApiError;
import io.github.dbconsole.web.DbConsolePaths;
import io.github.dbconsole.web.SessionAuthInterceptor;
import java.util.Optional;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 登录会话的 HTTP 接口：登录、登出与会话探针。 */
@RestController
@RequestMapping(DbConsolePaths.API_ROOT + "/auth")
public class AuthController {

  private final SessionService sessions;

  public AuthController(SessionService sessions) {
    this.sessions = sessions;
  }

  @PostMapping("/login")
  public ResponseEntity<?> login(
      @Valid @RequestBody LoginRequest request,
      HttpServletRequest requestContext,
      HttpServletResponse response) {
    Optional<String> token = sessions.login(request.username(), request.password());
    if (!token.isPresent()) {
      return ResponseEntity.status(401)
          .body(new ApiError("BAD_CREDENTIALS", "用户名或密码不正确"));
    }
    response
        .addHeader(
            HttpHeaders.SET_COOKIE, SessionCookies.sessionCookie(token.get(), requestContext));
    return ResponseEntity.ok(new SessionInfo(request.username()));
  }

  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void logout(HttpServletRequest request, HttpServletResponse response) {
    SessionCookies.sessionToken(request).ifPresent(sessions::logout);
    response.addHeader(HttpHeaders.SET_COOKIE, SessionCookies.clearedCookie(request));
  }

  @GetMapping("/session")
  public SessionInfo session(
      @RequestAttribute(SessionAuthInterceptor.USERNAME_ATTRIBUTE) String username) {
    return new SessionInfo(username);
  }
}
