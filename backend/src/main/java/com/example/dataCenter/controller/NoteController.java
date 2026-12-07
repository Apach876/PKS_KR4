package com.example.dataCenter.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.dataCenter.model.dto.VpsDto.NoteRequest;
import com.example.dataCenter.model.dto.VpsDto.NoteView;
import com.example.dataCenter.service.NoteService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/vps/{vpsId}/notes")
@RequiredArgsConstructor
public class NoteController {

  private final NoteService noteService;

  @GetMapping
  public List<NoteView> list(@PathVariable UUID vpsId) {
    return noteService.list(vpsId);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public NoteView create(@PathVariable UUID vpsId, @Valid @RequestBody NoteRequest request) {
    return noteService.create(vpsId, request);
  }

  @PutMapping("/{noteId}")
  public NoteView update(@PathVariable UUID vpsId, @PathVariable UUID noteId, @Valid @RequestBody NoteRequest request) {
    return noteService.update(vpsId, noteId, request);
  }

  @DeleteMapping("/{noteId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID vpsId, @PathVariable UUID noteId) {
    noteService.delete(vpsId, noteId);
  }
}
