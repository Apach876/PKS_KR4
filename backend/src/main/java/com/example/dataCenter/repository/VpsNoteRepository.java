package com.example.dataCenter.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.dataCenter.model.entity.VpsNote;

public interface VpsNoteRepository extends JpaRepository<VpsNote, UUID> {

  List<VpsNote> findByVpsIdOrderByPinnedDescCreatedAtDesc(UUID vpsId);

  Optional<VpsNote> findByIdAndVpsId(UUID id, UUID vpsId);
}
