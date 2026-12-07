package com.example.dataCenter.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.example.dataCenter.exception.ApiException;
import com.example.dataCenter.model.dto.VpsDto.BulkAction;
import com.example.dataCenter.model.dto.VpsDto.BulkFailure;
import com.example.dataCenter.model.dto.VpsDto.BulkRequest;
import com.example.dataCenter.model.dto.VpsDto.BulkResult;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BulkService {

  private final VpsService vpsService;
  private final AuditService audit;

  public BulkResult execute(BulkRequest request) {
    BulkAction action = request.action();
    boolean needsValue = action == BulkAction.SET_STATUS || action == BulkAction.ADD_TAG || action == BulkAction.REMOVE_TAG;
    if (needsValue && (request.value() == null || request.value().isBlank())) {
      throw ApiException.badRequest("Для операции " + action + " нужно указать значение");
    }
    var status = action == BulkAction.SET_STATUS ? VpsService.parseStatus(request.value()) : null;

    List<UUID> succeeded = new ArrayList<>();
    List<BulkFailure> failed = new ArrayList<>();
    for (UUID id : request.ids().stream().distinct().toList()) {
      try {
        switch (action) {
          case ARCHIVE -> vpsService.archive(id);
          case RESTORE -> vpsService.restore(id);
          case SET_STATUS -> vpsService.setStatus(id, status);
          case ADD_TAG -> vpsService.addTag(id, request.value());
          case REMOVE_TAG -> vpsService.removeTag(id, request.value());
        }
        succeeded.add(id);
      } catch (ApiException e) {
        failed.add(new BulkFailure(id, e.getMessage()));
      } catch (RuntimeException e) {
        failed.add(new BulkFailure(id, "Не удалось выполнить операцию"));
      }
    }
    audit.record("BULK_OPERATION", "VPS", null,
        action + ": успешно " + succeeded.size() + ", с ошибкой " + failed.size());
    return new BulkResult(succeeded, failed);
  }
}
