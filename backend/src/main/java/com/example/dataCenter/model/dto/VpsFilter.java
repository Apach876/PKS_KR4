package com.example.dataCenter.model.dto;

import java.util.UUID;

import com.example.dataCenter.model.entity.OS;
import com.example.dataCenter.model.entity.Risk;
import com.example.dataCenter.model.entity.Status;

public record VpsFilter(
    String q,
    UUID dataCenterId,
    Status status,
    OS os,
    Risk risk,
    Boolean backup,
    String tag,
    Boolean archived,
    Integer cores,
    String coresOp) {
}
