package io.github.dbconsole.web;

/**
 * 工作台在宿主应用中占用的路径：页面挂 {@code /dbconsole/}，接口挂 {@code /dbconsole/api/}。
 *
 * <p>全部为相对路径（不含宿主的 context-path），由 Spring MVC 与 Servlet 容器自行前置。
 */
public final class DbConsolePaths {

  /** 页面根路径（不含结尾斜杠）。 */
  public static final String PAGES = "/dbconsole";

  /** 接口根路径（不含结尾斜杠）：全部控制器映射以此为前缀。 */
  public static final String API_ROOT = "/dbconsole/api";

  /** 接口路径模式（含通配）：拦截器以此限定受保护范围。 */
  public static final String API_PATTERN = "/dbconsole/api/**";

  private DbConsolePaths() {}
}
