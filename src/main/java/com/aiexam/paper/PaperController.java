package com.aiexam.paper;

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
 * T2 鉴权联调用的最小占位接口：只验证认证与角色/归属拦截，不实现题目与试卷业务。
 * 具体业务由 T3～T5 的任务替换本类中的占位返回。
 */
@RestController
@RequestMapping("/api/v1/papers")
public class PaperController {

    @GetMapping("/{id}")
    public ResponseEntity<?> getPaper(@RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
                                      @PathVariable String id) {
        return ResponseEntity.ok(Map.of("paperId", id));
    }

    @GetMapping("/{id}/answer-sheets")
    public ResponseEntity<?> listAnswerSheets(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @PathVariable String id) {
        if (user.role() != Role.TEACHER) {
            return forbidden();
        }
        // TODO 接入 T5 后改为按 Paper.createdBy 查询归属；当前仅用于鉴权联调占位
        if ("paper-owned-by-teacher-2".equals(id)) {
            return forbidden();
        }
        return ResponseEntity.ok(List.of());
    }

    @PostMapping("/{id}/publish")
    public ResponseEntity<?> publish(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @PathVariable String id,
            @RequestBody(required = false) Map<String, Object> body) {
        if (user.role() != Role.TEACHER) {
            return forbidden();
        }
        // 请求体中的 createdBy 等身份字段一律忽略，身份只取自 JWT
        return ResponseEntity.ok(Map.of("paperId", id));
    }

    private ResponseEntity<ApiError> forbidden() {
        return ResponseEntity.status(403).body(new ApiError("FORBIDDEN", "无权访问该资源"));
    }
}
