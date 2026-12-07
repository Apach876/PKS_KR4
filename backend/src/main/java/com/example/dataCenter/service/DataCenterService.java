package com.example.dataCenter.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.dataCenter.exception.ApiException;
import com.example.dataCenter.model.dto.RefDto.DataCenterRequest;
import com.example.dataCenter.model.dto.RefDto.DataCenterView;
import com.example.dataCenter.model.entity.DataCenter;
import com.example.dataCenter.repository.DataCenterRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DataCenterService {

  private final DataCenterRepository repository;
  private final AuditService audit;

  @Transactional(readOnly = true)
  public List<DataCenterView> list(boolean activeOnly) {
    List<DataCenter> items = activeOnly ? repository.findByActiveTrueOrderByNameAsc() : repository.findAllByOrderByNameAsc();
    return items.stream().map(DataCenterService::toView).toList();
  }

  @Transactional
  public DataCenterView create(DataCenterRequest request) {
    String name = request.name().trim();
    if (repository.findByNameIgnoreCase(name).isPresent()) {
      throw ApiException.conflict("Дата-центр «" + name + "» уже существует");
    }
    DataCenter dc = new DataCenter();
    dc.setName(name);
    dc.setLocation(request.location().trim());
    dc.setActive(request.active() == null || request.active());
    DataCenter saved = repository.saveAndFlush(dc);
    audit.record("DATACENTER_CREATED", "DATACENTER", saved.getId(), "Создан дата-центр " + name);
    return toView(saved);
  }

  @Transactional
  public DataCenterView update(UUID id, DataCenterRequest request) {
    DataCenter dc = repository.findById(id).orElseThrow(() -> ApiException.notFound("Дата-центр не найден"));
    String name = request.name().trim();
    repository.findByNameIgnoreCase(name).ifPresent(other -> {
      if (!other.getId().equals(id)) {
        throw ApiException.conflict("Дата-центр «" + name + "» уже существует");
      }
    });
    boolean wasActive = dc.isActive();
    dc.setName(name);
    dc.setLocation(request.location().trim());
    if (request.active() != null) {
      dc.setActive(request.active());
    }
    DataCenter saved = repository.saveAndFlush(dc);
    String event = wasActive != saved.isActive() ? (saved.isActive() ? "DATACENTER_ENABLED" : "DATACENTER_DISABLED") : "DATACENTER_UPDATED";
    audit.record(event, "DATACENTER", id, "Дата-центр " + name);
    return toView(saved);
  }

  private static DataCenterView toView(DataCenter dc) {
    return new DataCenterView(dc.getId(), dc.getName(), dc.getLocation(), dc.isActive());
  }
}
