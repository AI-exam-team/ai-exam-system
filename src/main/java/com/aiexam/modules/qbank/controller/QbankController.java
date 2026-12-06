package com.aiexam.modules.qbank.controller;

import com.aiexam.common.security.JwtAuthenticationFilter;
import com.aiexam.common.security.Role;
import com.aiexam.common.security.User;
import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.request.QuestionUpdateReq;
import com.aiexam.modules.qbank.dto.response.QuestionResp;
import com.aiexam.modules.qbank.exception.ForbiddenException;
import com.aiexam.modules.qbank.service.QbankService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.context.annotation.Profile;

@RestController
@RequestMapping("/api/v1/questions")
@Profile({"dev", "demo"})
public class QbankController {
    private final QbankService qbankService;

    public QbankController(QbankService qbankService) {
        this.qbankService = qbankService;
    }

    @PostMapping("/questions")
    public String createQuestion(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @Valid @RequestBody QuestionCreateReq req) {
        if (!Role.TEACHER.equals(user.role())) {
            throw new ForbiddenException("仅教师可创建题目");
        }
        return qbankService.createQuestion(req, user.userId());
    }

    @PutMapping("/questions/{id}")
    public void updateQuestion(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @PathVariable String id,
            @Valid @RequestBody QuestionUpdateReq req) {
        if (!Role.TEACHER.equals(user.role())) {
            throw new ForbiddenException("仅教师可修改题目");
        }
        qbankService.updateQuestion(id, req, user.userId());
    }

    /**
     * Issue #40 契约提案：题目激活命令
     * PUT /api/v1/questions/{id}/activate
     * 无请求体；返回题目视图QuestionResp
     */
    @PutMapping("/questions/{id}/activate")
    public QuestionResp activateQuestion(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @PathVariable String id) {
        if (!Role.TEACHER.equals(user.role())) {
            throw new ForbiddenException("仅教师角色可执行激活");
        }
        return qbankService.activateQuestion(id, user.userId());
    }
}
