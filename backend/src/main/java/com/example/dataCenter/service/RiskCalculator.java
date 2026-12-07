package com.example.dataCenter.service;

import com.example.dataCenter.model.entity.Risk;

public final class RiskCalculator {

  private RiskCalculator() {
  }

  public static Risk calculate(int coreCount, boolean backupEnabled) {
    if (!backupEnabled && coreCount >= 8) {
      return Risk.HIGH;
    }
    if (!backupEnabled || coreCount >= 16) {
      return Risk.MEDIUM;
    }
    return Risk.LOW;
  }
}
