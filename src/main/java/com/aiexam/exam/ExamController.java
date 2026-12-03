package com.aiexam.exam;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aiexam.auth.JwtAuthenticationFilter;
import com.aiexam.auth.User;

/**
 * T2 跨模块鉴权联调用的最小占位接口，业务由 T6 实现。
 */
@RestController
@RequestMapping("/api/v1/exams")
public class ExamController {

    @GetMapping("/{paperId}")
    public ResponseEntity<?> enterExam(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @PathVariable String paperId) {
        return ResponseEntity.ok(Map.of("paperId", paperId));
    }
}
