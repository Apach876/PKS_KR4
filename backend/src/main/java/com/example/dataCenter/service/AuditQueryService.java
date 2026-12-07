package com.example.dataCenter.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.dataCenter.model.dto.AdminDto.AuditView;
import com.example.dataCenter.model.dto.PageResponse;
import com.example.dataCenter.repository.AuditRepository;
import com.example.dataCenter.repository.AuditSpecifications;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuditQueryService {

  private final AuditRepository repository;

  @Transactional(readOnly = true)
  public PageResponse<AuditView> search(String q, Pageable pageable) {
    return PageResponse.from(repository.findAll(AuditSpecifications.search(q), pageable), e -> new AuditView(
        e.getId(),
        e.getUsername(),
        e.getEventType(),
        e.getEntityType(),
        e.getEntityId(),
        e.getDescription(),
        e.getCorrelationId(),
        e.getCreatedAt()));
  }
}
