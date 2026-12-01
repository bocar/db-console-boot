package io.github.dbconsole;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * JDK 8 兼容性的静态保证。本项目声明「Java 8 及以上可运行」：自身代码按 Java 8 API 编译
 * （JDK 9+ 构建时启用 release 8），运行时依赖的字节码同样不能高于 Java 8，否则在 JDK 8 宿主上
 * 加载即抛 {@code UnsupportedClassVersionError}。在高版本 JDK 上开发时这类问题不会暴露——
 * 高版本能加载任何字节码——所以逐个 jar 检查类文件版本。
 *
 * <p>检查以 Maven 构建为准：被检查的依赖清单由 Maven 在每次构建的测试阶段之前重新生成。
 */
class RuntimeClasspathJava8CompatibilityTest {

  private static final int JAVA_8_CLASS_FILE_MAJOR_VERSION = 52;

  private static final String POM_FILE = "pom.xml";

  /** 由 maven-dependency-plugin 的 build-classpath 在 generate-test-resources 阶段生成。 */
  private static final String RUNTIME_CLASSPATH_FILE = "target/runtime-classpath.txt";

  /** 多版本 jar 里供高版本 JDK 用的副本：JDK 8 不读取这里的内容。 */
  private static final String VERSIONED_CLASSES_PREFIX = "META-INF/versions/";

  /** 模块描述符只在 JDK 9 及以上加载。 */
  private static final String MODULE_DESCRIPTOR = "module-info.class";

  @Test
  @DisplayName("运行时类路径上的依赖全部是 Java 8 字节码：在 JDK 8 的宿主上可加载")
  void runtimeDependenciesAreJava8Bytecode() throws IOException {
    Path basedir = Paths.get(System.getProperty("basedir", "."));
    Path classpathFile = basedir.resolve(RUNTIME_CLASSPATH_FILE);
    Path pom = basedir.resolve(POM_FILE);
    Assumptions.assumeTrue(
        Files.exists(classpathFile), "运行时类路径清单由 Maven 生成，IDE 内未生成时跳过");
    // 清单是上一次 Maven 构建留下的。pom.xml 之后改过依赖，清单就不再反映当前依赖，结果不可信：
    // 宁可跳过并提示，也不要对着旧清单给出「通过」
    Assumptions.assumeTrue(
        !Files.exists(pom) || !isOlder(classpathFile, pom),
        "运行时类路径清单比 pom.xml 旧：依赖可能已变化，先执行一次 Maven 构建再运行");

    List<String> locations = new ArrayList<>();
    List<String> violations = new ArrayList<>();
    for (String entry : Files.readAllLines(classpathFile, StandardCharsets.UTF_8)) {
      for (String path : entry.split(File.pathSeparator)) {
        if (path.trim().isEmpty()) {
          continue;
        }
        locations.add(path);
        collectViolations(Paths.get(path), violations);
      }
    }

    assertThat(locations).as("清单里应至少有一个运行时依赖，空清单不能算通过").isNotEmpty();
    assertThat(violations).as("类文件版本高于 Java 8 的依赖").isEmpty();
  }

  private static boolean isOlder(Path file, Path reference) throws IOException {
    FileTime modified = Files.getLastModifiedTime(file);
    return modified.compareTo(Files.getLastModifiedTime(reference)) < 0;
  }

  private static void collectViolations(Path location, List<String> violations) throws IOException {
    if (Files.isDirectory(location)) {
      // 多模块构建里，兄弟模块以编译输出目录的形式出现在类路径上
      try (Stream<Path> classes = Files.walk(location)) {
        for (Path file : (Iterable<Path>) classes::iterator) {
          String entry = location.relativize(file).toString().replace(File.separatorChar, '/');
          if (Files.isRegularFile(file) && !isSkipped(entry)) {
            try (InputStream content = Files.newInputStream(file)) {
              checkClass(location.getFileName() + "/" + entry, content, violations);
            }
          }
        }
      }
      return;
    }
    if (!Files.isRegularFile(location) || !location.toString().endsWith(".jar")) {
      return;
    }
    try (JarFile jar = new JarFile(location.toFile())) {
      Enumeration<JarEntry> entries = jar.entries();
      while (entries.hasMoreElements()) {
        JarEntry entry = entries.nextElement();
        if (isSkipped(entry.getName())) {
          continue;
        }
        try (InputStream content = jar.getInputStream(entry)) {
          checkClass(location.getFileName() + "!/" + entry.getName(), content, violations);
        }
      }
    }
  }

  /** 不参与检查的条目：非类文件，以及 JDK 8 不会加载的那部分。 */
  private static boolean isSkipped(String entryName) {
    return !entryName.endsWith(".class")
        || entryName.startsWith(VERSIONED_CLASSES_PREFIX)
        || entryName.endsWith(MODULE_DESCRIPTOR);
  }

  private static void checkClass(String name, InputStream content, List<String> violations)
      throws IOException {
    try (DataInputStream header = new DataInputStream(content)) {
      if (header.readInt() != 0xCAFEBABE) {
        return;
      }
      header.readUnsignedShort();
      int major = header.readUnsignedShort();
      if (major > JAVA_8_CLASS_FILE_MAJOR_VERSION) {
        violations.add(name + " (class file version " + major + ")");
      }
    }
  }
}
