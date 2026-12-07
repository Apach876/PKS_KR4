package com.example.dataCenter.exception;

import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import com.example.dataCenter.config.CorrelationIdFilter;
import com.example.dataCenter.model.dto.ApiError;
import com.example.dataCenter.model.dto.ApiError.FieldProblem;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(ApiException.class)
  public ResponseEntity<ApiError> handleApi(ApiException e, HttpServletRequest request) {
    return build(e.getStatus(), e.getMessage(), request, List.of());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException e, HttpServletRequest request) {
    List<FieldProblem> problems = e.getBindingResult().getFieldErrors().stream()
        .map(f -> new FieldProblem(f.getField(), f.getDefaultMessage()))
        .toList();
    return build(HttpStatus.BAD_REQUEST, "Некорректные данные запроса", request, problems);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ApiError> handleConstraint(ConstraintViolationException e, HttpServletRequest request) {
    List<FieldProblem> problems = e.getConstraintViolations().stream()
        .map(v -> new FieldProblem(v.getPropertyPath().toString(), v.getMessage()))
        .toList();
    return build(HttpStatus.BAD_REQUEST, "Некорректные данные запроса", request, problems);
  }

  @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
  public ResponseEntity<ApiError> handleBadInput(Exception e, HttpServletRequest request) {
    return build(HttpStatus.BAD_REQUEST, "Некорректный формат запроса или параметров", request, List.of());
  }

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<ApiError> handleUpload(MaxUploadSizeExceededException e, HttpServletRequest request) {
    return build(HttpStatus.PAYLOAD_TOO_LARGE, "Файл слишком большой", request, List.of());
  }

  @ExceptionHandler({ObjectOptimisticLockingFailureException.class, DataIntegrityViolationException.class})
  public ResponseEntity<ApiError> handleConflict(Exception e, HttpServletRequest request) {
    String message = e instanceof ObjectOptimisticLockingFailureException
        ? "Запись уже изменили. Обновите данные и повторите"
        : "Операция нарушает ограничения целостности данных";
    return build(HttpStatus.CONFLICT, message, request, List.of());
  }

  @ExceptionHandler(AuthenticationException.class)
  public ResponseEntity<ApiError> handleAuthentication(AuthenticationException e, HttpServletRequest request) {
    return build(HttpStatus.UNAUTHORIZED, "Требуется авторизация", request, List.of());
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<ApiError> handleDenied(AccessDeniedException e, HttpServletRequest request) {
    return build(HttpStatus.FORBIDDEN, "Недостаточно прав для этого действия", request, List.of());
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiError> handleOther(Exception e, HttpServletRequest request) {
    if (e instanceof ErrorResponse errorResponse) {
      HttpStatusCode code = errorResponse.getStatusCode();
      HttpStatus status = HttpStatus.resolve(code.value());
      String message = status == HttpStatus.NOT_FOUND ? "Ресурс не найден" : "Запрос не может быть обработан";
      return build(status == null ? HttpStatus.BAD_REQUEST : status, message, request, List.of());
    }
    log.error("Необработанная ошибка, correlationId={}", MDC.get(CorrelationIdFilter.MDC_KEY), e);
    return build(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера", request, List.of());
  }

  private ResponseEntity<ApiError> build(HttpStatus status, String message, HttpServletRequest request, List<FieldProblem> problems) {
    ApiError body = new ApiError(
        Instant.now(),
        status.value(),
        status.getReasonPhrase(),
        message,
        request.getRequestURI(),
        MDC.get(CorrelationIdFilter.MDC_KEY),
        problems);
    return ResponseEntity.status(status).body(body);
  }
}
