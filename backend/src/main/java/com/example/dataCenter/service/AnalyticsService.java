package com.example.dataCenter.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.dataCenter.model.dto.StatsDto.KeyCount;
import com.example.dataCenter.model.dto.StatsDto.Summary;
import com.example.dataCenter.repository.VpsRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

  private final VpsRepository repository;

  @Transactional(readOnly = true)
  public Summary summary() {
    long active = repository.countByArchived(false);
    long archived = repository.countByArchived(true);
    Double avg = repository.averageCoreCountOfActive();
    return new Summary(
        active + archived,
        active,
        archived,
        repository.countByArchivedFalseAndBackupEnabledTrue(),
        avg == null ? 0.0 : Math.round(avg * 10.0) / 10.0,
        toKeyCounts(repository.countActiveByDataCenter()),
        toKeyCounts(repository.countActiveByStatus()),
        toKeyCounts(repository.countActiveByRisk()));
  }

  private static List<KeyCount> toKeyCounts(List<Object[]> rows) {
    return rows.stream()
        .map(r -> new KeyCount(String.valueOf(r[0]), ((Number) r[1]).longValue()))
        .toList();
  }
}
