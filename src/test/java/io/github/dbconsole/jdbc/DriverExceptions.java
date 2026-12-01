package io.github.dbconsole.jdbc;

import java.sql.SQLException;
import java.sql.SQLTimeoutException;
import java.util.stream.Stream;

/** 驱动报告超时的异常形态，供各层测试复用。判定逻辑自身的测试直接写字面量，不经过这里。 */
public final class DriverExceptions {

  private DriverExceptions() {}

  /** 达梦 JDBC 驱动的执行超时：SQLState 22000、错误码 -608，不是 {@code SQLTimeoutException}。 */
  public static SQLException dmDriverTimeout() {
    return new SQLException("请求执行超时", "22000", -608);
  }

  /** 驱动报告执行超时的全部形态；用作参数化测试的数据源。 */
  public static Stream<SQLException> timeouts() {
    return Stream.of(new SQLTimeoutException("timeout"), dmDriverTimeout());
  }
}
