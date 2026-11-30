package io.github.dbconsole.web;

import javax.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 工作台首页入口：{@code /dbconsole/} 转发到前端产物，{@code /dbconsole}（无尾斜杠）先重定向
 * 到带尾斜杠的地址。
 *
 * <p>页面内的资源与接口地址均相对页面地址解析（以兼容宿主的 context-path），因此页面地址必须
 * 以 {@code /dbconsole/} 结尾。两条路径显式登记，不依赖 Spring 5.3 默认开启的尾斜杠兼容匹配，
 * 宿主关闭该选项时同样生效。
 */
@Controller
public class DbConsolePageController {

  static final String INDEX_VIEW = "forward:" + DbConsolePaths.PAGES + "/index.html";
  static final String CANONICAL_REDIRECT = "redirect:" + DbConsolePaths.PAGES + "/";

  @GetMapping({DbConsolePaths.PAGES, DbConsolePaths.PAGES + "/"})
  public String page(HttpServletRequest request) {
    return request.getRequestURI().endsWith("/") ? INDEX_VIEW : CANONICAL_REDIRECT;
  }
}
