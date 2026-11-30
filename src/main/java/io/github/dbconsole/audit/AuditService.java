package io.github.dbconsole.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.dbconsole.config.DbConsoleProperties;
import io.github.dbconsole.util.Java8;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 审计（F-10）：执行/提交/回滚写 JSONL 按天滚动。
 * 记录操作者、数据源、时间、耗时与状态；附 SQL SHA-256 指纹前 16 位（不含明文）。
 * 绝不记录凭据、完整 SQL 或结果数据；写入失败不阻塞业务（记错误日志）。
 *
 * <p>内嵌说明：时钟取系统时钟、序列化器为工作台自持，均不取容器 Bean——宿主注册的
 * {@code Clock} 或 Jackson 定制（命名策略、包含策略等）不会改变审计文件的格式。
 */
@Service
public class AuditService {

  private static final Logger log = LoggerFactory.getLogger(AuditService.class);

  private final Path directory;
  private final Duration retention;
  private final Clock clock;
  private final ObjectMapper mapper;
  private LocalDate lastCleanupDay;

  @Autowired
  public AuditService(DbConsoleProperties properties) {
    this(properties, Clock.systemUTC(), new ObjectMapper());
  }

  public AuditService(DbConsoleProperties properties, Clock clock, ObjectMapper mapper) {
    this.directory = Paths.get(properties.audit().directory());
    this.retention = properties.audit().retention();
    this.clock = clock;
    this.mapper = mapper;
    try {
      Files.createDirectories(directory);
    } catch (IOException exception) {
      log.warn("审计目录创建失败：{}", exception.getMessage());
    }
  }

  /** 记录 SQL 执行。 */
  public void recordExecution(
      String username, String sourceId, String sql, long elapsedMs, String status) {
    write(username, sourceId, "EXECUTE", elapsedMs, status, fingerprint(sql));
  }

  /** 记录提交。 */
  public void recordCommit(String username, String sourceId, long elapsedMs, String status) {
    write(username, sourceId, "COMMIT", elapsedMs, status, null);
  }

  /** 记录回滚。 */
  public void recordRollback(String username, String sourceId, long elapsedMs, String status) {
    write(username, sourceId, "ROLLBACK", elapsedMs, status, null);
  }

  private synchronized void write(
      String username, String sourceId, String action, long elapsedMs,
      String status, String sqlFingerprint) {
    Instant now = clock.instant();
    Map<String, Object> entry = new LinkedHashMap<>();
    entry.put("timestamp", now.toString());
    entry.put("operator", username);
    entry.put("sourceId", sourceId);
    entry.put("action", action);
    entry.put("elapsedMs", elapsedMs);
    entry.put("status", status);
    if (sqlFingerprint != null) {
      entry.put("sqlFingerprint", sqlFingerprint);
    }
    try {
      String line = mapper.writeValueAsString(entry) + "\n";
      Path file = directory.resolve("audit-" + localDate(now) + ".jsonl");
      Files.write(
          file,
          line.getBytes(StandardCharsets.UTF_8),
          StandardOpenOption.CREATE,
          StandardOpenOption.APPEND);
    } catch (IOException exception) {
      log.error("审计写入失败 action={} sourceId={}: {}", action, sourceId, exception.getMessage());
    }
    maybeCleanup(now);
  }

  /** SQL SHA-256 指纹前 16 位（不含任何明文）。 */
  private static String fingerprint(String sql) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(sql.getBytes(StandardCharsets.UTF_8));
      return Java8.hex(digest).substring(0, 16);
    } catch (NoSuchAlgorithmException exception) {
      return "unavailable";
    }
  }

  /** 淘汰超过保留期的审计文件（每天首次写入时检查）。 */
  private void maybeCleanup(Instant now) {
    LocalDate today = localDate(now);
    if (today.equals(lastCleanupDay)) {
      return;
    }
    lastCleanupDay = today;
    LocalDate cutoff = localDate(now.minus(retention));
    try (Stream<Path> files = Files.list(directory)) {
      files.filter(path -> {
        String name = path.getFileName().toString();
        return name.startsWith("audit-") && name.endsWith(".jsonl");
      }).forEach(path -> cleanupFile(path, cutoff));
    } catch (IOException exception) {
      log.warn("审计清理失败：{}", exception.getMessage());
    }
  }

  /** 时钟时区下的日历日（审计文件按天滚动）。 */
  private LocalDate localDate(Instant instant) {
    return localDate(instant, clock.getZone());
  }

  private static LocalDate localDate(Instant instant, ZoneId zone) {
    return instant.atZone(zone).toLocalDate();
  }

  private void cleanupFile(Path file, LocalDate cutoff) {
    String name = file.getFileName().toString();
    String datePart = name.substring("audit-".length(), name.length() - ".jsonl".length());
    LocalDate fileDate;
    try {
      fileDate = LocalDate.parse(datePart);
    } catch (DateTimeParseException exception) {
      return;
    }
    if (!fileDate.isBefore(cutoff)) {
      return;
    }
    try {
      Files.deleteIfExists(file);
    } catch (IOException exception) {
      log.warn("审计文件删除失败 file={}: {}", name, exception.getMessage());
    }
  }
}
