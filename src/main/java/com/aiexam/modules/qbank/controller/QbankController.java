package com.aiexam.modules.qbank.controller;

import com.aiexam.auth.JwtAuthenticationFilter;
import com.aiexam.auth.Role;
import com.aiexam.auth.User;
import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.request.QuestionUpdateReq;
import com.aiexam.modules.qbank.dto.response.QuestionResp;
import com.aiexam.modules.qbank.exception.ForbiddenException;
import com.aiexam.modules.qbank.service.QbankService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.context.annotation.Profile;

@RestController
@RequestMapping("/api/v1/questions")
@Profile({"dev", "demo", "test"}) // 👈 增加 test 环境
public class QbankController {
    private final QbankService qbankService;

    public QbankController(QbankService qbankService) {
        this.qbankService = qbankService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public String createQuestion(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @Valid @RequestBody QuestionCreateReq req) {
        if (!Role.TEACHER.equals(user.role())) {
            throw new ForbiddenException("仅教师可创建题目");
        }
        return qbankService.createQuestion(req, user.id());
    }

    @PutMapping("/{id}")
    public void updateQuestion(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @PathVariable String id,
            @Valid @RequestBody QuestionUpdateReq req) {
        if (!Role.TEACHER.equals(user.role())) {
            throw new ForbiddenException("仅教师可修改题目");
        }
        qbankService.updateQuestion(id, req, user.id());
    }

    @PutMapping("/{id}/activate")
    public QuestionResp activateQuestion(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @PathVariable String id) {
        // 👈 补上角色校验
        if (!Role.TEACHER.equals(user.role())) {
            throw new ForbiddenException("仅教师角色可执行激活");
        }
        return qbankService.activateQuestion(id, user.id());
    }
}
