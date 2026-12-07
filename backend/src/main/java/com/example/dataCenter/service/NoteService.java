package com.example.dataCenter.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.dataCenter.exception.ApiException;
import com.example.dataCenter.model.dto.VpsDto.NoteRequest;
import com.example.dataCenter.model.dto.VpsDto.NoteView;
import com.example.dataCenter.model.entity.User;
import com.example.dataCenter.model.entity.Vps;
import com.example.dataCenter.model.entity.VpsNote;
import com.example.dataCenter.repository.VpsNoteRepository;
import com.example.dataCenter.repository.VpsRepository;
import com.example.dataCenter.util.CurrentUser;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NoteService {

  private final VpsNoteRepository noteRepository;
  private final VpsRepository vpsRepository;
  private final AuditService audit;

  @Transactional(readOnly = true)
  public List<NoteView> list(UUID vpsId) {
    if (!vpsRepository.existsById(vpsId)) {
      throw ApiException.notFound("Сервер не найден");
    }
    return noteRepository.findByVpsIdOrderByPinnedDescCreatedAtDesc(vpsId).stream().map(VpsMapper::toNoteView).toList();
  }

  @Transactional
  public NoteView create(UUID vpsId, NoteRequest request) {
    Vps vps = vpsRepository.findById(vpsId).orElseThrow(() -> ApiException.notFound("Сервер не найден"));
    User author = CurrentUser.require();
    VpsNote note = new VpsNote();
    note.setVps(vps);
    note.setAuthorId(author.getId());
    note.setAuthorName(author.getName());
    note.setText(request.text().trim());
    note.setPinned(request.pinned());
    VpsNote saved = noteRepository.saveAndFlush(note);
    audit.record("NOTE_CREATED", "NOTE", saved.getId(), "Заметка к серверу " + vps.getExternalId());
    return VpsMapper.toNoteView(saved);
  }

  @Transactional
  public NoteView update(UUID vpsId, UUID noteId, NoteRequest request) {
    VpsNote note = find(vpsId, noteId);
    note.setText(request.text().trim());
    note.setPinned(request.pinned());
    VpsNote saved = noteRepository.saveAndFlush(note);
    audit.record("NOTE_UPDATED", "NOTE", noteId, "Изменена заметка");
    return VpsMapper.toNoteView(saved);
  }

  @Transactional
  public void delete(UUID vpsId, UUID noteId) {
    VpsNote note = find(vpsId, noteId);
    noteRepository.delete(note);
    audit.record("NOTE_DELETED", "NOTE", noteId, "Удалена заметка");
  }

  private VpsNote find(UUID vpsId, UUID noteId) {
    return noteRepository.findByIdAndVpsId(noteId, vpsId)
        .orElseThrow(() -> ApiException.notFound("Заметка не найдена"));
  }
}
