package io.github.dbconsole.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * 「不返回响应体的接口以 204 响应」的统一检查。前端对无返回值调用只接受 204，空响应体的 200 会被当成失败
 * （抛出 JSON 解析错误）；漏标一处不会在编译期暴露，只会在界面上表现为操作成功了却提示失败。
 * 约定改用声明式的 {@code @ResponseStatus} 后可以静态检查：任何不写它的 void 接口都会让这里失败。
 */
@SpringBootTest
@AutoConfigureMockMvc
class NoContentContractTest {

  private static final String CONSOLE_PACKAGE = "io.github.dbconsole.";

  @Autowired private RequestMappingHandlerMapping handlerMapping;

  @Test
  @DisplayName("工作台里所有不返回响应体的接口都声明 204 无内容")
  void everyVoidHandlerDeclaresNoContent() {
    List<String> offenders =
        handlerMapping.getHandlerMethods().values().stream()
            .filter(handler -> handler.getMethod().getReturnType() == void.class)
            .filter(handler -> handler.getBeanType().getName().startsWith(CONSOLE_PACKAGE))
            .filter(handler -> !declaresNoContent(handler))
            .map(handler -> describe(handler))
            .sorted()
            .collect(Collectors.toList());

    assertThat(offenders)
        .as("void 接口须标注 @ResponseStatus(HttpStatus.NO_CONTENT)")
        .isEmpty();
  }

  private static boolean declaresNoContent(HandlerMethod handler) {
    ResponseStatus status =
        AnnotatedElementUtils.findMergedAnnotation(handler.getMethod(), ResponseStatus.class);
    return status != null && status.value() == HttpStatus.NO_CONTENT;
  }

  private static String describe(HandlerMethod handler) {
    return handler.getBeanType().getSimpleName() + "." + handler.getMethod().getName();
  }
}
