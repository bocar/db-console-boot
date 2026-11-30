package io.github.dbconsole.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Java 8 回移用的工厂：替代 Java 9+ 的 {@code List.of} / {@code List.copyOf} / {@code Set.of} /
 * {@code Map.of} / {@code HexFormat}。返回的集合均不可修改，迭代顺序与入参一致。
 *
 * <p>与 JDK 原版工厂的差异：不拒绝 {@code null} 元素。
 */
public final class Java8 {

  private static final char[] HEX_DIGITS = "0123456789abcdef".toCharArray();

  private Java8() {}

  /** 不可变列表（对应 {@code List.of}）。 */
  @SafeVarargs
  public static <T> List<T> list(T... items) {
    return Collections.unmodifiableList(Arrays.asList(items));
  }

  /** 既有集合的不可变副本（对应 {@code List.copyOf}）。 */
  public static <T> List<T> listCopy(Collection<? extends T> items) {
    return Collections.unmodifiableList(new ArrayList<>(items));
  }

  /** 仅含空白字符即为空（对应 {@code String.isBlank}，同样按 Unicode 空白判定）。 */
  public static boolean isBlank(String text) {
    if (text == null) {
      return true;
    }
    for (int i = 0; i < text.length(); i++) {
      if (!Character.isWhitespace(text.charAt(i))) {
        return false;
      }
    }
    return true;
  }

  /** 文本重复拼接（对应 {@code String.repeat}）。 */
  public static String repeat(String text, int count) {
    StringBuilder repeated = new StringBuilder();
    for (int i = 0; i < count; i++) {
      repeated.append(text);
    }
    return repeated.toString();
  }

  /** 不可变集合（对应 {@code Set.of}）。 */
  @SafeVarargs
  public static <T> Set<T> set(T... items) {
    return Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(items)));
  }

  /** 不可变单键映射（对应单键的 {@code Map.of}）。 */
  public static <K, V> Map<K, V> map(K key1, V value1) {
    Map<K, V> map = new LinkedHashMap<>();
    map.put(key1, value1);
    return Collections.unmodifiableMap(map);
  }

  /** 不可变双键映射（对应双键的 {@code Map.of}）。 */
  public static <K, V> Map<K, V> map(K key1, V value1, K key2, V value2) {
    Map<K, V> map = new LinkedHashMap<>();
    map.put(key1, value1);
    map.put(key2, value2);
    return Collections.unmodifiableMap(map);
  }

  /** 小写十六进制（对应 {@code HexFormat.of().formatHex}）。 */
  public static String hex(byte[] bytes) {
    char[] chars = new char[bytes.length * 2];
    for (int i = 0; i < bytes.length; i++) {
      int value = bytes[i] & 0xFF;
      chars[i * 2] = HEX_DIGITS[value >>> 4];
      chars[i * 2 + 1] = HEX_DIGITS[value & 0x0F];
    }
    return new String(chars);
  }

  /** 带分隔符的小写十六进制（对应 {@code HexFormat.of().withDelimiter(..).formatHex}）。 */
  public static String hex(byte[] bytes, String delimiter) {
    StringBuilder text = new StringBuilder();
    for (byte value : bytes) {
      if (text.length() > 0) {
        text.append(delimiter);
      }
      text.append(HEX_DIGITS[(value & 0xFF) >>> 4]);
      text.append(HEX_DIGITS[value & 0x0F]);
    }
    return text.toString();
  }
}
