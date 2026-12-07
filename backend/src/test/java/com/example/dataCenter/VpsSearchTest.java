package com.example.dataCenter;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.example.dataCenter.model.dto.PageResponse;
import com.example.dataCenter.model.dto.VpsDto.VpsView;
import com.example.dataCenter.model.dto.VpsFilter;
import com.example.dataCenter.model.entity.DataCenter;
import com.example.dataCenter.model.entity.OS;
import com.example.dataCenter.model.entity.Risk;
import com.example.dataCenter.model.entity.Status;
import com.example.dataCenter.model.entity.Tag;
import com.example.dataCenter.model.entity.Vps;
import com.example.dataCenter.repository.DataCenterRepository;
import com.example.dataCenter.repository.TagRepository;
import com.example.dataCenter.repository.VpsRepository;
import com.example.dataCenter.service.VpsService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class VpsSearchTest {

  @Autowired
  private VpsService vpsService;

  @Autowired
  private VpsRepository vpsRepository;

  @Autowired
  private DataCenterRepository dataCenterRepository;

  @Autowired
  private TagRepository tagRepository;

  private DataCenter msk;
  private DataCenter spb;

  @BeforeEach
  void setUp() {
    msk = center("MSK-T", "Москва");
    spb = center("SPB-T", "Санкт-Петербург");
    Tag prod = tagRepository.save(new Tag("production"));

    vps("T-1", "web-front", OS.UBUNTU, Status.RUNNING, 4, true, msk, false, prod);
    vps("T-2", "db-main", OS.DEBIAN, Status.RUNNING, 16, false, msk, false);
    vps("T-3", "build_agent", OS.UBUNTU, Status.STOPPED, 8, false, spb, false);
    vps("T-4", "legacy", OS.WINDOWS, Status.STOPPED, 2, true, spb, true);
  }

  @Test
  void textSearchMatchesNameAndCode() {
    assertEquals(1, search(textFilter("web")).totalElements());
    assertEquals(1, search(textFilter("t-2")).totalElements());
  }

  @Test
  void wildcardCharactersAreTreatedLiterally() {
    assertEquals(1, search(textFilter("build_")).totalElements());
    assertEquals(0, search(textFilter("%")).totalElements());
  }

  @Test
  void filtersByStatusDataCenterAndArchive() {
    PageResponse<VpsView> running = search(new VpsFilter(null, msk.getId(), Status.RUNNING, null, null, null, null, false, null, null));
    assertEquals(2, running.totalElements());

    PageResponse<VpsView> archived = search(new VpsFilter(null, null, null, null, null, null, null, true, null, null));
    assertEquals(1, archived.totalElements());
    assertEquals("T-4", archived.content().get(0).externalId());
  }

  @Test
  void filtersByComputedRisk() {
    PageResponse<VpsView> high = search(new VpsFilter(null, null, null, null, Risk.HIGH, null, null, null, null, null));
    assertEquals(2, high.totalElements());
    assertTrue(high.content().stream().allMatch(v -> v.risk() == Risk.HIGH));
  }

  @Test
  void filtersByCoresWithOperators() {
    assertEquals(2, search(new VpsFilter(null, null, null, null, null, null, null, false, 8, "gte")).totalElements());
    assertEquals(1, search(new VpsFilter(null, null, null, null, null, null, null, false, 4, "eq")).totalElements());
    assertEquals(0, search(new VpsFilter(null, null, null, null, null, null, null, false, 100, "gt")).totalElements());
  }

  @Test
  void filtersByTagAndBackup() {
    assertEquals(1, search(new VpsFilter(null, null, null, null, null, null, "Production", null, null, null)).totalElements());
    assertEquals(2, search(new VpsFilter(null, null, null, null, null, true, null, null, null, null)).totalElements());
  }

  @Test
  void sortsAndPaginates() {
    PageResponse<VpsView> page = vpsService.search(
        new VpsFilter(null, null, null, null, null, null, null, false, null, null),
        PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "coreCount")));
    assertEquals(3, page.totalElements());
    assertEquals(2, page.totalPages());
    assertEquals(16, page.content().get(0).coreCount());
    assertEquals(8, page.content().get(1).coreCount());
  }

  private PageResponse<VpsView> search(VpsFilter filter) {
    return vpsService.search(filter, PageRequest.of(0, 50, Sort.by("externalId")));
  }

  private VpsFilter textFilter(String q) {
    return new VpsFilter(q, null, null, null, null, null, null, null, null, null);
  }

  private DataCenter center(String name, String location) {
    DataCenter dc = new DataCenter();
    dc.setName(name);
    dc.setLocation(location);
    dc.setActive(true);
    return dataCenterRepository.save(dc);
  }

  private void vps(String code, String name, OS os, Status status, int cores, boolean backup, DataCenter dc, boolean archived, Tag... tags) {
    Vps v = new Vps();
    v.setExternalId(code);
    v.setName(name);
    v.setOs(os);
    v.setStatus(status);
    v.setCoreCount(cores);
    v.setBackupEnabled(backup);
    v.setDataCenter(dc);
    v.setArchived(archived);
    v.getTags().addAll(List.of(tags));
    vpsRepository.saveAndFlush(v);
  }
}
