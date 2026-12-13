package com.aiexam.modules.qbank;

import org.springframework.http.HttpStatus;

/** 题目/评分点业务校验异常，由 GlobalExceptionHandler 统一映射为 code + message。 */
public class QuestionValidationException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public QuestionValidationException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
