package com.example.dataCenter.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.dataCenter.model.dto.StatsDto.Summary;
import com.example.dataCenter.service.AnalyticsService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

  private final AnalyticsService service;

  @GetMapping("/summary")
  public Summary summary() {
    return service.summary();
  }
}
