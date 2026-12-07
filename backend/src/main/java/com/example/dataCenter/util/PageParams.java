package com.example.dataCenter.util;

import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.example.dataCenter.exception.ApiException;

public final class PageParams {

  public static final int MAX_SIZE = 100;
  public static final int DEFAULT_SIZE = 20;

  private PageParams() {
  }

  public static Pageable of(String sort, int page, int size, Set<String> allowed, String defaultField, Sort.Direction defaultDirection) {
    int safePage = Math.max(page, 0);
    int safeSize = size < 1 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
    return PageRequest.of(safePage, safeSize, parseSort(sort, allowed, defaultField, defaultDirection));
  }

  public static Sort parseSort(String sort, Set<String> allowed, String defaultField, Sort.Direction defaultDirection) {
    String field = defaultField;
    Sort.Direction direction = defaultDirection;
    if (sort != null && !sort.isBlank()) {
      String[] parts = sort.split(",");
      field = parts[0].trim();
      if (!allowed.contains(field)) {
        throw ApiException.badRequest("Сортировка по полю «" + field + "» недоступна");
      }
      if (parts.length > 1) {
        String dir = parts[1].trim().toLowerCase();
        if (dir.equals("asc")) {
          direction = Sort.Direction.ASC;
        } else if (dir.equals("desc")) {
          direction = Sort.Direction.DESC;
        } else {
          throw ApiException.badRequest("Направление сортировки должно быть asc или desc");
        }
      } else {
        direction = Sort.Direction.ASC;
      }
    }
    return Sort.by(new Sort.Order(direction, field)).and(Sort.by("id"));
  }
}
