package com.example.dataCenter.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.dataCenter.model.entity.Tag;

public interface TagRepository extends JpaRepository<Tag, UUID> {

  List<Tag> findByNameIn(Collection<String> names);
}
