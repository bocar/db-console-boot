package io.github.dbconsole.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.classreading.CachingMetadataReaderFactory;
import org.springframework.core.type.classreading.MetadataReader;
import org.springframework.core.type.classreading.MetadataReaderFactory;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;

/**
 * wire 契约的结构性保护：回移后的值类型靠显式 Jackson 注解才对 JSON 可见（`x()` 访问器不是
 * JavaBean getter）。任何到达 JSON 的类型若漏标字段，字段会被静默丢弃且编译期毫无征兆，
 * 因此逐个类型核对「字段 ⇄ 访问器 ⇄ 注解」的一一对应，而不依赖某条接口用例恰好断言到该字段。
 */
class JsonContractTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Test
  @DisplayName("每个 JSON 类型的字段都有同名访问器并标注 @JsonProperty，Jackson 实际可见的属性与之逐一对应")
  void everyFieldOfJsonTypesIsAnnotatedAndVisibleToJackson() {
    Set<Class<?>> jsonTypes = jsonTypes();
    assertThat(jsonTypes).as("main 源码中带 @JsonProperty 的类型").isNotEmpty();

    List<String> problems = new ArrayList<>();
    for (Class<?> type : jsonTypes) {
      Set<String> annotatedAccessors = new TreeSet<>();
      for (Method accessor : fieldsBackedAccessors(type)) {
        String fieldName = accessor.getName();
        JsonProperty annotation = accessor.getAnnotation(JsonProperty.class);
        if (annotation == null) {
          problems.add(type.getName() + "." + fieldName + "() 缺少 @JsonProperty");
          continue;
        }
        if (!fieldName.equals(annotation.value())) {
          problems.add(
              type.getName() + "." + fieldName + "() 的 JSON 名是 \"" + annotation.value() + "\"");
        }
        annotatedAccessors.add(fieldName);
      }
      Set<String> visible =
          MAPPER.getSerializationConfig().introspect(MAPPER.constructType(type)).findProperties()
              .stream()
              .map(BeanPropertyDefinition::getName)
              .collect(Collectors.toCollection(TreeSet::new));
      if (!visible.equals(annotatedAccessors)) {
        problems.add(
            type.getName() + " Jackson 可见属性 " + visible + " 与标注访问器 " + annotatedAccessors + " 不一致");
      }
    }

    assertThat(problems).as("wire 契约缺口").isEmpty();
  }

  @Test
  @DisplayName("每个反序列化类型的 @JsonCreator 构造器参数都标注了 JSON 名")
  void everyCreatorParameterIsNamed() {
    List<String> problems = new ArrayList<>();
    for (Class<?> type : jsonTypes()) {
      for (Constructor<?> constructor : type.getDeclaredConstructors()) {
        if (!constructor.isAnnotationPresent(JsonCreator.class)) {
          continue;
        }
        for (java.lang.reflect.Parameter parameter : constructor.getParameters()) {
          JsonProperty annotation = parameter.getAnnotation(JsonProperty.class);
          if (annotation == null || annotation.value().isEmpty()) {
            problems.add(type.getName() + " 构造器参数 " + parameter.getName() + " 缺少 @JsonProperty");
          }
        }
      }
    }

    assertThat(problems).as("构造器绑定缺口").isEmpty();
  }

  /** main 源码中至少有一个访问器标注了 {@code @JsonProperty} 的类型，即视为到达 JSON 的类型。 */
  private static Set<Class<?>> jsonTypes() {
    Set<Class<?>> types = new TreeSet<>(Comparator.comparing(Class::getName));
    PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
    MetadataReaderFactory readerFactory = new CachingMetadataReaderFactory(resolver);
    try {
      for (Resource resource : resolver.getResources("classpath*:io/github/dbconsole/**/*.class")) {
        MetadataReader reader = readerFactory.getMetadataReader(resource);
        if (reader.getAnnotationMetadata().hasAnnotatedMethods(JsonProperty.class.getName())) {
          types.add(ClassUtils.forName(reader.getClassMetadata().getClassName(), null));
        }
      }
    } catch (IOException | ClassNotFoundException exception) {
      throw new IllegalStateException("扫描工作台类型失败", exception);
    }
    return types;
  }

  /** 与某个实例字段同名、返回该字段类型的公开无参方法：即回移前 record 组件对应的访问器。 */
  private static List<Method> fieldsBackedAccessors(Class<?> type) {
    List<Method> accessors = new ArrayList<>();
    for (Field field : type.getDeclaredFields()) {
      if (Modifier.isStatic(field.getModifiers())) {
        continue;
      }
      Method accessor = ReflectionUtils.findMethod(type, field.getName());
      if (accessor == null || !Modifier.isPublic(accessor.getModifiers())) {
        continue;
      }
      if (accessor.getReturnType().isAssignableFrom(field.getType())) {
        accessors.add(accessor);
      }
    }
    return accessors;
  }
}
