package com.aiexam.modules.qbank;

import com.aiexam.auth.ApiError;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** qbank 业务异常映射：仅 dev/demo 注册，避免默认 profile 缺少依赖导致上下文失败。 */
@RestControllerAdvice(basePackages = "com.aiexam.modules.qbank")
@Profile({"dev", "demo"})
public class QuestionExceptionHandler {

    @ExceptionHandler(QuestionValidationException.class)
    public ResponseEntity<ApiError> onValidation(QuestionValidationException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(new ApiError(ex.getCode(), ex.getMessage()));
    }

    @ExceptionHandler(PaperValidationException.class)
    public ResponseEntity<ApiError> onPaperValidation(PaperValidationException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(new ApiError(ex.getCode(), ex.getMessage()));
    }
}
