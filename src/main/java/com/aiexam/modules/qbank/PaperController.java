package com.aiexam.modules.qbank.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.aiexam.auth.ApiError;
import com.aiexam.auth.JwtAuthenticationFilter;
import com.aiexam.auth.Role;
import com.aiexam.auth.User;
import com.aiexam.modules.qbank.dto.request.PaperCreateReq;
import com.aiexam.modules.qbank.dto.response.PaperResp;
import com.aiexam.modules.qbank.service.QbankService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/papers")
public class PaperController {

    private final QbankService qbankService;

    public PaperController(QbankService qbankService) {
        this.qbankService = qbankService;
    }

    /**
     * T4 核心接口：组卷并保存为 DRAFT
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaperResp createDraftPaper(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @Valid @RequestBody PaperCreateReq req) {
        
        if (!Role.TEACHER.equals(user.role())) {
            throw new RuntimeException("仅教师可组卷"); // 建议用你们自定义的 ForbiddenException
        }
        // 调用 Service 层真正的组卷逻辑，将 teacherId 传进去
        return qbankService.createDraftPaper(user.id(), req);
    }

    // ==========================================
    // 以下为 T2 鉴权联调保留的占位接口（可保留）
    // ==========================================

    @GetMapping("/{id}")
    public ResponseEntity<?> getPaper(@RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
                                      @PathVariable String id) {
        if (user.role() != Role.TEACHER) {
            return forbidden();
        }
        return ResponseEntity.ok(Map.of("paperId", id, "createdBy", user.id()));
    }

    @GetMapping("/{id}/answer-sheets")
    public ResponseEntity<?> listAnswerSheets(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @PathVariable String id) {
        if (user.role() != Role.TEACHER) {
            return forbidden();
        }
        return ResponseEntity.ok(List.of());
    }

    // ⚠️ 注意：原来的 /{id}/publish 方法已经被删除，因为发布属于 T5，不在本次 T4 范围内。

    private ResponseEntity<ApiError> forbidden() {
        return ResponseEntity.status(403).body(new ApiError("FORBIDDEN", "无权访问该资源"));
    }
}
