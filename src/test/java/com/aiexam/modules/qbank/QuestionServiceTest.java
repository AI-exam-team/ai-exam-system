package com.aiexam.modules.qbank;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * QuestionService 单元测试：覆盖模糊词拦截、分值一致性校验、状态流转。
 * 不启动 Spring 上下文，使用 Mockito 手动构造被测对象。
 */
class QuestionServiceTest {

    private QuestionRepository questionRepository;
    private RubricItemRepository rubricItemRepository;
    private QuestionService questionService;

    @BeforeEach
    void setUp() {
        questionRepository = mock(QuestionRepository.class);
        rubricItemRepository = mock(RubricItemRepository.class);
        questionService = new QuestionService(questionRepository, rubricItemRepository);
    }

    @Test
    void createQuestion_success_savesDraft() {
        CreateQuestionRequest request = new CreateQuestionRequest(
                Question.QuestionType.SHORT_ANSWER,
                "什么是数据库事务？",
                "一组操作的原子执行单元",
                10,
                List.of(
                        new CreateQuestionRequest.RubricItemRequest("答出概念", 5),
                        new CreateQuestionRequest.RubricItemRequest("给出示例", 5)
                )
        );

        when(questionRepository.save(any(Question.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Question result = questionService.createQuestion(request, "t-1");

        assertEquals(Question.QuestionStatus.DRAFT, result.getStatus());
        assertEquals("t-1", result.getCreatedBy());
        verify(questionRepository).save(any(Question.class));
        verify(rubricItemRepository, org.mockito.Mockito.times(2)).save(any(RubricItem.class));
    }

    @Test
    void createQuestion_vagueDescription_throwsVague() {
        CreateQuestionRequest request = new CreateQuestionRequest(
                Question.QuestionType.SHORT_ANSWER,
                "题干",
                "参考答案",
                10,
                List.of(new CreateQuestionRequest.RubricItemRequest("答出核心概念以及其他合理观点", 10))
        );

        QuestionValidationException ex = assertThrows(QuestionValidationException.class,
                () -> questionService.createQuestion(request, "t-1"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("RUBRIC_DESCRIPTION_VAGUE", ex.getCode());
        verify(questionRepository, never()).save(any(Question.class));
    }

    @Test
    void createQuestion_scoreMismatch_throwsMismatch() {
        CreateQuestionRequest request = new CreateQuestionRequest(
                Question.QuestionType.SHORT_ANSWER,
                "题干",
                "参考答案",
                10,
                List.of(
                        new CreateQuestionRequest.RubricItemRequest("答出概念", 4),
                        new CreateQuestionRequest.RubricItemRequest("给出示例", 4)
                )
        );

        QuestionValidationException ex = assertThrows(QuestionValidationException.class,
                () -> questionService.createQuestion(request, "t-1"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("RUBRIC_SCORE_MISMATCH", ex.getCode());
        verify(questionRepository, never()).save(any(Question.class));
    }

    @Test
    void activate_draftToActive_success() {
        Question question = new Question();
        question.setId("q-1");
        question.setStatus(Question.QuestionStatus.ACTIVE);
        question.setCreatedBy("t-1");
        question.setTotalScore(10);
        question.setType(Question.QuestionType.SHORT_ANSWER);
        question.setStem("题干");
        question.setReferenceAnswer("答案");

        when(questionRepository.activateIfDraft("q-1", "t-1")).thenReturn(1);
        when(questionRepository.findById("q-1")).thenReturn(Optional.of(question));

        Question result = questionService.activate("q-1", "t-1");

        assertEquals(Question.QuestionStatus.ACTIVE, result.getStatus());
        verify(questionRepository).activateIfDraft("q-1", "t-1");
    }

    @Test
    void activate_alreadyActive_throwsConflict() {
        Question question = new Question();
        question.setId("q-1");
        question.setStatus(Question.QuestionStatus.ACTIVE);
        question.setCreatedBy("t-1");

        when(questionRepository.activateIfDraft("q-1", "t-1")).thenReturn(0);
        when(questionRepository.findById("q-1")).thenReturn(Optional.of(question));

        QuestionValidationException ex = assertThrows(QuestionValidationException.class,
                () -> questionService.activate("q-1", "t-1"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("QUESTION_NOT_ACTIVATABLE", ex.getCode());
    }

    @Test
    void activate_notOwner_throwsForbidden() {
        Question question = new Question();
        question.setId("q-1");
        question.setStatus(Question.QuestionStatus.DRAFT);
        question.setCreatedBy("t-2");

        when(questionRepository.activateIfDraft("q-1", "t-1")).thenReturn(0);
        when(questionRepository.findById("q-1")).thenReturn(Optional.of(question));

        QuestionValidationException ex = assertThrows(QuestionValidationException.class,
                () -> questionService.activate("q-1", "t-1"));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        assertEquals("FORBIDDEN", ex.getCode());
    }
}
