package com.example.dataCenter;

import org.junit.jupiter.api.Test;

import com.example.dataCenter.model.entity.Risk;
import com.example.dataCenter.service.RiskCalculator;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RiskCalculatorTest {

  @Test
  void noBackupAndManyCoresIsHigh() {
    assertEquals(Risk.HIGH, RiskCalculator.calculate(8, false));
    assertEquals(Risk.HIGH, RiskCalculator.calculate(32, false));
  }

  @Test
  void noBackupWithFewCoresIsMedium() {
    assertEquals(Risk.MEDIUM, RiskCalculator.calculate(2, false));
  }

  @Test
  void backupWithHugeServerIsMedium() {
    assertEquals(Risk.MEDIUM, RiskCalculator.calculate(16, true));
  }

  @Test
  void backupWithSmallServerIsLow() {
    assertEquals(Risk.LOW, RiskCalculator.calculate(4, true));
  }
}
