package com.courseplatform.web;

import com.courseplatform.exception.BusinessException;
import com.courseplatform.exception.ConflictException;
import com.courseplatform.exception.NotFoundException;
import com.courseplatform.exception.BusinessRuleException;
import com.courseplatform.web.dto.response.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessException(BusinessException ex, HttpServletRequest request) {
        HttpStatus status = statusOf(ex);
        log.warn("{} {} -> {}: {}", request.getMethod(), request.getRequestURI(), status.value(), ex.getMessage());
        return build(status, ex.getMessage(), request, null);
    }

    private static HttpStatus statusOf(BusinessException ex) {
        return switch (ex) {
            case NotFoundException notFoundException -> HttpStatus.NOT_FOUND;
            case ConflictException conflictException -> HttpStatus.CONFLICT;
            case BusinessRuleException ruleException -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException ex,
                                                                        HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return build(HttpStatus.BAD_REQUEST, "Ошибка валидации запроса", request, fieldErrors);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<ApiErrorResponse> handleUnreadableRequest(Exception ex,
                                                                               HttpServletRequest request) {
        String message = ex instanceof MissingServletRequestParameterException missingParameter
                ? "Обязательный параметр \"%s\" не указан".formatted(missingParameter.getParameterName())
                : "Тело запроса не может быть прочитано";
        return build(HttpStatus.BAD_REQUEST, message, request, null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                                         HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "Параметр \"%s\" имеет неверный формат".formatted(ex.getName()), request,
                Map.of(ex.getName(), "неверный формат значения"));
    }

    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<ApiErrorResponse> handleNotFound(HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, "Ресурс не найден", request, null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
                                                                               HttpServletRequest request) {
        return build(HttpStatus.METHOD_NOT_ALLOWED,
                "Метод %s не поддерживается для этого ресурса".formatted(ex.getMethod()), request, null);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleUnsupportedMediaType(HttpServletRequest request) {
        return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Тип содержимого запроса не поддерживается", request, null);
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ApiErrorResponse> handleNotAcceptable(HttpServletRequest request) {
        return build(HttpStatus.NOT_ACCEPTABLE, "Запрошенный тип ответа не поддерживается", request, null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleIntegrity(DataIntegrityViolationException ex,
                                                                      HttpServletRequest request) {
        log.warn("Нарушение ограничения БД при {} {}: {}",
                request.getMethod(), request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT,
                "Операция нарушает ограничение целостности данных: объект уже существует или ещё используется",
                request, null);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiErrorResponse> handleConcurrentUpdate(HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, "Ресурс был изменён другим запросом, повторите операцию", request, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Необработанная ошибка при {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера", request, null);
    }

    private static ResponseEntity<ApiErrorResponse> build(HttpStatus status, String message,
                                                                    HttpServletRequest request,
                                                                    Map<String, String> fieldErrors) {
        ApiErrorResponse errorResponse = new ApiErrorResponse(LocalDateTime.now(), status.value(),
                status.getReasonPhrase(), message, request.getRequestURI(), fieldErrors);
        return ResponseEntity.status(status).body(errorResponse);
    }
}
