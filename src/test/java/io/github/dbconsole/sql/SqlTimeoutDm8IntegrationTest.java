package io.github.dbconsole.sql;

import static io.github.dbconsole.web.JsonText.jsonText;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.dbconsole.web.AuthTestSupport;
import io.github.dbconsole.web.EnvCredentialSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import javax.servlet.http.Cookie;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * DM8 实库验收（F-10）：执行超时的终态分类。
 *
 * <p>达梦驱动在执行超时时抛出的不是 {@code SQLTimeoutException}，而是 SQLState 22000、错误码 -608、
 * 中文消息「请求执行超时」的 {@code DMException}。这里用真实驱动确认它被识别为超时：查询超时明确反馈，
 * 写入超时归为执行结果未知。
 *
 * <p>达梦没有 {@code SLEEP} 类函数，递归 CTE 又受服务器参数限制，因此用两种可控方式制造「执行超过时限」：
 * 查询用带过滤条件的四表自连接（128 行表约 10 秒，远超 2 秒时限）；写入则由另一会话在未提交事务里
 * 持有行锁，使更新在服务端等待。两者都依赖验收服务器的配置：锁等待时限须长于执行时限（实测 15 秒以上），
 * 否则写入会先得到数据库侧的锁等待超时——那是确定的执行失败，不是本用例要验证的形态。
 * 需要环境变量 DB_CONSOLE_DM8_NAVIC_PASSWORD；
 * 破坏性操作仅落在 dbconsole_test_ 前缀表上（隔离纪律），结束清理。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(EnvCredentialSource.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestPropertySource(
    properties = {
      "db-console.execution.timeout=PT2S",
      "db-console.data-sources[0].id=dm8-timeout",
      "db-console.data-sources[0].display-name=达梦 NAVIC 库",
      "db-console.data-sources[0].environment=DEVELOPMENT",
      "db-console.data-sources[0].database-type=DM8",
      "db-console.data-sources[0].compatibility-mode=NATIVE",
      "db-console.data-sources[0].jdbc-url=jdbc:dm://47.98.61.214:5236?schema=NAVIC",
      "db-console.data-sources[0].username=navic",
      "db-console.data-sources[0].credential-ref=DB_CONSOLE_DM8_NAVIC_PASSWORD",
    })
class SqlTimeoutDm8IntegrationTest {

  private static final String TABLE = "dbconsole_test_timeout";
  private static final String SOURCE_ID = "dm8-timeout";
  private static final String JDBC_URL = "jdbc:dm://47.98.61.214:5236?schema=NAVIC";
  /** 自连接的行数：2^7 = 128 行，四表自连接共 2^28 种组合。 */
  private static final int SELF_JOIN_DOUBLINGS = 7;
  private static final int DROP_ATTEMPTS = 4;
  private static final long DROP_RETRY_MILLIS = 3_000L;

  @Autowired private MockMvc mockMvc;

  private Cookie session;

  private String dm8Password() {
    return System.getenv("DB_CONSOLE_DM8_NAVIC_PASSWORD");
  }

  @BeforeAll
  void requireDm8AndPrepareTable() throws Exception {
    Assumptions.assumeTrue(
        dm8Password() != null, "缺少 DB_CONSOLE_DM8_NAVIC_PASSWORD，跳过 DM8 集成验收");
    try (Connection connection = dm8Connection();
        Statement statement = connection.createStatement()) {
      statement.execute("DROP TABLE IF EXISTS " + TABLE);
      statement.execute("CREATE TABLE " + TABLE + " (id INT PRIMARY KEY, name VARCHAR(20))");
      statement.execute("INSERT INTO " + TABLE + " (id, name) VALUES (1, 'row-1')");
      for (int size = 1; size < (1 << SELF_JOIN_DOUBLINGS); size *= 2) {
        statement.execute(
            "INSERT INTO " + TABLE + " (id, name)"
                + " SELECT id + " + size + ", name FROM " + TABLE);
      }
    }
  }

  @AfterAll
  void dropTable() throws Exception {
    if (dm8Password() == null) {
      return;
    }
    SQLException lastFailure = null;
    for (int attempt = 1; attempt <= DROP_ATTEMPTS; attempt++) {
      try (Connection connection = dm8Connection();
          Statement statement = connection.createStatement()) {
        statement.execute("DROP TABLE IF EXISTS " + TABLE);
        return;
      } catch (SQLException exception) {
        // 刚超时的语句在服务端可能还占着表锁片刻：等一会儿再删，避免把临时表留在共享库
        lastFailure = exception;
        Thread.sleep(DROP_RETRY_MILLIS);
      }
    }
    throw new IllegalStateException("清理临时表失败: " + TABLE, lastFailure);
  }

  @BeforeEach
  void login() throws Exception {
    session = AuthTestSupport.loginSession(mockMvc);
  }

  @Test
  @DisplayName("查询超过执行时限：明确反馈超时（408 QUERY_TIMEOUT），而不是普通数据库错误")
  void queryTimeoutIsReportedAsQueryTimeout() throws Exception {
    String heavy =
        "SELECT COUNT(*) AS cnt FROM " + TABLE + " a, " + TABLE + " b, " + TABLE + " c, "
            + TABLE + " d WHERE MOD(a.id + b.id * 2 + c.id * 3 + d.id * 4, 7) = 0";

    mockMvc
        .perform(
            post("/dbconsole/api/sql/execute")
                .cookie(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    String.format(
                        "{\"sourceId\":\"%s\",\"sql\":%s}", SOURCE_ID, jsonText(heavy))))
        .andExpect(status().isRequestTimeout())
        .andExpect(jsonPath("$.code").value("QUERY_TIMEOUT"));
  }

  @Test
  @DisplayName("写入等待行锁超过执行时限：终态为执行结果未知（F-10），且没有落库")
  void writeTimeoutIsReportedAsUnknownOutcomeAndLeavesDataUntouched() throws Exception {
    Cookie holder = AuthTestSupport.loginSession(mockMvc);
    try {
      mockMvc
          .perform(post("/dbconsole/api/transaction/" + SOURCE_ID + "/begin").cookie(holder))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.active").value(true));
      mockMvc
          .perform(
              post("/dbconsole/api/sql/execute")
                  .cookie(holder)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      String.format(
                          "{\"sourceId\":\"%s\",\"sql\":%s}",
                          SOURCE_ID,
                          jsonText("UPDATE " + TABLE + " SET name = 'holder' WHERE id = 1"))))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.uncommitted").value(true));

      // 另一会话更新同一行：在服务端等待行锁，超过执行时限后被驱动中止
      mockMvc
          .perform(
              post("/dbconsole/api/sql/execute")
                  .cookie(session)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      String.format(
                          "{\"sourceId\":\"%s\",\"sql\":%s}",
                          SOURCE_ID,
                          jsonText("UPDATE " + TABLE + " SET name = 'blocked' WHERE id = 1"))))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.kind").value("UNKNOWN_OUTCOME"));
    } finally {
      // 尽力结束持锁事务，不做断言：这里失败不应盖住用例本身的失败。回滚非 200 只可能是事务已不存在
      // 或会话已失效，两种情况下行锁都已释放
      mockMvc
          .perform(post("/dbconsole/api/transaction/" + SOURCE_ID + "/rollback").cookie(holder))
          .andReturn();
    }

    try (Connection connection = dm8Connection();
        Statement statement = connection.createStatement();
        ResultSet rows = statement.executeQuery("SELECT name FROM " + TABLE + " WHERE id = 1")) {
      assertThat(rows.next()).isTrue();
      assertThat(rows.getString(1)).isEqualTo("row-1");
    }
  }

  private Connection dm8Connection() throws SQLException {
    return DriverManager.getConnection(JDBC_URL, "navic", dm8Password());
  }
}
