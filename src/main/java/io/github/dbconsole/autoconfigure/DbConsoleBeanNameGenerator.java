package io.github.dbconsole.autoconfigure;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.context.annotation.AnnotationBeanNameGenerator;

/**
 * 工作台组件的 Bean 命名：在默认名前加 {@code dbConsole} 前缀（如
 * {@code dbConsoleSessionService}）。工作台与宿主同处一个容器，默认的短名（如
 * {@code sessionService}、{@code auditService}）很容易与宿主自己的 Bean 重名。
 */
public final class DbConsoleBeanNameGenerator extends AnnotationBeanNameGenerator {

  private static final String PREFIX = "dbConsole";

  @Override
  public String generateBeanName(BeanDefinition definition, BeanDefinitionRegistry registry) {
    String name = super.generateBeanName(definition, registry);
    if (name.startsWith(PREFIX)) {
      return name;
    }
    return PREFIX + Character.toUpperCase(name.charAt(0)) + name.substring(1);
  }
}
