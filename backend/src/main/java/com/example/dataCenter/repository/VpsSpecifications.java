package com.example.dataCenter.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.example.dataCenter.exception.ApiException;
import com.example.dataCenter.model.dto.VpsFilter;
import com.example.dataCenter.model.entity.Tag;
import com.example.dataCenter.model.entity.Vps;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

public final class VpsSpecifications {

  private VpsSpecifications() {
  }

  public static String likePattern(String raw) {
    String escaped = raw.trim().toLowerCase(Locale.ROOT)
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_");
    return "%" + escaped + "%";
  }

  public static Specification<Vps> from(VpsFilter f) {
    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();

      if (f.q() != null && !f.q().isBlank()) {
        String pattern = likePattern(f.q());
        predicates.add(cb.or(
            cb.like(cb.lower(root.get("name")), pattern, '\\'),
            cb.like(cb.lower(root.get("externalId")), pattern, '\\')));
      }
      if (f.dataCenterId() != null) {
        predicates.add(cb.equal(root.get("dataCenter").get("id"), f.dataCenterId()));
      }
      if (f.status() != null) {
        predicates.add(cb.equal(root.get("status"), f.status()));
      }
      if (f.os() != null) {
        predicates.add(cb.equal(root.get("os"), f.os()));
      }
      if (f.risk() != null) {
        predicates.add(cb.equal(root.get("risk"), f.risk()));
      }
      if (f.backup() != null) {
        predicates.add(cb.equal(root.get("backupEnabled"), f.backup()));
      }
      if (f.archived() != null) {
        predicates.add(cb.equal(root.get("archived"), f.archived()));
      }
      if (f.cores() != null) {
        String op = f.coresOp() == null || f.coresOp().isBlank() ? "eq" : f.coresOp().toLowerCase(Locale.ROOT);
        int value = f.cores();
        predicates.add(switch (op) {
          case "eq" -> cb.equal(root.<Integer>get("coreCount"), value);
          case "gt" -> cb.greaterThan(root.<Integer>get("coreCount"), value);
          case "gte" -> cb.greaterThanOrEqualTo(root.<Integer>get("coreCount"), value);
          case "lt" -> cb.lessThan(root.<Integer>get("coreCount"), value);
          case "lte" -> cb.lessThanOrEqualTo(root.<Integer>get("coreCount"), value);
          default -> throw ApiException.badRequest("Операция сравнения должна быть одной из: eq, gt, gte, lt, lte");
        });
      }
      if (f.tag() != null && !f.tag().isBlank()) {
        Subquery<Integer> sub = query.subquery(Integer.class);
        Root<Vps> subRoot = sub.from(Vps.class);
        Join<Vps, Tag> tagJoin = subRoot.join("tags");
        sub.select(cb.literal(1)).where(
            cb.equal(subRoot.get("id"), root.get("id")),
            cb.equal(tagJoin.get("name"), f.tag().trim().toLowerCase(Locale.ROOT)));
        predicates.add(cb.exists(sub));
      }

      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }
}
