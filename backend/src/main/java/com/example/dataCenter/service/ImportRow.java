package com.example.dataCenter.service;

import java.util.List;
import java.util.UUID;

import com.example.dataCenter.model.entity.OS;
import com.example.dataCenter.model.entity.Status;

public record ImportRow(
    String externalId,
    String name,
    OS os,
    Status status,
    int coreCount,
    boolean backupEnabled,
    UUID dataCenterId,
    List<String> tags) {
}
