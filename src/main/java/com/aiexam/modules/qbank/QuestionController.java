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

@RestController
@RequestMapping("/api/v1/questions")
@Profile({"dev", "demo"})
public class QuestionController {

    private final QuestionService questionService;
    private final RubricItemRepository rubricItemRepository;

    public QuestionController(QuestionService questionService,
                              RubricItemRepository rubricItemRepository) {
        this.questionService = questionService;
        this.rubricItemRepository = rubricItemRepository;
    }

    /** 建题：AC-1（保存成功、状态 DRAFT）、AC-2（模糊词 409）、AC-3（分值不等 409）。 */
    @PostMapping
    public ResponseEntity<?> create(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @Valid @RequestBody CreateQuestionRequest request) {
        if (user.role() != Role.TEACHER) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new com.aiexam.auth.ApiError("FORBIDDEN", "仅教师可建题"));
        }
        Question question = questionService.createQuestion(request, user.id());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(QuestionResponse.of(question, rubricOf(question.getId())));
    }

    /** 激活：DRAFT -> ACTIVE。 */
    @PostMapping("/{id}/activate")
    public ResponseEntity<?> activate(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user,
            @PathVariable String id) {
        if (user.role() != Role.TEACHER) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new com.aiexam.auth.ApiError("FORBIDDEN", "仅教师可激活题目"));
        }
        Question question = questionService.activate(id, user.id());
        return ResponseEntity.ok(QuestionResponse.of(question, rubricOf(question.getId())));
    }

    @GetMapping
    public ResponseEntity<?> listMine(
            @RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user) {
        if (user.role() != Role.TEACHER) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new com.aiexam.auth.ApiError("FORBIDDEN", "仅教师可查看题目"));
        }
        List<Question> questions = questionService.listMine(user.id());
        return ResponseEntity.ok(questions.stream()
                .map(q -> QuestionResponse.of(q, rubricOf(q.getId())))
                .toList());
    }

    private List<RubricItem> rubricOf(String questionId) {
        return rubricItemRepository.findByQuestionIdOrderBySortOrderAsc(questionId);
    }
}
