package com.laawe.purchasing.common.exception;

import com.laawe.purchasing.common.constant.ResponseCode;
import com.laawe.purchasing.common.response.GenericApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<GenericApiResponse<Map<String, String>>> handleValidationExceptions(
            MethodArgumentNotValidException ex) {
        return badRequest(ex.getBindingResult().getFieldErrors());
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<GenericApiResponse<Map<String, String>>> handleWebExchangeBindExceptions(
            WebExchangeBindException ex) {
        return badRequest(ex.getBindingResult().getFieldErrors());
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<GenericApiResponse<Object>> handleHandlerMethodValidationExceptions(
            HandlerMethodValidationException ex) {
        log.warn("Method validation failed: {}", ex.getMessage());
        return ResponseEntity
                .status(ResponseCode.BAD_REQUEST.getHttpStatus())
                .body(GenericApiResponse.error(ResponseCode.BAD_REQUEST));
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<GenericApiResponse<Object>> handleBusinessExceptions(BusinessException ex) {
        ResponseCode responseCode = ex.getResponseCode();

        return ResponseEntity
                .status(responseCode.getHttpStatus())
                .body(GenericApiResponse.error(responseCode));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<GenericApiResponse<Object>> handleAllOtherExceptions(Exception ex) {
        log.error("Unhandled exception", ex);

        return ResponseEntity
                .status(ResponseCode.INTERNAL_SERVER_ERROR.getHttpStatus())
                .body(GenericApiResponse.error(ResponseCode.INTERNAL_SERVER_ERROR));
    }

    private ResponseEntity<GenericApiResponse<Map<String, String>>> badRequest(
            java.util.List<FieldError> fieldErrors) {
        Map<String, String> errors = new HashMap<>();
        for (FieldError error : fieldErrors) {
            errors.put(error.getField(), error.getDefaultMessage());
        }

        return ResponseEntity
                .status(ResponseCode.BAD_REQUEST.getHttpStatus())
                .body(GenericApiResponse.error(ResponseCode.BAD_REQUEST, errors));
    }
}
