package io.github.dbconsole.history;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.dbconsole.web.AuthTestSupport;
import javax.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/** SQL 历史接口（F-12）：会话内按数据源查看与清空。 */
@SpringBootTest
@AutoConfigureMockMvc
class HistoryApiTest {

  private static final String SOURCE_ID = "history-source";
  private static final String OTHER_SOURCE_ID = "other-source";

  @Autowired private MockMvc mockMvc;

  @Autowired private HistoryService history;

  private Cookie session;

  @BeforeEach
  void login() throws Exception {
    session = AuthTestSupport.loginSession(mockMvc);
  }

  @Test
  @DisplayName("清空当前数据源的历史：以 204 无内容响应（前端 request<void> 契约），随后列表为空")
  void clearRespondsNoContentAndEmptiesTheList() throws Exception {
    record(SOURCE_ID, "SELECT 1");
    record(SOURCE_ID, "SELECT 2");

    mockMvc
        .perform(get("/dbconsole/api/history/" + SOURCE_ID).cookie(session))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2));

    mockMvc
        .perform(delete("/dbconsole/api/history/" + SOURCE_ID).cookie(session))
        .andExpect(status().isNoContent())
        .andExpect(
            result ->
                assertThat(result.getResponse().getContentAsString())
                    .as("204 不携带响应体")
                    .isEmpty());

    mockMvc
        .perform(get("/dbconsole/api/history/" + SOURCE_ID).cookie(session))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  @DisplayName("清空只作用于指定数据源：其他数据源的历史保留")
  void clearIsScopedToItsDataSource() throws Exception {
    record(SOURCE_ID, "SELECT 1");
    record(OTHER_SOURCE_ID, "SELECT 2");

    mockMvc
        .perform(delete("/dbconsole/api/history/" + SOURCE_ID).cookie(session))
        .andExpect(status().isNoContent());

    mockMvc
        .perform(get("/dbconsole/api/history/" + OTHER_SOURCE_ID).cookie(session))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].sql").value("SELECT 2"));
  }

  @Test
  @DisplayName("历史只在当前登录会话内可见：其他会话看不到，也清不掉")
  void historyIsIsolatedPerLoginSession() throws Exception {
    record(SOURCE_ID, "SELECT 1");
    Cookie stranger = AuthTestSupport.loginSession(mockMvc);

    mockMvc
        .perform(delete("/dbconsole/api/history/" + SOURCE_ID).cookie(stranger))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(get("/dbconsole/api/history/" + SOURCE_ID).cookie(stranger))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));

    mockMvc
        .perform(get("/dbconsole/api/history/" + SOURCE_ID).cookie(session))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1));
  }

  @Test
  @DisplayName("未登录不能查看或清空历史")
  void historyRequiresLogin() throws Exception {
    mockMvc
        .perform(get("/dbconsole/api/history/" + SOURCE_ID))
        .andExpect(status().isUnauthorized());
    mockMvc
        .perform(delete("/dbconsole/api/history/" + SOURCE_ID))
        .andExpect(status().isUnauthorized());
  }

  /** 会话 Cookie 的值即会话令牌：直接经服务记入一条历史，免去为历史接口准备可用的数据源。 */
  private void record(String sourceId, String sql) {
    history.record(session.getValue(), sourceId, sql, 3, false);
  }
}
