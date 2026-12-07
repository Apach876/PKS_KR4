package com.example.dataCenter.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import com.example.dataCenter.model.entity.Vps;

public interface VpsRepository extends JpaRepository<Vps, UUID>, JpaSpecificationExecutor<Vps> {

  boolean existsByExternalId(String externalId);

  List<Vps> findByExternalIdIn(Collection<String> externalIds);

  long countByArchived(boolean archived);

  long countByArchivedFalseAndBackupEnabledTrue();

  @Query("select avg(v.coreCount) from Vps v where v.archived = false")
  Double averageCoreCountOfActive();

  @Query("select v.dataCenter.name, count(v) from Vps v where v.archived = false group by v.dataCenter.name order by v.dataCenter.name")
  List<Object[]> countActiveByDataCenter();

  @Query("select v.status, count(v) from Vps v where v.archived = false group by v.status")
  List<Object[]> countActiveByStatus();

  @Query("select v.risk, count(v) from Vps v where v.archived = false group by v.risk")
  List<Object[]> countActiveByRisk();
}
