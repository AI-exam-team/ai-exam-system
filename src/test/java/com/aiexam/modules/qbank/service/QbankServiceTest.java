package com.aiexam.modules.qbank.service;

import com.aiexam.modules.qbank.dto.response.QuestionResp;
import com.aiexam.modules.qbank.entity.Question;
import com.aiexam.modules.qbank.entity.enums.QuestionStatus;
import com.aiexam.modules.qbank.entity.enums.QuestionType;
import com.aiexam.modules.qbank.exception.BusinessConflictException;
import com.aiexam.modules.qbank.exception.ForbiddenException;
import com.aiexam.modules.qbank.exception.QuestionNotFoundException;
import com.aiexam.modules.qbank.repository.QuestionRepository;
import com.aiexam.modules.qbank.service.impl.QbankServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDateTime;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class QbankServiceTest {

    @Mock
    private QuestionRepository questionRepository;

    @InjectMocks
    private QbankServiceImpl qbankService;

    /** 辅助构造测试Question实体 */
    private Question buildQuestion(String id, String creator, QuestionStatus status) {
        Question q = new Question();
        q.setId(id);
        q.setCreatedBy(creator);
        q.setStatus(status);
        q.setType(QuestionType.SHORT_ANSWER);
        q.setStem("题干");
        q.setReferenceAnswer("参考答案");
        q.setTotalScore(10);
        q.setCreatedAt(LocalDateTime.now());
        q.setUpdatedAt(LocalDateTime.now());
        return q;
    }

    @Test
    void activateQuestion_notExists_throw404() {
        when(questionRepository.findById(anyString())).thenReturn(Optional.empty());
        assertThrows(QuestionNotFoundException.class, () -> qbankService.activateQuestion("q‑001", "t‑001"));
    }

    @Test
    void activateQuestion_notOwner_throwForbidden() {
        Question q = buildQuestion("q‑001", "t‑creator", QuestionStatus.DRAFT);
        when(questionRepository.findById("q‑001")).thenReturn(Optional.of(q));
        //操作者不是创建人
        assertThrows(ForbiddenException.class, () -> qbankService.activateQuestion("q‑001", "t‑other"));
    }

    @Test
    void activateQuestion_alreadyActive_idempotentReturnResp() {
        Question q = buildQuestion("q‑001", "t‑001", QuestionStatus.ACTIVE);
        when(questionRepository.findById("q‑001")).thenReturn(Optional.of(q));
        QuestionResp resp = qbankService.activateQuestion("q‑001", "t‑001");
        assertNotNull(resp);
        assertEquals(QuestionStatus.ACTIVE, resp.getStatus());
        verify(questionRepository, never()).updateStatusIfDraft(anyString(), any());
    }

    @Test
    void activateQuestion_archived_throwConflict() {
        Question q = buildQuestion("q‑001", "t‑001", QuestionStatus.ARCHIVED);
        when(questionRepository.findById("q‑001")).thenReturn(Optional.of(q));
        BusinessConflictException ex = assertThrows(BusinessConflictException.class,
                () -> qbankService.activateQuestion("q‑001", "t‑001"));
        assertEquals("QUESTION_NOT_DRAFT", ex.getMessage());
    }

    @Test
    void activateQuestion_draft_successUpdate() {
        Question q = buildQuestion("q‑001", "t‑001", QuestionStatus.DRAFT);
        Question after = buildQuestion("q‑001", "t‑001", QuestionStatus.ACTIVE);

        when(questionRepository.findById("q‑001")).thenReturn(Optional.of(q));
        when(questionRepository.updateStatusIfDraft(eq("q‑001"), eq(QuestionStatus.ACTIVE))).thenReturn(1);
        when(questionRepository.findById("q‑001")).thenReturn(Optional.of(after));

        QuestionResp resp = qbankService.activateQuestion("q‑001", "t‑001");
        assertEquals(QuestionStatus.ACTIVE, resp.getStatus());
    }

    @Test
    void activateQuestion_concurrentUpdateZeroRow_thenBecomeActive_returnOk() {
        //条件更新返回0行，重读变成ACTIVE（并发场景）
        Question qDraft = buildQuestion("q‑001", "t‑001", QuestionStatus.DRAFT);
        Question qConcurrentActive = buildQuestion("q‑001", "t‑001", QuestionStatus.ACTIVE);

        when(questionRepository.findById("q‑001")).thenReturn(Optional.of(qDraft));
        when(questionRepository.updateStatusIfDraft(eq("q‑001"), eq(QuestionStatus.ACTIVE))).thenReturn(0);
        when(questionRepository.findById("q‑001")).thenReturn(Optional.of(qConcurrentActive));

        QuestionResp resp = qbankService.activateQuestion("q‑001", "t‑001");
        assertEquals(QuestionStatus.ACTIVE, resp.getStatus());
    }

    @Test
    void activateQuestion_concurrentUpdateZeroRow_thenArchived_throwConflict() {
        Question qDraft = buildQuestion("q‑001", "t‑001", QuestionStatus.DRAFT);
        Question qConcurrentArchived = buildQuestion("q‑001", "t‑001", QuestionStatus.ARCHIVED);

        when(questionRepository.findById("q‑001")).thenReturn(Optional.of(qDraft));
        when(questionRepository.updateStatusIfDraft(eq("q‑001"), eq(QuestionStatus.ACTIVE))).thenReturn(0);
        when(questionRepository.findById("q‑001")).thenReturn(Optional.of(qConcurrentArchived));

        BusinessConflictException ex = assertThrows(BusinessConflictException.class,
                () -> qbankService.activateQuestion("q‑001", "t‑001"));
        assertEquals("QUESTION_NOT_DRAFT", ex.getMessage());
    }
}
