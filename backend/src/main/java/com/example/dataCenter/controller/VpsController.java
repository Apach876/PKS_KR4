package com.example.dataCenter.controller;

import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.dataCenter.model.dto.PageResponse;
import com.example.dataCenter.model.dto.VpsDto.BulkRequest;
import com.example.dataCenter.model.dto.VpsDto.BulkResult;
import com.example.dataCenter.model.dto.VpsDto.ImportApplyRequest;
import com.example.dataCenter.model.dto.VpsDto.ImportMode;
import com.example.dataCenter.model.dto.VpsDto.ImportPreview;
import com.example.dataCenter.model.dto.VpsDto.ImportResult;
import com.example.dataCenter.model.dto.VpsDto.VpsRequest;
import com.example.dataCenter.model.dto.VpsDto.VpsView;
import com.example.dataCenter.model.dto.VpsFilter;
import com.example.dataCenter.model.entity.OS;
import com.example.dataCenter.model.entity.Risk;
import com.example.dataCenter.model.entity.Status;
import com.example.dataCenter.service.BulkService;
import com.example.dataCenter.service.ImportExportService;
import com.example.dataCenter.service.VpsService;
import com.example.dataCenter.util.PageParams;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/vps")
@RequiredArgsConstructor
public class VpsController {

  private static final Set<String> SORT_FIELDS =
      Set.of("externalId", "name", "os", "status", "coreCount", "risk", "createdAt", "updatedAt");

  private final VpsService vpsService;
  private final BulkService bulkService;
  private final ImportExportService importExportService;

  @GetMapping
  public PageResponse<VpsView> list(
      @RequestParam(required = false) String q,
      @RequestParam(required = false) UUID dataCenterId,
      @RequestParam(required = false) Status status,
      @RequestParam(required = false) OS os,
      @RequestParam(required = false) Risk risk,
      @RequestParam(required = false) Boolean backup,
      @RequestParam(required = false) String tag,
      @RequestParam(required = false) Boolean archived,
      @RequestParam(required = false) Integer cores,
      @RequestParam(required = false) String coresOp,
      @RequestParam(required = false) String sort,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    VpsFilter filter = new VpsFilter(q, dataCenterId, status, os, risk, backup, tag, archived, cores, coresOp);
    Pageable pageable = PageParams.of(sort, page, size, SORT_FIELDS, "createdAt", Sort.Direction.DESC);
    return vpsService.search(filter, pageable);
  }

  @GetMapping("/export")
  public ResponseEntity<byte[]> export(
      @RequestParam(required = false) String q,
      @RequestParam(required = false) UUID dataCenterId,
      @RequestParam(required = false) Status status,
      @RequestParam(required = false) OS os,
      @RequestParam(required = false) Risk risk,
      @RequestParam(required = false) Boolean backup,
      @RequestParam(required = false) String tag,
      @RequestParam(required = false) Boolean archived,
      @RequestParam(required = false) Integer cores,
      @RequestParam(required = false) String coresOp) {
    VpsFilter filter = new VpsFilter(q, dataCenterId, status, os, risk, backup, tag, archived, cores, coresOp);
    byte[] body = importExportService.export(filter);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"vps.csv\"")
        .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
        .body(body);
  }

  @GetMapping("/{id}")
  public VpsView get(@PathVariable UUID id) {
    return vpsService.get(id);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public VpsView create(@Valid @RequestBody VpsRequest request) {
    return vpsService.create(request);
  }

  @PutMapping("/{id}")
  public VpsView update(@PathVariable UUID id, @Valid @RequestBody VpsRequest request) {
    return vpsService.update(id, request);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void archive(@PathVariable UUID id) {
    vpsService.archive(id);
  }

  @PostMapping("/{id}/restore")
  public VpsView restore(@PathVariable UUID id) {
    return vpsService.restore(id);
  }

  @DeleteMapping("/{id}/permanent")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deletePermanently(@PathVariable UUID id) {
    vpsService.deletePermanently(id);
  }

  @PostMapping("/bulk")
  public BulkResult bulk(@Valid @RequestBody BulkRequest request) {
    return bulkService.execute(request);
  }

  @PostMapping(value = "/import/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ImportPreview importPreview(
      @RequestPart("file") MultipartFile file,
      @RequestParam(defaultValue = "NEW_ONLY") ImportMode mode) {
    return importExportService.preview(file, mode);
  }

  @PostMapping("/import/apply")
  public ImportResult importApply(@Valid @RequestBody ImportApplyRequest request) {
    return importExportService.apply(request);
  }
}
