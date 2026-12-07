package com.example.dataCenter.repository;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.example.dataCenter.model.entity.AuditEvent;

import jakarta.persistence.criteria.Predicate;

public final class AuditSpecifications {

  private AuditSpecifications() {
  }

  public static Specification<AuditEvent> search(String q) {
    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();
      if (q != null && !q.isBlank()) {
        String pattern = VpsSpecifications.likePattern(q);
        predicates.add(cb.or(
            cb.like(cb.lower(root.get("username")), pattern, '\\'),
            cb.like(cb.lower(root.get("eventType")), pattern, '\\'),
            cb.like(cb.lower(root.get("entityType")), pattern, '\\'),
            cb.like(cb.lower(root.get("description")), pattern, '\\')));
      }
      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }
}
