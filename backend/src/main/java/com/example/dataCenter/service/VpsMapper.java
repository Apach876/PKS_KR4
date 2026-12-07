package com.example.dataCenter.service;

import com.example.dataCenter.model.dto.VpsDto.DcRef;
import com.example.dataCenter.model.dto.VpsDto.NoteView;
import com.example.dataCenter.model.dto.VpsDto.VpsView;
import com.example.dataCenter.model.entity.Tag;
import com.example.dataCenter.model.entity.Vps;
import com.example.dataCenter.model.entity.VpsNote;

public final class VpsMapper {

  private VpsMapper() {
  }

  public static VpsView toView(Vps v) {
    return new VpsView(
        v.getId(),
        v.getExternalId(),
        v.getName(),
        v.getOs(),
        v.getStatus(),
        v.getCoreCount(),
        v.isBackupEnabled(),
        v.getRisk(),
        new DcRef(v.getDataCenter().getId(), v.getDataCenter().getName()),
        v.getTags().stream().map(Tag::getName).sorted().toList(),
        v.getCreatedAt(),
        v.getUpdatedAt(),
        v.getVersion(),
        v.isArchived());
  }

  public static NoteView toNoteView(VpsNote n) {
    return new NoteView(n.getId(), n.getText(), n.isPinned(), n.getAuthorName(), n.getCreatedAt(), n.getUpdatedAt());
  }
}
