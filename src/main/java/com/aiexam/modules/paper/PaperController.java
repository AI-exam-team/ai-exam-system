package com.aiexam.modules.paper;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aiexam.auth.ApiError;
import com.aiexam.auth.JwtAuthenticationFilter;
import com.aiexam.auth.Role;
import com.aiexam.auth.User;

/**
 * T2 鉴权联调占位接口：只验证认证与角色/归属拦截，不实现题目与试卷业务。
 * 归属当前为占位判断（{@link #OTHER_TEACHER_PAPER_ID}），T5 接入 Paper.createdBy 后替换。
 */
@RestController
@RequestMapping("/api/v1/papers")
public class PaperController {

    /** T2 占位：该试卷视为他人所有；真实归属由 T5 查询 Paper.createdBy。 */
    static final String OTHER_TEACHER_PAPER_ID = "paper-owned-by-teacher-2";

    @GetMapping("/{id}")
    public ResponseEntity<?> getPaper(@RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
                                      @PathVariable String id) {
        if (user.role() != Role.TEACHER || isNotOwnedBy(id)) {
            return forbidden();
        }
        return ResponseEntity.ok(Map.of("paperId", id, "createdBy", user.id()));
    }

    @GetMapping("/{id}/answer-sheets")
    public ResponseEntity<?> listAnswerSheets(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @PathVariable String id) {
        if (user.role() != Role.TEACHER || isNotOwnedBy(id)) {
            return forbidden();
        }
        return ResponseEntity.ok(List.of());
    }

    @PostMapping("/{id}/publish")
    public ResponseEntity<?> publish(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @PathVariable String id,
            @RequestBody(required = false) Map<String, Object> body) {
        // 请求体中的 createdBy 等身份字段一律忽略，身份只取自 JWT
        if (user.role() != Role.TEACHER || isNotOwnedBy(id)) {
            return forbidden();
        }
        return ResponseEntity.ok(Map.of("paperId", id, "publishedBy", user.id()));
    }

    private boolean isNotOwnedBy(String paperId) {
        // TODO T5：改为按 Paper.createdBy 查询归属
        return OTHER_TEACHER_PAPER_ID.equals(paperId);
    }

    private ResponseEntity<ApiError> forbidden() {
        return ResponseEntity.status(403).body(new ApiError("FORBIDDEN", "无权访问该资源"));
    }
}
