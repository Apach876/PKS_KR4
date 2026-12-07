package com.example.dataCenter.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.dataCenter.model.entity.DataCenter;

public interface DataCenterRepository extends JpaRepository<DataCenter, UUID> {

  List<DataCenter> findAllByOrderByNameAsc();

  List<DataCenter> findByActiveTrueOrderByNameAsc();

  Optional<DataCenter> findByNameIgnoreCase(String name);
}
