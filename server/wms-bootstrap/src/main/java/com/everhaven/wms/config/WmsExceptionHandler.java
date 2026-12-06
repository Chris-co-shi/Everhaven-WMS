package com.everhaven.wms.config;

import com.everhaven.core.entity.Result;
import com.everhaven.i18n.resolver.I18nMessageResolver;
import com.everhaven.wms.common.error.WmsException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Locale;

/**
 * Mini Auth HTTP 异常适配器。
 *
 * <p>异常继续使用真实 HTTP 状态码，同时响应体统一为 {@link Result}。
 * 业务 ErrorCode 仅保留稳定 Key；HTTP 边界按请求 Locale 查询 Auth 自有译文。
 * 数据库不可用时解析失败向上传播，不回退为单一中文。</p>
 */
@RestControllerAdvice(basePackages = "io.github.chrisshi.mom.auth.controller")
@RequiredArgsConstructor
public class WmsExceptionHandler {
    private final I18nMessageResolver messages;


    /**
     * 根据请求 Locale 解析业务错误，不改机器错误码。
     */
    @ExceptionHandler(WmsException.class)
    ResponseEntity<Result<Void>> handleAuthException(WmsException exception, Locale locale) {
        return ResponseEntity.status(HttpStatus.OK).body(Result.failure(exception.errorCode().code(),
                messages.resolve(exception.errorCode().messageKey(), locale)));
    }

//    @ExceptionHandler(MethodArgumentNotValidException.class)
//    ResponseEntity<Result<List<FieldErrorResponse>>> handleBodyValidation(MethodArgumentNotValidException exception,
//                                                                          Locale locale) {
//        List<FieldErrorResponse> fieldErrors = exception.getBindingResult().getFieldErrors().stream()
//                .map(error -> toFieldError(error, locale))
//                .toList();
//        return ResponseEntity.badRequest().body(
//                Result.failure("request.validation_failed", messages.resolve("framework.validation.failed", locale), fieldErrors)
//        );
//    }
//
//    @ExceptionHandler(HandlerMethodValidationException.class)
//    ResponseEntity<Result<List<FieldErrorResponse>>> handleMethodValidation(HandlerMethodValidationException exception,
//                                                                            Locale locale) {
//        List<FieldErrorResponse> fieldErrors = exception.getAllErrors().stream()
//                .map(error -> toMethodFieldError(error, locale))
//                .toList();
//        return ResponseEntity.badRequest().body(
//                Result.failure("request.validation_failed", messages.resolve("framework.validation.failed", locale), fieldErrors)
//        );
//    }


//    private static HttpStatus statusOf(ErrorCode errorCode) {
//        return switch (errorCode) {
//            case INVALID_CREDENTIALS -> HttpStatus.UNAUTHORIZED;
//            case ACCOUNT_DISABLED -> HttpStatus.FORBIDDEN;
//            case RELATION_SELECTION_TOO_LARGE, CURRENT_PASSWORD_INVALID, RESOURCE_INVALID_CODE -> HttpStatus.BAD_REQUEST;
//            case RESOURCE_NOT_FOUND -> HttpStatus.NOT_FOUND;
//            case USERNAME_CONFLICT, ROLE_CODE_CONFLICT, PERMISSION_CODE_CONFLICT, RESOURCE_CODE_CONFLICT, RESOURCE_DISABLED,
//                 ROLE_DISABLED, PERMISSION_DISABLED, RESOURCE_REFERENCED,
//                 OPTIMISTIC_LOCK_CONFLICT -> HttpStatus.CONFLICT;
//            case AUTHENTICATION_SERVICE_UNAVAILABLE, TOKEN_STORE_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
//        };
//    }
}
