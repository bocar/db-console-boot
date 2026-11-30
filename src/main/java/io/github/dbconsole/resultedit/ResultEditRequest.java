package io.github.dbconsole.resultedit;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 结果编辑保存请求（F-17 / GLOSSARY：暂存更改）：三类变更（删除 → 更新 → 新增 的执行序）
 * 与按语句序的确认凭据。值类型为 null（SQL NULL）、字符串、数字或布尔；空串语义不传输（Q11）。
 */
public final class ResultEditRequest {

  @NotBlank private final String sourceId;
  @NotNull private final List<String> tableParts;
  @NotNull private final List<DeleteChange> deletes;
  @NotNull private final List<UpdateChange> updates;
  @NotNull private final List<InsertChange> inserts;
  private final List<String> confirmationTokens;

  /**
   * @param tableParts 来源表限定名部分（来自可编辑结果标记，去引号）
   * @param confirmationTokens 与生成语句按序对应的确认凭据（未呈现为 null）
   */
  @JsonCreator
  public ResultEditRequest(
      @JsonProperty("sourceId") String sourceId,
      @JsonProperty("tableParts") List<String> tableParts,
      @JsonProperty("deletes") List<DeleteChange> deletes,
      @JsonProperty("updates") List<UpdateChange> updates,
      @JsonProperty("inserts") List<InsertChange> inserts,
      @JsonProperty("confirmationTokens") List<String> confirmationTokens) {
    this.sourceId = sourceId;
    this.tableParts = tableParts;
    this.deletes = deletes;
    this.updates = updates;
    this.inserts = inserts;
    this.confirmationTokens = confirmationTokens;
  }

  @JsonProperty("sourceId")
  public String sourceId() {
    return sourceId;
  }

  @JsonProperty("tableParts")
  public List<String> tableParts() {
    return tableParts;
  }

  @JsonProperty("deletes")
  public List<DeleteChange> deletes() {
    return deletes;
  }

  @JsonProperty("updates")
  public List<UpdateChange> updates() {
    return updates;
  }

  @JsonProperty("inserts")
  public List<InsertChange> inserts() {
    return inserts;
  }

  @JsonProperty("confirmationTokens")
  public List<String> confirmationTokens() {
    return confirmationTokens;
  }

  /** 第 statementIndex 条语句的呈现凭据；未提供为 null。 */
  public String tokenAt(int statementIndex) {
    if (confirmationTokens == null || statementIndex < 0
        || statementIndex >= confirmationTokens.size()) {
      return null;
    }
    return confirmationTokens.get(statementIndex);
  }

  /** 变更总数（上限判定用）。 */
  public int changeCount() {
    return deletes.size() + updates.size() + inserts.size();
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof ResultEditRequest)) {
      return false;
    }
    ResultEditRequest that = (ResultEditRequest) other;
    return Objects.equals(sourceId, that.sourceId)
        && Objects.equals(tableParts, that.tableParts)
        && Objects.equals(deletes, that.deletes)
        && Objects.equals(updates, that.updates)
        && Objects.equals(inserts, that.inserts)
        && Objects.equals(confirmationTokens, that.confirmationTokens);
  }

  @Override
  public int hashCode() {
    return Objects.hash(sourceId, tableParts, deletes, updates, inserts, confirmationTokens);
  }

  /** 删除：key 必须恰好覆盖全部主键列。 */
  public static final class DeleteChange {

    @NotNull private final Map<String, Object> key;

    @JsonCreator
    public DeleteChange(@JsonProperty("key") Map<String, Object> key) {
      this.key = key;
    }

    @JsonProperty("key")
    public Map<String, Object> key() {
      return key;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof DeleteChange)) {
        return false;
      }
      DeleteChange that = (DeleteChange) other;
      return Objects.equals(key, that.key);
    }

    @Override
    public int hashCode() {
      return Objects.hash(key);
    }
  }

  /** 修改：仅变更列；key 必须恰好覆盖全部主键列。 */
  public static final class UpdateChange {

    @NotNull private final Map<String, Object> key;
    @NotNull private final Map<String, Object> set;

    @JsonCreator
    public UpdateChange(
        @JsonProperty("key") Map<String, Object> key,
        @JsonProperty("set") Map<String, Object> set) {
      this.key = key;
      this.set = set;
    }

    @JsonProperty("key")
    public Map<String, Object> key() {
      return key;
    }

    @JsonProperty("set")
    public Map<String, Object> set() {
      return set;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof UpdateChange)) {
        return false;
      }
      UpdateChange that = (UpdateChange) other;
      return Objects.equals(key, that.key) && Objects.equals(set, that.set);
    }

    @Override
    public int hashCode() {
      return Objects.hash(key, set);
    }
  }

  /** 新增：只携带提供值的列，其余走库端默认。 */
  public static final class InsertChange {

    @NotNull private final Map<String, Object> values;

    @JsonCreator
    public InsertChange(@JsonProperty("values") Map<String, Object> values) {
      this.values = values;
    }

    @JsonProperty("values")
    public Map<String, Object> values() {
      return values;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof InsertChange)) {
        return false;
      }
      InsertChange that = (InsertChange) other;
      return Objects.equals(values, that.values);
    }

    @Override
    public int hashCode() {
      return Objects.hash(values);
    }
  }
}
