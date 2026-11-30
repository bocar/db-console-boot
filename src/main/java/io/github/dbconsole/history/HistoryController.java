package io.github.dbconsole.history;

import io.github.dbconsole.web.DbConsolePaths;
import io.github.dbconsole.web.SessionAuthInterceptor;
import java.util.List;
import javax.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** SQL 历史接口（F-12）：会话内按数据源查看与清空。 */
@RestController
@RequestMapping(DbConsolePaths.API_ROOT + "/history")
public class HistoryController {

  private final HistoryService history;

  public HistoryController(HistoryService history) {
    this.history = history;
  }

  @GetMapping("/{sourceId}")
  public List<HistoryService.HistoryEntry> list(
      @RequestAttribute(SessionAuthInterceptor.SESSION_TOKEN_ATTRIBUTE) String sessionToken,
      @PathVariable String sourceId) {
    return history.list(sessionToken, sourceId);
  }

  /** 清空以 204 无内容响应：不返回响应体的接口须如此，前端对无返回值调用只接受 204。 */
  @DeleteMapping("/{sourceId}")
  public void clear(
      @RequestAttribute(SessionAuthInterceptor.SESSION_TOKEN_ATTRIBUTE) String sessionToken,
      @PathVariable String sourceId,
      HttpServletResponse response) {
    history.clear(sessionToken, sourceId);
    response.setStatus(HttpServletResponse.SC_NO_CONTENT);
  }
}
