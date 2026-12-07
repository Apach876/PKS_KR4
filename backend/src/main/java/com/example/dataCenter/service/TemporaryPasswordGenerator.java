package com.example.dataCenter.service;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class TemporaryPasswordGenerator {

  private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
  private static final String LOWER = "abcdefghijkmnpqrstuvwxyz";
  private static final String DIGITS = "23456789";
  private static final int LENGTH = 12;

  private final SecureRandom random = new SecureRandom();

  public String generate() {
    String all = UPPER + LOWER + DIGITS;
    List<Character> chars = new ArrayList<>();
    chars.add(pick(UPPER));
    chars.add(pick(LOWER));
    chars.add(pick(DIGITS));
    while (chars.size() < LENGTH) {
      chars.add(pick(all));
    }
    Collections.shuffle(chars, random);
    StringBuilder sb = new StringBuilder();
    chars.forEach(sb::append);
    return sb.toString();
  }

  private char pick(String alphabet) {
    return alphabet.charAt(random.nextInt(alphabet.length()));
  }
}
