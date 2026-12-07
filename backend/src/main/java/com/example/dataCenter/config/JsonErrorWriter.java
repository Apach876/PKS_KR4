package com.example.dataCenter.config;

import java.io.IOException;
import java.time.Instant;

import org.slf4j.MDC;
import org.springframework.http.HttpStatus;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public final class JsonErrorWriter {

  private JsonErrorWriter() {
  }

  public static void write(HttpServletRequest request, HttpServletResponse response, HttpStatus status, String message)
      throws IOException {
    String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
    String body = "{\"timestamp\":\"" + Instant.now() + "\""
        + ",\"status\":" + status.value()
        + ",\"error\":\"" + escape(status.getReasonPhrase()) + "\""
        + ",\"message\":\"" + escape(message) + "\""
        + ",\"path\":\"" + escape(request.getRequestURI()) + "\""
        + ",\"correlationId\":" + (correlationId == null ? "null" : "\"" + escape(correlationId) + "\"")
        + ",\"errors\":[]}";
    response.setStatus(status.value());
    response.setContentType("application/json");
    response.setCharacterEncoding("UTF-8");
    response.getWriter().write(body);
  }

  private static String escape(String value) {
    StringBuilder sb = new StringBuilder();
    for (char c : value.toCharArray()) {
      switch (c) {
        case '"' -> sb.append("\\\"");
        case '\\' -> sb.append("\\\\");
        case '\n' -> sb.append("\\n");
        case '\r' -> sb.append("\\r");
        case '\t' -> sb.append("\\t");
        default -> {
          if (c < 0x20) {
            sb.append(String.format("\\u%04x", (int) c));
          } else {
            sb.append(c);
          }
        }
      }
    }
    return sb.toString();
  }
}
