package com.ramiaka.grooming.shared.error.handler;

import com.ramiaka.grooming.shared.error.FieldErrorResponse;
import com.ramiaka.grooming.shared.error.Problems;
import com.ramiaka.grooming.shared.error.enums.CommonError;
import com.ramiaka.grooming.shared.error.exception.ApiException;
import com.ramiaka.grooming.shared.error.exception.ConflictException;
import com.ramiaka.grooming.shared.error.exception.InvalidRequestException;
import com.ramiaka.grooming.shared.error.mapper.ConstraintErrorMapper;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final ConstraintErrorMapper constraintErrors;

    public GlobalExceptionHandler(ConstraintErrorMapper constraintErrors) {
        this.constraintErrors = constraintErrors;
    }

    @ExceptionHandler(ApiException.class)
    ProblemDetail handleApi(ApiException exception) {
        var problem = Problems.of(exception.errorCode(), exception.getMessage());
        if (exception instanceof ConflictException conflict
                && !conflict.conflicts().isEmpty()) {
            problem.setProperty("conflicts", conflict.conflicts());
        }
        if (exception instanceof InvalidRequestException invalid) {
            problem.setProperty("errors", invalid.errors());
        }
        return problem;
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail handleOptimisticLock() {
        return Problems.of(CommonError.CONCURRENT_MODIFICATION);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleIntegrity(DataIntegrityViolationException exception) {
        return Problems.of(constraintErrors.resolve(exception).orElse(CommonError.DATA_CONFLICT));
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception exception) {
        log.error("Unexpected error", exception);
        return Problems.of(CommonError.INTERNAL_ERROR);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return validationFailed(exception.getBindingResult().getFieldErrors().stream()
                .map(FieldErrorResponse::from)
                .toList());
    }

    /** A request parameter that cannot be converted to its declared type (for example {@code clientId=abc}). */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var field = exception instanceof MethodArgumentTypeMismatchException mismatch
                ? mismatch.getName()
                : exception.getPropertyName();
        var name = field == null ? "request" : field;
        return validationFailed(List.of(new FieldErrorResponse(
                name, "INVALID_FORMAT", "El valor del parámetro «%s» no es válido.".formatted(name))));
    }

    /** Constraint annotations placed directly on controller parameters (for example {@code @Size} on a query param). */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        var errors = new ArrayList<FieldErrorResponse>();
        for (var result : exception.getParameterValidationResults()) {
            if (result instanceof ParameterErrors parameterErrors) {
                parameterErrors.getFieldErrors().forEach(error -> errors.add(FieldErrorResponse.from(error)));
                continue;
            }
            var field = parameterName(result);
            result.getResolvableErrors().forEach(error -> errors.add(FieldErrorResponse.from(field, error)));
        }
        return validationFailed(errors);
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(
            MaxUploadSizeExceededException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).body(Problems.of(CommonError.FILE_TOO_LARGE));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(Problems.of(CommonError.UNSUPPORTED_MEDIA_TYPE));
    }

    private static ResponseEntity<Object> validationFailed(List<FieldErrorResponse> errors) {
        var problem = Problems.of(CommonError.VALIDATION_FAILED);
        problem.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(problem);
    }

    private static String parameterName(ParameterValidationResult result) {
        MethodParameter parameter = result.getMethodParameter();
        var requestParam = parameter.getParameterAnnotation(RequestParam.class);
        var declared =
                requestParam == null ? "" : requestParam.name().isEmpty() ? requestParam.value() : requestParam.name();
        return firstNonBlank(declared, parameter.getParameterName());
    }

    private static String firstNonBlank(String first, @Nullable String second) {
        if (!first.isBlank()) {
            return first;
        }
        return second == null || second.isBlank() ? "request" : second;
    }
}
