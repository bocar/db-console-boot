package io.github.dbconsole.jdbc;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import java.sql.SQLTimeoutException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ConnectionFailureKindTest {

  @ParameterizedTest
  @CsvSource({
    "28000, , AUTHENTICATION",
    ", Access denied for user 'root'@'localhost', AUTHENTICATION",
    ", 用户名或密码不正确, AUTHENTICATION",
    ", login failed for user NAVIC, AUTHENTICATION",
    ", connect timed out, TIMEOUT",
    ", Connection refused, UNAVAILABLE",
    ", Communications link failure, UNAVAILABLE",
    "08006, Connection reset, UNAVAILABLE",
    ", Broken pipe, UNAVAILABLE",
    ", Connection is closed, UNAVAILABLE",
  })
  @DisplayName("按 SQLState 与消息特征分类连接失败")
  void classifiesFailures(String sqlState, String message, ConnectionFailureKind expected) {
    SQLException exception = new SQLException(message, sqlState);

    assertThat(ConnectionFailureKind.classify(exception)).isEqualTo(expected);
  }

  @Test
  @DisplayName("SQLTimeoutException 归为超时")
  void classifiesTimeoutException() {
    assertThat(ConnectionFailureKind.classify(new SQLTimeoutException("timeout")))
        .isEqualTo(ConnectionFailureKind.TIMEOUT);
  }

  @Test
  @DisplayName("达梦驱动的执行超时归为超时：不是 SQLTimeoutException，而是 SQLState 22000、错误码 -608 的中文消息")
  void classifiesDmDriverTimeoutAsTimeout() {
    assertThat(ConnectionFailureKind.classify(new SQLException("请求执行超时", "22000", -608)))
        .isEqualTo(ConnectionFailureKind.TIMEOUT);
  }

  @Test
  @DisplayName("达梦驱动同错误码的其他错误、以及仅消息含「超时」的其他错误，都不误判为超时")
  void doesNotMistakeOtherDmErrorsForTimeout() {
    assertThat(ConnectionFailureKind.classify(new SQLException("无效的列名", "22000", -608)))
        .isEqualTo(ConnectionFailureKind.UNKNOWN);
    assertThat(ConnectionFailureKind.classify(new SQLException("锁等待超时", "22000", -6407)))
        .isEqualTo(ConnectionFailureKind.UNKNOWN);
  }

  @Test
  @DisplayName("驱动的超时异常形态：SQLTimeoutException 与达梦驱动的超时，不含数据库侧的锁等待超时")
  void recognisesDriverTimeoutShapes() {
    assertThat(ConnectionFailureKind.isExecutionTimeout(new SQLTimeoutException("timeout")))
        .isTrue();
    assertThat(
            ConnectionFailureKind.isExecutionTimeout(new SQLException("请求执行超时", "22000", -608)))
        .isTrue();

    assertThat(
            ConnectionFailureKind.isExecutionTimeout(
                new SQLException("Lock wait timeout exceeded; try restarting transaction", "HY000")))
        .isFalse();
    assertThat(
            ConnectionFailureKind.isExecutionTimeout(new SQLException("无效的列名", "22000", -608)))
        .isFalse();
  }

  @Test
  @DisplayName("空消息不会崩溃并归为不可达")
  void classifiesNullMessageSafely() {
    assertThat(ConnectionFailureKind.classify(new SQLException((String) null)))
        .isEqualTo(ConnectionFailureKind.UNAVAILABLE);
  }
}
