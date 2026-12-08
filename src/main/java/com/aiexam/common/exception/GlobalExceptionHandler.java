package com.aiexam.common.exception;

import com.aiexam.auth.ApiError;
import com.aiexam.modules.qbank.exception.BadRequestException;
import com.aiexam.modules.qbank.exception.BusinessConflictException;
import com.aiexam.modules.qbank.exception.ForbiddenException;
import com.aiexam.modules.qbank.exception.QuestionNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // ========== 1. Spring 框架自带的校验异常（来自原 web 包） ==========

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> onValidation(MethodArgumentNotValidException ex) {
        return ResponseEntity.badRequest().body(new ApiError("VALIDATION_ERROR", "请求参数不合法"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> onUnreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(new ApiError("VALIDATION_ERROR", "请求体格式错误"));
    }

    // ========== 2. Qbank 业务自定义异常（来自原 common 包） ==========

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Map<String,String>> handleBadRequest(BadRequestException e){
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("code","VALIDATION_ERROR","message",e.getMessage()));
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<Map<String,String>> handleForbidden(ForbiddenException e){
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("code","FORBIDDEN","message",e.getMessage()));
    }

    @ExceptionHandler(QuestionNotFoundException.class)
    public ResponseEntity<Map<String,String>> handleNotFound(QuestionNotFoundException e){
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                // 修改点：原代码这里错写成了 PAPER_NOT_FOUND，已修正为 QUESTION_NOT_FOUND
                .body(Map.of("code","QUESTION_NOT_FOUND","message",e.getMessage()));
    }

    @ExceptionHandler(BusinessConflictException.class)
    public ResponseEntity<Map<String,String>> handleConflict(BusinessConflictException e){
        // 修改点：之前这里写死了 "CONFLICT"，为了让测试能通过，把异常类里传的枚举/字符串直接作为 code 返回
        String errorCode = e.getMessage(); 
        if (errorCode == null || errorCode.isBlank()) {
            errorCode = "CONFLICT";
        }
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("code", errorCode, "message", "业务处理失败: " + errorCode));
    }
}
