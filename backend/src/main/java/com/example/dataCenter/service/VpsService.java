package com.example.dataCenter.service;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.dataCenter.exception.ApiException;
import com.example.dataCenter.model.dto.PageResponse;
import com.example.dataCenter.model.dto.VpsDto.VpsRequest;
import com.example.dataCenter.model.dto.VpsDto.VpsView;
import com.example.dataCenter.model.dto.VpsFilter;
import com.example.dataCenter.model.entity.DataCenter;
import com.example.dataCenter.model.entity.Status;
import com.example.dataCenter.model.entity.Tag;
import com.example.dataCenter.model.entity.Vps;
import com.example.dataCenter.repository.DataCenterRepository;
import com.example.dataCenter.repository.VpsRepository;
import com.example.dataCenter.repository.VpsSpecifications;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class VpsService {

  private final VpsRepository vpsRepository;
  private final DataCenterRepository dataCenterRepository;
  private final TagService tagService;
  private final AuditService audit;

  @Transactional(readOnly = true)
  public PageResponse<VpsView> search(VpsFilter filter, Pageable pageable) {
    return PageResponse.from(vpsRepository.findAll(VpsSpecifications.from(filter), pageable), VpsMapper::toView);
  }

  @Transactional(readOnly = true)
  public VpsView get(UUID id) {
    return VpsMapper.toView(find(id));
  }

  @Transactional
  public VpsView create(VpsRequest request) {
    String externalId = request.externalId().trim();
    if (vpsRepository.existsByExternalId(externalId)) {
      throw ApiException.conflict("Сервер с кодом «" + externalId + "» уже существует");
    }
    Vps vps = new Vps();
    vps.setExternalId(externalId);
    apply(vps, request, activeDataCenter(request.dataCenterId()));
    vps.setArchived(false);
    Vps saved = vpsRepository.saveAndFlush(vps);
    audit.record("VPS_CREATED", "VPS", saved.getId(), "Создан сервер " + externalId);
    return VpsMapper.toView(saved);
  }

  @Transactional
  public VpsView update(UUID id, VpsRequest request) {
    Vps vps = find(id);
    if (request.version() == null) {
      throw ApiException.badRequest("Не указана версия записи");
    }
    if (!Objects.equals(request.version(), vps.getVersion())) {
      throw ApiException.conflict("Запись уже изменили. Обновите данные и повторите");
    }
    if (vps.isArchived()) {
      throw ApiException.badRequest("Архивную запись нужно сначала восстановить");
    }
    String externalId = request.externalId().trim();
    if (!externalId.equals(vps.getExternalId())) {
      if (vpsRepository.existsByExternalId(externalId)) {
        throw ApiException.conflict("Сервер с кодом «" + externalId + "» уже существует");
      }
      vps.setExternalId(externalId);
    }
    DataCenter dataCenter = vps.getDataCenter().getId().equals(request.dataCenterId())
        ? vps.getDataCenter()
        : activeDataCenter(request.dataCenterId());
    apply(vps, request, dataCenter);
    vps.touch();
    Vps saved = vpsRepository.saveAndFlush(vps);
    audit.record("VPS_UPDATED", "VPS", saved.getId(), "Изменён сервер " + saved.getExternalId());
    return VpsMapper.toView(saved);
  }

  @Transactional
  public void archive(UUID id) {
    Vps vps = find(id);
    if (vps.isArchived()) {
      throw ApiException.badRequest("Запись уже в архиве");
    }
    vps.setArchived(true);
    vps.touch();
    vpsRepository.saveAndFlush(vps);
    audit.record("VPS_ARCHIVED", "VPS", id, "В архив: " + vps.getExternalId());
  }

  @Transactional
  public VpsView restore(UUID id) {
    Vps vps = find(id);
    if (!vps.isArchived()) {
      throw ApiException.badRequest("Запись не находится в архиве");
    }
    vps.setArchived(false);
    vps.touch();
    Vps saved = vpsRepository.saveAndFlush(vps);
    audit.record("VPS_RESTORED", "VPS", id, "Восстановлен: " + vps.getExternalId());
    return VpsMapper.toView(saved);
  }

  @Transactional
  public void deletePermanently(UUID id) {
    Vps vps = find(id);
    if (!vps.isArchived()) {
      throw ApiException.badRequest("Окончательно удалить можно только архивную запись");
    }
    vpsRepository.delete(vps);
    vpsRepository.flush();
    audit.record("VPS_DELETED", "VPS", id, "Окончательно удалён: " + vps.getExternalId());
  }

  @Transactional
  public void setStatus(UUID id, Status status) {
    Vps vps = findActive(id);
    if (vps.getStatus() == status) {
      throw ApiException.badRequest("Статус уже установлен");
    }
    vps.setStatus(status);
    vps.touch();
    vpsRepository.saveAndFlush(vps);
    audit.record("VPS_UPDATED", "VPS", id, "Статус " + vps.getExternalId() + " изменён на " + status);
  }

  @Transactional
  public void addTag(UUID id, String rawTag) {
    Vps vps = findActive(id);
    Tag tag = tagService.resolveOne(rawTag);
    if (vps.getTags().stream().anyMatch(t -> t.getName().equals(tag.getName()))) {
      throw ApiException.badRequest("Тег уже добавлен");
    }
    if (vps.getTags().size() >= TagService.MAX_TAGS) {
      throw ApiException.badRequest("Не более " + TagService.MAX_TAGS + " тегов на сервер");
    }
    vps.getTags().add(tag);
    vps.touch();
    vpsRepository.saveAndFlush(vps);
    audit.record("VPS_UPDATED", "VPS", id, "Добавлен тег «" + tag.getName() + "» к " + vps.getExternalId());
  }

  @Transactional
  public void removeTag(UUID id, String rawTag) {
    Vps vps = findActive(id);
    String name = TagService.normalize(rawTag);
    boolean removed = vps.getTags().removeIf(t -> t.getName().equals(name));
    if (!removed) {
      throw ApiException.badRequest("У записи нет такого тега");
    }
    vps.touch();
    vpsRepository.saveAndFlush(vps);
    audit.record("VPS_UPDATED", "VPS", id, "Удалён тег «" + name + "» у " + vps.getExternalId());
  }

  private void apply(Vps vps, VpsRequest request, DataCenter dataCenter) {
    vps.setName(request.name().trim());
    vps.setOs(request.os());
    vps.setStatus(request.status());
    vps.setCoreCount(request.coreCount());
    vps.setBackupEnabled(request.backupEnabled());
    vps.setDataCenter(dataCenter);
    vps.getTags().clear();
    vps.getTags().addAll(tagService.resolve(request.tags()));
  }

  private Vps find(UUID id) {
    return vpsRepository.findById(id).orElseThrow(() -> ApiException.notFound("Сервер не найден"));
  }

  private Vps findActive(UUID id) {
    Vps vps = find(id);
    if (vps.isArchived()) {
      throw ApiException.badRequest("Запись в архиве");
    }
    return vps;
  }

  private DataCenter activeDataCenter(UUID id) {
    DataCenter dataCenter = dataCenterRepository.findById(id)
        .orElseThrow(() -> ApiException.badRequest("Дата-центр не найден"));
    if (!dataCenter.isActive()) {
      throw ApiException.badRequest("Дата-центр «" + dataCenter.getName() + "» отключён");
    }
    return dataCenter;
  }

  public static Status parseStatus(String value) {
    try {
      return Status.valueOf(value.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException | NullPointerException e) {
      throw ApiException.badRequest("Недопустимый статус");
    }
  }
}
