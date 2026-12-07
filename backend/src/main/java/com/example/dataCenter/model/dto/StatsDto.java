package com.example.dataCenter.model.dto;

import java.util.List;

public final class StatsDto {

  private StatsDto() {
  }

  public record KeyCount(String key, long count) {
  }

  public record Summary(
      long total,
      long active,
      long archived,
      long backupEnabledCount,
      double avgCoreCount,
      List<KeyCount> byDataCenter,
      List<KeyCount> byStatus,
      List<KeyCount> byRisk) {
  }
}
