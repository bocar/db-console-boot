package io.github.dbconsole.metadata;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.dbconsole.dialect.CommentStatementGenerator;
import io.github.dbconsole.jdbc.DataSourceRegistry;
import io.github.dbconsole.jdbc.ResolvedDataSource;
import io.github.dbconsole.web.DbConsolePaths;
import java.util.Objects;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 表列注释语句生成接口（F-07）。 */
@RestController
@RequestMapping(DbConsolePaths.API_ROOT + "/data-sources")
public class CommentStatementController {

  private final TableStructureService structures;
  private final DataSourceRegistry registry;

  public CommentStatementController(TableStructureService structures, DataSourceRegistry registry) {
    this.structures = structures;
    this.registry = registry;
  }

  public static final class CommentRequest {

    @NotBlank private final String tableName;
    @NotBlank private final String columnName;
    @NotBlank private final String comment;

    @JsonCreator
    public CommentRequest(
        @JsonProperty("tableName") String tableName,
        @JsonProperty("columnName") String columnName,
        @JsonProperty("comment") String comment) {
      this.tableName = tableName;
      this.columnName = columnName;
      this.comment = comment;
    }

    @JsonProperty("tableName")
    public String tableName() {
      return tableName;
    }

    @JsonProperty("columnName")
    public String columnName() {
      return columnName;
    }

    @JsonProperty("comment")
    public String comment() {
      return comment;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof CommentRequest)) {
        return false;
      }
      CommentRequest that = (CommentRequest) other;
      return Objects.equals(tableName, that.tableName)
          && Objects.equals(columnName, that.columnName)
          && Objects.equals(comment, that.comment);
    }

    @Override
    public int hashCode() {
      return Objects.hash(tableName, columnName, comment);
    }
  }

  public static final class CommentResponse {

    private final String sql;

    public CommentResponse(String sql) {
      this.sql = sql;
    }

    @JsonProperty("sql")
    public String sql() {
      return sql;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof CommentResponse)) {
        return false;
      }
      CommentResponse that = (CommentResponse) other;
      return Objects.equals(sql, that.sql);
    }

    @Override
    public int hashCode() {
      return Objects.hash(sql);
    }
  }

  @PostMapping("/{id}/comment-statement")
  public CommentResponse generate(
      @PathVariable String id, @Valid @RequestBody CommentRequest request) {
    ResolvedDataSource source = registry.resolve(id);
    TableStructure structure = structures.tableStructure(id, request.tableName());
    TableStructure.ColumnDefinition column =
        structure.columns().stream()
            .filter(c -> c.name().equals(request.columnName()))
            .findFirst()
            .orElseThrow(
                () -> new TableNotFoundException(
                    request.tableName() + "." + request.columnName()));
    String sql =
        CommentStatementGenerator.columnComment(
            source.databaseType(), source.compatibilityMode(),
            request.tableName(), column, request.comment());
    return new CommentResponse(sql);
  }
}
