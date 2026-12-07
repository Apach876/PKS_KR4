package com.example.dataCenter.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.dataCenter.model.dto.RefDto.DataCenterRequest;
import com.example.dataCenter.model.dto.RefDto.DataCenterView;
import com.example.dataCenter.service.DataCenterService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/data-centers")
@RequiredArgsConstructor
public class DataCenterController {

  private final DataCenterService service;

  @GetMapping
  public List<DataCenterView> list(@RequestParam(defaultValue = "false") boolean activeOnly) {
    return service.list(activeOnly);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public DataCenterView create(@Valid @RequestBody DataCenterRequest request) {
    return service.create(request);
  }

  @PutMapping("/{id}")
  public DataCenterView update(@PathVariable UUID id, @Valid @RequestBody DataCenterRequest request) {
    return service.update(id, request);
  }
}
