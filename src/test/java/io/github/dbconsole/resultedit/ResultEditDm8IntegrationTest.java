package io.github.dbconsole.resultedit;

import static io.github.dbconsole.web.Dm8TestSupport.JDBC_URL;
import static io.github.dbconsole.web.Dm8TestSupport.PASSWORD_ENV;
import static io.github.dbconsole.web.Dm8TestSupport.PASSWORD_PRESENT;
import static io.github.dbconsole.web.Dm8TestSupport.USERNAME;
import static io.github.dbconsole.web.JsonText.jsonText;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.dbconsole.web.AuthTestSupport;
import io.github.dbconsole.web.Dm8TestSupport;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.List;
import javax.servlet.http.Cookie;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * F-17 DM8 实库验收（PRODUCTION 数据源）：大小写不敏感标记、生产写确认回路
 * （语句预览 + 凭据 → 携凭据提交生效）。没有凭据时整个类不执行；
 * 破坏性操作仅落在 dbconsole_test_ 前缀表上（隔离纪律），结束清理。
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfEnvironmentVariable(named = PASSWORD_ENV, matches = PASSWORD_PRESENT)
@TestPropertySource(
    properties = {
      "db-console.data-sources[0].id=dm8-navic",
      "db-console.data-sources[0].display-name=达梦 NAVIC 库",
      "db-console.data-sources[0].environment=PRODUCTION",
      "db-console.data-sources[0].database-type=DM8",
      "db-console.data-sources[0].compatibility-mode=NATIVE",
      "db-console.data-sources[0].jdbc-url=" + JDBC_URL,
      "db-console.data-sources[0].username=" + USERNAME,
      "db-console.data-sources[0].credential-ref=" + PASSWORD_ENV,
    })
class ResultEditDm8IntegrationTest {

  private static final String TABLE = "dbconsole_test_f17";

  @Autowired private MockMvc mockMvc;

  private Cookie session;

  @BeforeAll
  void prepareTable() throws Exception {
    try (Connection connection = Dm8TestSupport.openConnection();
        Statement statement = connection.createStatement()) {
      statement.execute("DROP TABLE " + TABLE);
      statement.execute(
          "CREATE TABLE " + TABLE + " (id INT PRIMARY KEY, name VARCHAR(64) NOT NULL)");
      statement.execute("INSERT INTO " + TABLE + " VALUES (1, 'a')");
    } catch (SQLException dropMissing) {
      // 首次运行表不存在时 DROP 报错，忽略后重试建表
      try (Connection connection = Dm8TestSupport.openConnection();
          Statement statement = connection.createStatement()) {
        statement.execute(
            "CREATE TABLE " + TABLE + " (id INT PRIMARY KEY, name VARCHAR(64) NOT NULL)");
        statement.execute("INSERT INTO " + TABLE + " VALUES (1, 'a')");
      }
    }
  }

  @AfterAll
  void dropTable() throws Exception {
    try (Connection connection = Dm8TestSupport.openConnection();
        Statement statement = connection.createStatement()) {
      statement.execute("DROP TABLE " + TABLE);
    }
  }

  @BeforeEach
  void login() throws Exception {
    session = AuthTestSupport.loginSession(mockMvc);
  }

  @Test
  void productionSaveRequiresConfirmationThenApplies() throws Exception {
    // 未加引号的小写查询在 DM8（大写存储）上仍可标记：大小写不敏感映射
    mockMvc
        .perform(
            post("/dbconsole/api/sql/execute")
                .cookie(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    String.format(
                        "{\"sourceId\":\"dm8-navic\",\"sql\":%s}",
                        jsonText("SELECT * FROM " + TABLE))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.kind").value("QUERY"))
        .andExpect(jsonPath("$.editable").exists())
        .andExpect(jsonPath("$.editable.primaryKeys[0]").value("ID"));

    String body = updateBody();
    MvcResult confirmation =
        mockMvc
            .perform(save(body, null))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.kind").value("RESULT_EDIT_CONFIRMATION"))
            .andExpect(jsonPath("$.statements[0].reason").value("PRODUCTION_WRITE"))
            .andExpect(
                jsonPath("$.statements[0].sql")
                    .value(org.hamcrest.Matchers.containsString("\"DBCONSOLE_TEST_F17\"")))
            .andReturn();
    String token =
        JsonPath.read(confirmation.getResponse().getContentAsString(), "$.statements[0].confirmationToken");

    mockMvc
        .perform(save(body, Collections.singletonList(token)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.kind").value("RESULT_EDIT_APPLIED"));

    try (Connection connection = Dm8TestSupport.openConnection();
        Statement statement = connection.createStatement();
        ResultSet row =
            statement.executeQuery("SELECT name FROM " + TABLE + " WHERE id = 1")) {
      assertThat(row.next()).isTrue();
      assertThat(row.getString("name")).isEqualTo("a2");
    }
  }

  private String updateBody() {
    return String.format(
        "{\n"
            + "  \"sourceId\": \"dm8-navic\",\n"
            + "  \"tableParts\": [\"%s\"],\n"
            + "  \"deletes\": [],\n"
            + "  \"updates\": [\n"
            + "    {\"key\": {\"id\": 1}, \"set\": {\"name\": \"a2\"}}\n"
            + "  ],\n"
            + "  \"inserts\": []\n"
            + "}\n",
        TABLE);
  }

  private org.springframework.test.web.servlet.RequestBuilder save(
      String body, List<String> tokens) {
    String payload =
        tokens == null
            ? body
            : body.replaceFirst(
                "\\}$", ", \"confirmationTokens\": [\"" + String.join("\", \"", tokens) + "\"]}");
    return post("/dbconsole/api/sql/result-edit/save")
        .cookie(session)
        .contentType(MediaType.APPLICATION_JSON)
        .content(payload);
  }
}
