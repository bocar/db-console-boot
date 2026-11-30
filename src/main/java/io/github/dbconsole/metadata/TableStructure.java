package io.github.dbconsole.metadata;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 表结构（wire）：列、索引与外键（F-03）。列身份语义（主键组、大小写不敏感列查找）
 * 由本结构自己回答——DM8/Oracle 系存储为大写，消费方不得各自推导（F-17 深化）。
 */
public final class TableStructure {

  private final String name;
  private final String comment;
  private final List<ColumnDefinition> columns;
  private final List<IndexDefinition> indexes;
  private final List<ForeignKeyDefinition> foreignKeys;

  public TableStructure(
      String name,
      String comment,
      List<ColumnDefinition> columns,
      List<IndexDefinition> indexes,
      List<ForeignKeyDefinition> foreignKeys) {
    this.name = name;
    this.comment = comment;
    this.columns = columns;
    this.indexes = indexes;
    this.foreignKeys = foreignKeys;
  }

  /** 主键列名组（按列定义序）。 */
  public List<String> primaryKeyNames() {
    return columns.stream()
        .filter(ColumnDefinition::primaryKey)
        .map(ColumnDefinition::name)
        .collect(Collectors.toList());
  }

  /**
   * 小写列名 → 列定义索引（大小写同名时首列优先）。列查找统一走本索引：
   * 批量场景（结果列映射、编辑计划逐变更校验）一次建索引复用，避免逐列全扫 +
   * 重复 toLowerCase（O(N×M)，F-17 挂账回补；原 findColumn 已无调用位，随批移除）。
   */
  public Map<String, ColumnDefinition> lowerCaseColumnIndex() {
    Map<String, ColumnDefinition> index = new HashMap<>();
    for (ColumnDefinition column : columns) {
      index.putIfAbsent(column.name().toLowerCase(Locale.ROOT), column);
    }
    return Collections.unmodifiableMap(index);
  }

  @JsonProperty("name")
  public String name() {
    return name;
  }

  @JsonProperty("comment")
  public String comment() {
    return comment;
  }

  @JsonProperty("columns")
  public List<ColumnDefinition> columns() {
    return columns;
  }

  @JsonProperty("indexes")
  public List<IndexDefinition> indexes() {
    return indexes;
  }

  @JsonProperty("foreignKeys")
  public List<ForeignKeyDefinition> foreignKeys() {
    return foreignKeys;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof TableStructure)) {
      return false;
    }
    TableStructure that = (TableStructure) other;
    return Objects.equals(name, that.name)
        && Objects.equals(comment, that.comment)
        && Objects.equals(columns, that.columns)
        && Objects.equals(indexes, that.indexes)
        && Objects.equals(foreignKeys, that.foreignKeys);
  }

  @Override
  public int hashCode() {
    return Objects.hash(name, comment, columns, indexes, foreignKeys);
  }

  public static final class ColumnDefinition {

    private final String name;
    private final String type;
    private final boolean nullable;
    private final String defaultValue;
    private final boolean primaryKey;
    private final String comment;
    private final boolean autoIncrement;

    public ColumnDefinition(
        String name,
        String type,
        boolean nullable,
        String defaultValue,
        boolean primaryKey,
        String comment,
        boolean autoIncrement) {
      this.name = name;
      this.type = type;
      this.nullable = nullable;
      this.defaultValue = defaultValue;
      this.primaryKey = primaryKey;
      this.comment = comment;
      this.autoIncrement = autoIncrement;
    }

    /** 对象树等不需要自增标志的既有构造位（F-17 之前的行为）。 */
    public ColumnDefinition(
        String name, String type, boolean nullable, String defaultValue,
        boolean primaryKey, String comment) {
      this(name, type, nullable, defaultValue, primaryKey, comment, false);
    }

    @JsonProperty("name")
    public String name() {
      return name;
    }

    @JsonProperty("type")
    public String type() {
      return type;
    }

    @JsonProperty("nullable")
    public boolean nullable() {
      return nullable;
    }

    @JsonProperty("defaultValue")
    public String defaultValue() {
      return defaultValue;
    }

    @JsonProperty("primaryKey")
    public boolean primaryKey() {
      return primaryKey;
    }

    @JsonProperty("comment")
    public String comment() {
      return comment;
    }

    @JsonProperty("autoIncrement")
    public boolean autoIncrement() {
      return autoIncrement;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof ColumnDefinition)) {
        return false;
      }
      ColumnDefinition that = (ColumnDefinition) other;
      return nullable == that.nullable
          && primaryKey == that.primaryKey
          && autoIncrement == that.autoIncrement
          && Objects.equals(name, that.name)
          && Objects.equals(type, that.type)
          && Objects.equals(defaultValue, that.defaultValue)
          && Objects.equals(comment, that.comment);
    }

    @Override
    public int hashCode() {
      return Objects.hash(
          name, type, nullable, defaultValue, primaryKey, comment, autoIncrement);
    }
  }

  public static final class IndexDefinition {

    private final String name;
    private final boolean unique;
    private final List<String> columns;

    public IndexDefinition(String name, boolean unique, List<String> columns) {
      this.name = name;
      this.unique = unique;
      this.columns = columns;
    }

    @JsonProperty("name")
    public String name() {
      return name;
    }

    @JsonProperty("unique")
    public boolean unique() {
      return unique;
    }

    @JsonProperty("columns")
    public List<String> columns() {
      return columns;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof IndexDefinition)) {
        return false;
      }
      IndexDefinition that = (IndexDefinition) other;
      return unique == that.unique
          && Objects.equals(name, that.name)
          && Objects.equals(columns, that.columns);
    }

    @Override
    public int hashCode() {
      return Objects.hash(name, unique, columns);
    }
  }

  public static final class ForeignKeyDefinition {

    private final String name;
    private final List<String> columns;
    private final String referencedTable;
    private final List<String> referencedColumns;

    public ForeignKeyDefinition(
        String name,
        List<String> columns,
        String referencedTable,
        List<String> referencedColumns) {
      this.name = name;
      this.columns = columns;
      this.referencedTable = referencedTable;
      this.referencedColumns = referencedColumns;
    }

    @JsonProperty("name")
    public String name() {
      return name;
    }

    @JsonProperty("columns")
    public List<String> columns() {
      return columns;
    }

    @JsonProperty("referencedTable")
    public String referencedTable() {
      return referencedTable;
    }

    @JsonProperty("referencedColumns")
    public List<String> referencedColumns() {
      return referencedColumns;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof ForeignKeyDefinition)) {
        return false;
      }
      ForeignKeyDefinition that = (ForeignKeyDefinition) other;
      return Objects.equals(name, that.name)
          && Objects.equals(columns, that.columns)
          && Objects.equals(referencedTable, that.referencedTable)
          && Objects.equals(referencedColumns, that.referencedColumns);
    }

    @Override
    public int hashCode() {
      return Objects.hash(name, columns, referencedTable, referencedColumns);
    }
  }
}
