package com.aiexam.modules.qbank.controller;

import com.aiexam.common.security.JwtAuthenticationFilter;
import com.aiexam.common.security.Role;
import com.aiexam.common.security.User;
import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.request.QuestionUpdateReq;
import com.aiexam.modules.qbank.exception.ForbiddenException;
import com.aiexam.modules.qbank.service.QbankService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/qbank")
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
        return qbankService.createQuestion(req);
    }

    @PutMapping("/questions/{id}")
    public void updateQuestion(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @PathVariable String id,
            @Valid @RequestBody QuestionUpdateReq req) {
        if (!Role.TEACHER.equals(user.role())) {
            throw new ForbiddenException("仅教师可修改题目");
        }
        qbankService.updateQuestion(id, req);
    }

    @PostMapping("/questions/{id}/activate")
    public void activateQuestion(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @PathVariable String id) {
        if (!Role.TEACHER.equals(user.role())) {
            throw new ForbiddenException("仅教师可激活题目");
        }
        qbankService.activateQuestion(id);
    }
}
