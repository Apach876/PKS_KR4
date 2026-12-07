package com.example.dataCenter.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.dataCenter.exception.ApiException;
import com.example.dataCenter.model.dto.VpsDto.ImportApplyRequest;
import com.example.dataCenter.model.dto.VpsDto.ImportMode;
import com.example.dataCenter.model.dto.VpsDto.ImportPreview;
import com.example.dataCenter.model.dto.VpsDto.ImportResult;
import com.example.dataCenter.model.dto.VpsDto.RowError;
import com.example.dataCenter.model.dto.VpsFilter;
import com.example.dataCenter.model.entity.DataCenter;
import com.example.dataCenter.model.entity.OS;
import com.example.dataCenter.model.entity.Status;
import com.example.dataCenter.model.entity.Tag;
import com.example.dataCenter.model.entity.Vps;
import com.example.dataCenter.repository.DataCenterRepository;
import com.example.dataCenter.repository.VpsRepository;
import com.example.dataCenter.repository.VpsSpecifications;
import com.example.dataCenter.util.CsvUtil;
import com.example.dataCenter.util.CurrentUser;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ImportExportService {

  private static final int MAX_ROWS = 5000;
  private static final int MAX_ERRORS_SHOWN = 100;
  private static final int MAX_EXPORT_ROWS = 50000;
  private static final List<String> REQUIRED = List.of("externalid", "name", "os", "status", "corecount", "backupenabled", "datacenter");
  private static final Pattern EXTERNAL_ID = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");

  private final VpsRepository vpsRepository;
  private final DataCenterRepository dataCenterRepository;
  private final TagService tagService;
  private final AuditService audit;
  private final ImportSessionStore store;

  @Transactional(readOnly = true)
  public byte[] export(VpsFilter filter) {
    List<Vps> items = vpsRepository.findAll(
        VpsSpecifications.from(filter),
        PageRequest.of(0, MAX_EXPORT_ROWS, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id")))).getContent();

    StringBuilder sb = new StringBuilder("\uFEFF");
    sb.append(CsvUtil.line(List.of(
        "externalId", "name", "os", "status", "coreCount", "backupEnabled", "risk", "dataCenter", "tags", "archived", "createdAt", "updatedAt")));
    for (Vps v : items) {
      sb.append(CsvUtil.line(List.of(
          v.getExternalId(),
          v.getName(),
          v.getOs().name(),
          v.getStatus().name(),
          String.valueOf(v.getCoreCount()),
          String.valueOf(v.isBackupEnabled()),
          v.getRisk().name(),
          v.getDataCenter().getName(),
          v.getTags().stream().map(Tag::getName).sorted().collect(Collectors.joining("|")),
          String.valueOf(v.isArchived()),
          v.getCreatedAt().toString(),
          v.getUpdatedAt().toString())));
    }
    audit.record("CSV_EXPORT", "VPS", null, "Экспорт CSV: " + items.size() + " записей");
    return sb.toString().getBytes(StandardCharsets.UTF_8);
  }

  @Transactional(readOnly = true)
  public ImportPreview preview(MultipartFile file, ImportMode mode) {
    if (file == null || file.isEmpty()) {
      throw ApiException.badRequest("Файл пуст");
    }
    String content;
    try {
      content = new String(file.getBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw ApiException.badRequest("Не удалось прочитать файл");
    }
    if (content.startsWith("\uFEFF")) {
      content = content.substring(1);
    }

    List<List<String>> table = CsvUtil.parse(content, CsvUtil.detectDelimiter(content));
    if (table.size() < 2) {
      throw ApiException.badRequest("В файле нет строк с данными");
    }
    if (table.size() - 1 > MAX_ROWS) {
      throw ApiException.badRequest("Слишком много строк, максимум " + MAX_ROWS);
    }

    Map<String, Integer> columns = new HashMap<>();
    List<String> header = table.get(0);
    for (int i = 0; i < header.size(); i++) {
      columns.putIfAbsent(header.get(i).trim().toLowerCase(Locale.ROOT), i);
    }
    for (String required : REQUIRED) {
      if (!columns.containsKey(required)) {
        throw ApiException.badRequest("В файле нет обязательной колонки «" + required + "»");
      }
    }

    Map<String, DataCenter> centers = dataCenterRepository.findAll().stream()
        .collect(Collectors.toMap(dc -> dc.getName().toLowerCase(Locale.ROOT), dc -> dc, (a, b) -> a));

    Set<String> codes = new HashSet<>();
    for (int i = 1; i < table.size(); i++) {
      String code = cell(table.get(i), columns, "externalid");
      if (!code.isEmpty()) {
        codes.add(code);
      }
    }
    Set<String> existing = vpsRepository.findByExternalIdIn(codes).stream().map(Vps::getExternalId).collect(Collectors.toSet());

    List<ImportRow> valid = new ArrayList<>();
    List<RowError> errors = new ArrayList<>();
    int invalid = 0;
    Set<String> seen = new HashSet<>();

    for (int i = 1; i < table.size(); i++) {
      List<String> row = table.get(i);
      int rowNumber = i + 1;
      List<String> problems = new ArrayList<>();

      String code = cell(row, columns, "externalid");
      if (!EXTERNAL_ID.matcher(code).matches()) {
        problems.add("некорректный внешний код");
      } else if (!seen.add(code)) {
        problems.add("код повторяется в файле");
      } else if (mode == ImportMode.NEW_ONLY && existing.contains(code)) {
        problems.add("сервер с таким кодом уже существует");
      }

      String name = cell(row, columns, "name");
      if (name.isEmpty() || name.length() > 120) {
        problems.add("название обязательно, до 120 символов");
      }

      OS os = parseEnum(OS.class, cell(row, columns, "os"));
      if (os == null) {
        problems.add("ОС должна быть DEBIAN, UBUNTU или WINDOWS");
      }

      Status status = parseEnum(Status.class, cell(row, columns, "status"));
      if (status == null) {
        problems.add("статус должен быть RUNNING или STOPPED");
      }

      Integer cores = parseInt(cell(row, columns, "corecount"));
      if (cores == null || cores < 1 || cores > 256) {
        problems.add("число ядер должно быть от 1 до 256");
      }

      Boolean backup = parseBool(cell(row, columns, "backupenabled"));
      if (backup == null) {
        problems.add("backupEnabled должен быть true или false");
      }

      DataCenter dc = centers.get(cell(row, columns, "datacenter").toLowerCase(Locale.ROOT));
      if (dc == null) {
        problems.add("дата-центр не найден");
      } else if (!dc.isActive()) {
        problems.add("дата-центр отключён");
      }

      List<String> tags = new ArrayList<>();
      String rawTags = cell(row, columns, "tags");
      if (!rawTags.isEmpty()) {
        try {
          for (String part : rawTags.split("[|;]")) {
            if (!part.isBlank()) {
              tags.add(TagService.normalize(part));
            }
          }
          if (tags.size() > TagService.MAX_TAGS) {
            problems.add("слишком много тегов");
          }
        } catch (ApiException e) {
          problems.add(e.getMessage());
        }
      }

      if (problems.isEmpty()) {
        valid.add(new ImportRow(code, name, os, status, cores, backup, dc.getId(), tags));
      } else {
        invalid++;
        if (errors.size() < MAX_ERRORS_SHOWN) {
          errors.add(new RowError(rowNumber, String.join("; ", problems)));
        }
      }
    }

    UUID importId = store.put(CurrentUser.require().getId(), mode, valid);
    return new ImportPreview(importId, valid.size(), invalid, errors);
  }

  @Transactional
  public ImportResult apply(ImportApplyRequest request) {
    UUID userId = CurrentUser.require().getId();
    ImportSessionStore.Session session = store.get(request.importId(), userId)
        .orElseThrow(() -> ApiException.badRequest("Результат проверки не найден или устарел. Проверьте файл заново"));
    if (session.mode() != request.mode()) {
      throw ApiException.badRequest("Режим импорта отличается от режима проверки");
    }

    Set<String> codes = session.rows().stream().map(ImportRow::externalId).collect(Collectors.toSet());
    Map<String, Vps> existing = vpsRepository.findByExternalIdIn(codes).stream()
        .collect(Collectors.toMap(Vps::getExternalId, v -> v));

    int created = 0;
    int updated = 0;
    int skipped = 0;
    for (ImportRow row : session.rows()) {
      DataCenter dc = dataCenterRepository.findById(row.dataCenterId()).filter(DataCenter::isActive).orElse(null);
      if (dc == null) {
        skipped++;
        continue;
      }
      Vps vps = existing.get(row.externalId());
      if (vps == null) {
        vps = new Vps();
        vps.setExternalId(row.externalId());
        vps.setArchived(false);
        created++;
      } else if (session.mode() == ImportMode.NEW_ONLY) {
        skipped++;
        continue;
      } else {
        updated++;
        vps.touch();
      }
      vps.setName(row.name());
      vps.setOs(row.os());
      vps.setStatus(row.status());
      vps.setCoreCount(row.coreCount());
      vps.setBackupEnabled(row.backupEnabled());
      vps.setDataCenter(dc);
      vps.getTags().clear();
      vps.getTags().addAll(tagService.resolve(row.tags()));
      vpsRepository.save(vps);
    }
    vpsRepository.flush();
    store.remove(session.id());
    audit.record("IMPORT_APPLIED", "VPS", null,
        "Импорт CSV (" + session.mode() + "): создано " + created + ", обновлено " + updated + ", пропущено " + skipped);
    return new ImportResult(created, updated, skipped);
  }

  private static String cell(List<String> row, Map<String, Integer> columns, String name) {
    Integer index = columns.get(name);
    if (index == null || index >= row.size()) {
      return "";
    }
    return row.get(index).trim();
  }

  private static Integer parseInt(String value) {
    try {
      return Integer.valueOf(value);
    } catch (NumberFormatException e) {
      return null;
    }
  }

  private static Boolean parseBool(String value) {
    return switch (value.toLowerCase(Locale.ROOT)) {
      case "true", "1", "yes", "да" -> Boolean.TRUE;
      case "false", "0", "no", "нет" -> Boolean.FALSE;
      default -> null;
    };
  }

  private static <E extends Enum<E>> E parseEnum(Class<E> type, String value) {
    try {
      return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      return null;
    }
  }
}
