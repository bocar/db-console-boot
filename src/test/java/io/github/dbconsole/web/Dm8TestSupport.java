package io.github.dbconsole.web;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * DM8 实库验收共用的连接信息：验收服务器的地址、账号与凭据环境变量名只写在这里。
 *
 * <p>实库验收类标注 {@code @EnabledIfEnvironmentVariable(named = PASSWORD_ENV, matches =
 * PASSWORD_PRESENT)}：没有凭据时整个类不执行，也不会为此启动 Spring 上下文。
 */
public final class Dm8TestSupport {

  /** 凭据所在的环境变量。 */
  public static final String PASSWORD_ENV = "DB_CONSOLE_DM8_NAVIC_PASSWORD";

  /** 「环境变量已设置为非空值」的匹配式。 */
  public static final String PASSWORD_PRESENT = ".+";

  public static final String JDBC_URL = "jdbc:dm://47.98.61.214:5236?schema=NAVIC";

  public static final String USERNAME = "navic";

  private Dm8TestSupport() {}

  /** 直连验收服务器的 JDBC 连接，供测试准备与核对数据；密码取自 {@link #PASSWORD_ENV}。 */
  public static Connection openConnection() throws SQLException {
    return DriverManager.getConnection(JDBC_URL, USERNAME, System.getenv(PASSWORD_ENV));
  }
}
