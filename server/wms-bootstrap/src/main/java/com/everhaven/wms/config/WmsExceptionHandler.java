package com.everhaven.wms.config;

import com.everhaven.core.entity.Result;
import com.everhaven.core.error.ErrorCode;
import com.everhaven.core.error.InvalidPageQueryException;
import com.everhaven.i18n.management.I18nFailure;
import com.everhaven.i18n.resolver.ClasspathI18nMessageResolver;
import com.everhaven.i18n.resolver.I18nMessageResolver;
import com.everhaven.wms.Application;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.system.auth.error.AuthRequestErrorCode;
import com.everhaven.wms.system.auth.error.AuthRequestException;
import com.everhaven.wms.system.i18n.error.InvalidPathException;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceException;
import org.hibernate.exception.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.everhaven.wms.common.error.WmsFieldException;

import java.util.List;
import java.sql.SQLException;
import java.util.Locale;
import java.util.ResourceBundle;

/**
 * 将 WMS Controller 抛出的通用异常转换为 HTTP 响应。
 * 业务拒绝和已识别的持久化冲突通过 HTTP 200 的 {@link Result} 返回。
 * 请求解析错误和内部故障使用相应的 4xx、5xx 状态，技术提示从内置资源解析。
 */
@RestControllerAdvice(basePackageClasses = Application.class)
@RequiredArgsConstructor
@Slf4j
public class WmsExceptionHandler {
    private static final ResourceBundle.Control MESSAGE_CONTROL =
            ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);

    private final I18nMessageResolver messages;
    private final I18nMessageResolver technicalMessages = new ClasspathI18nMessageResolver();

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<Result<Void>> handleBadCredentials(Locale locale) {
        return authFailure(AuthRequestErrorCode.INVALID_CREDENTIALS, locale);
    }

    @ExceptionHandler(AuthRequestException.class)
    ResponseEntity<Result<Void>> handleAuthRequestFailure(AuthRequestException exception, Locale locale) {
        return authFailure(exception.errorCode(), locale);
    }

    private ResponseEntity<Result<Void>> authFailure(AuthRequestErrorCode code, Locale locale) {
        HttpStatus status = switch (code) {
            case INVALID_CREDENTIALS, INVALID_REFRESH_TOKEN -> HttpStatus.UNAUTHORIZED;
            case LOGIN_RATE_EXCEEDED -> HttpStatus.TOO_MANY_REQUESTS;
        };
        String message = code == AuthRequestErrorCode.LOGIN_RATE_EXCEEDED
                ? builtInMessage(code, locale)
                : localizedMessage(code, locale);
        return ResponseEntity.status(status)
                .cacheControl(CacheControl.noStore())
                .body(Result.failure(code.code(), message));
    }

    /** 表单输入拒绝的具体位置、机器码和本地化提示。 */
    public record FieldViolation(String field, String code, String message) {}

    /** 字段错误载荷，放入 Core Result.data。 */
    public record FieldErrors(List<FieldViolation> violations) {}

    @ExceptionHandler(WmsFieldException.class)
    ResponseEntity<Result<FieldErrors>> handleFieldError(WmsFieldException exception, Locale locale) {
        var error = exception.errorCode();
        String message = localizedMessage(error, locale);
        var violation = new FieldViolation(exception.field(), error.code(), message);
        return ResponseEntity.ok(Result.failure(error.code(), message, new FieldErrors(List.of(violation))));
    }

    @ExceptionHandler(WmsException.class)
    ResponseEntity<Result<Void>> handleWmsException(WmsException exception, Locale locale) {
        var code = exception.errorCode();
        return ResponseEntity.ok(Result.failure(code.code(), localizedMessage(code, locale)));
    }

    private String localizedMessage(ErrorCode errorCode, Locale locale) {
        String key = errorCode.messageKey();
        try {
            String translated = messages.resolve(key, locale);
            if (!key.equals(translated)) {
                return translated;
            }
        } catch (DataAccessException | TransactionException | IllegalStateException translationFailure) {
            log.error("WMS 错误译文读取失败，错误码为 {}", errorCode.code(), translationFailure);
        }
        return builtInMessage(errorCode, locale);
    }

    private static String builtInMessage(ErrorCode errorCode, Locale locale) {
        var bundle = ResourceBundle.getBundle("i18n.wms-errors", locale, MESSAGE_CONTROL);
        String key = errorCode.messageKey();
        return bundle.containsKey(key) ? bundle.getString(key) : errorCode.defaultMessage();
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class, PersistenceException.class})
    ResponseEntity<Result<Void>> handlePersistenceException(RuntimeException exception, Locale locale) {
        String code = persistenceErrorCode(exception);
        if (code == null) {
            return handleInternalException(exception, locale);
        }
        String message = ResourceBundle.getBundle("i18n.wms-persistence-errors", locale,
                MESSAGE_CONTROL).getString(code);
        return ResponseEntity.ok(Result.failure(code, message));
    }

    private static String persistenceErrorCode(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof OptimisticLockingFailureException || cause instanceof OptimisticLockException) {
                return "DATA_VERSION_CONFLICT";
            }
            // 首次个人偏好写入的唯一所有者冲突等价于客户端读取的空版本已失效。
            // 仅识别这一条约束，其他唯一键冲突保持原通用语义。
            if (cause instanceof ConstraintViolationException violation
                    && "23505".equals(violation.getSQLState())
                    && "uq_system_preference_owner".equals(violation.getConstraintName())) {
                return "DATA_VERSION_CONFLICT";
            }
            if (cause instanceof SQLException sqlException) {
                return switch (sqlException.getSQLState()) {
                    case "23505" -> "DATA_DUPLICATE_KEY";
                    case "23503", "23001" -> "DATA_REFERENCE_CONFLICT";
                    case "22001" -> "DATA_VALUE_TOO_LONG";
                    case null, default -> null;
                };
            }
        }
        return null;
    }

    @ExceptionHandler({IllegalTransactionStateException.class, UnsupportedOperationException.class,
            InternalAuthenticationServiceException.class})
    ResponseEntity<Result<Void>> handleInternalException(RuntimeException exception, Locale locale) {
        log.error("WMS 请求处理发生内部异常", exception);
        return ResponseEntity.internalServerError().body(Result.failure("INTERNAL_SERVER_ERROR",
                technicalMessages.resolve("framework.error.internal", locale)));
    }

    @ExceptionHandler(I18nFailure.class)
    ResponseEntity<Result<Void>> handleI18nFailure(I18nFailure exception, Locale locale) {
        HttpStatus status = switch (exception.kind()) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
        };
        return ResponseEntity.status(status).body(Result.failure(exception.code(),
                technicalMessages.resolve(exception.code(), locale)));
    }

    @ExceptionHandler(InvalidPathException.class)
    ResponseEntity<Result<Void>> handleInvalidPath(Locale locale) {
        return ResponseEntity.badRequest().body(Result.failure("I18N_INVALID_REQUEST",
                technicalMessages.resolve("framework.validation.failed", locale)));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class, InvalidPageQueryException.class})
    ResponseEntity<Result<Void>> handleInvalidRequest(Locale locale) {
        return ResponseEntity.badRequest().body(Result.failure("request.validation_failed",
                technicalMessages.resolve("framework.validation.failed", locale)));
    }
}
