package com.aiexam.modules.qbank;

import com.aiexam.auth.JwtAuthenticationFilter;
import com.aiexam.auth.Role;
import com.aiexam.auth.User;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/questions")
@Profile({"dev", "demo"})
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @PostMapping
    public ResponseEntity<?> create(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @Valid @RequestBody CreateQuestionRequest request) {
        if (user.role() != Role.TEACHER) {
            return forbidden();
        }
        Question question = questionService.createQuestion(request, user.id());
        List<RubricItem> rubric = questionService.rubricsOf(question.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(QuestionResponse.of(question, rubric));
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<?> activate(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @PathVariable String id) {
        if (user.role() != Role.TEACHER) {
            return forbidden();
        }
        Question question = questionService.activate(id, user.id());
        List<RubricItem> rubric = questionService.rubricsOf(question.getId());
        return ResponseEntity.ok(QuestionResponse.of(question, rubric));
    }

    @GetMapping
    public ResponseEntity<?> listMine(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user) {
        if (user.role() != Role.TEACHER) {
            return forbidden();
        }
        List<Question> questions = questionService.listMine(user.id());
        Map<String, List<RubricItem>> rubricMap = questionService.listMineWithRubrics(user.id());
        return ResponseEntity.ok(questions.stream()
                .map(q -> QuestionResponse.of(q, rubricMap.getOrDefault(q.getId(), List.of())))
                .toList());
    }

    private ResponseEntity<?> forbidden() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new com.aiexam.auth.ApiError("FORBIDDEN", "仅教师可操作题目"));
    }
}
