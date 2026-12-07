package com.example.dataCenter.service;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.example.dataCenter.exception.ApiException;
import com.example.dataCenter.model.entity.Tag;
import com.example.dataCenter.repository.TagRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TagService {

  public static final int MAX_TAGS = 20;
  private static final Pattern ALLOWED = Pattern.compile("^[\\p{L}\\p{N}_.:\\- ]{1,40}$");

  private final TagRepository tagRepository;

  public static String normalize(String raw) {
    if (raw == null) {
      throw ApiException.badRequest("Пустой тег");
    }
    String value = raw.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    if (!ALLOWED.matcher(value).matches()) {
      throw ApiException.badRequest("Недопустимый тег «" + raw + "»: до 40 символов, буквы, цифры и . _ : -");
    }
    return value;
  }

  public Set<Tag> resolve(Collection<String> names) {
    if (names == null || names.isEmpty()) {
      return new LinkedHashSet<>();
    }
    Set<String> normalized = names.stream().map(TagService::normalize).collect(Collectors.toCollection(LinkedHashSet::new));
    if (normalized.size() > MAX_TAGS) {
      throw ApiException.badRequest("Не более " + MAX_TAGS + " тегов на сервер");
    }
    Map<String, Tag> existing = tagRepository.findByNameIn(normalized).stream()
        .collect(Collectors.toMap(Tag::getName, Function.identity()));
    Set<Tag> result = new LinkedHashSet<>();
    for (String name : normalized) {
      Tag tag = existing.get(name);
      if (tag == null) {
        tag = tagRepository.save(new Tag(name));
      }
      result.add(tag);
    }
    return result;
  }

  public Tag resolveOne(String name) {
    return resolve(List.of(name)).iterator().next();
  }
}
