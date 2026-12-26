package com.aiexam.modules.qbank;

import org.springframework.http.HttpStatus;

/**
 * Paper 生命周期业务异常，复用 QuestionExceptionHandler 的 code + message 映射。
 */
public class PaperValidationException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public PaperValidationException(HttpStatus status, String code, String message) {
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
