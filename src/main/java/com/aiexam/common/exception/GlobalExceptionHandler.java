package com.aiexam.common.exception;

import com.aiexam.modules.qbank.exception.BadRequestException;
import com.aiexam.modules.qbank.exception.BusinessConflictException;
import com.aiexam.modules.qbank.exception.ForbiddenException;
import com.aiexam.modules.qbank.exception.QuestionNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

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
                .body(Map.of("code","PAPER_NOT_FOUND","message",e.getMessage()));
    }

    @ExceptionHandler(BusinessConflictException.class)
    public ResponseEntity<Map<String,String>> handleConflict(BusinessConflictException e){
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("code","CONFLICT","message",e.getMessage()));
    }
}
