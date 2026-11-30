package io.github.dbconsole;

import java.util.Collections;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.handler.SimpleUrlHandlerMapping;
import org.springframework.web.servlet.mvc.ParameterizableViewController;

/**
 * 独立启动入口（{@code -exec} 构件）。不扫描本包：全部装配经
 * {@code DbConsoleAutoConfiguration} 完成，与宿主内嵌时走同一条装配路径。
 */
@SpringBootConfiguration
@EnableAutoConfiguration
public class DbConsoleApplication {

  public static void main(String[] args) {
    SpringApplication.run(DbConsoleApplication.class, args);
  }

  /** 仅独立启动生效（本类不参与组件扫描，内嵌时不在宿主容器中）：根路径跳转到工作台。 */
  @Configuration
  static class StandaloneNavigation {

    @Bean
    SimpleUrlHandlerMapping dbConsoleRootRedirect() {
      ParameterizableViewController controller = new ParameterizableViewController();
      controller.setViewName("redirect:/dbconsole/");
      SimpleUrlHandlerMapping mapping = new SimpleUrlHandlerMapping();
      mapping.setUrlMap(Collections.<String, Object>singletonMap("/", controller));
      // 排在 RequestMappingHandlerMapping 与欢迎页映射之后：有更具体的处理器时让位
      mapping.setOrder(2);
      return mapping;
    }
  }
}
