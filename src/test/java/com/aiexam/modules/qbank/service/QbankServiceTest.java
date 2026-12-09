package com.aiexam.modules.qbank.service;

import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.request.RubricItemReq;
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
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class QbankServiceTest {

    @Mock
    private QuestionRepository questionRepository;

    @InjectMocks
    private QbankServiceImpl qbankService;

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
    void createQuestion_scoreMismatch_throwsException() {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setTotalScore(new BigDecimal("10"));
        RubricItemReq item = new RubricItemReq();
        item.setScore(new BigDecimal("5"));
        req.setRubrics(List.of(item));

        assertThrows(BusinessConflictException.class, () -> qbankService.createQuestion(req, "t1"));
    }

    @Test
    void createQuestion_vagueWord_throwsException() {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setTotalScore(new BigDecimal("10"));
        RubricItemReq item = new RubricItemReq();
        item.setScore(new BigDecimal("10"));
        item.setDescription("包含以及其他合理表述");
        req.setRubrics(List.of(item));

        assertThrows(BusinessConflictException.class, () -> qbankService.createQuestion(req, "t1"));
    }

    @Test
    void activateQuestion_paperPublished_throwsException() {
        Question q = buildQuestion("q-001", "t1", QuestionStatus.DRAFT);
        when(questionRepository.findById("q-001")).thenReturn(Optional.of(q));
        when(questionRepository.countPublishedPaperReferQuestion("q-001")).thenReturn(1);

        assertThrows(BusinessConflictException.class, () -> qbankService.activateQuestion("q-001", "t1"));
    }

    @Test
    void activateQuestion_notExists_throw404() {
        when(questionRepository.findById(anyString())).thenReturn(Optional.empty());
        assertThrows(QuestionNotFoundException.class, () -> qbankService.activateQuestion("q-001", "t-001"));
    }

    @Test
    void activateQuestion_notOwner_throwForbidden() {
        Question q = buildQuestion("q-001", "t-creator", QuestionStatus.DRAFT);
        when(questionRepository.findById("q-001")).thenReturn(Optional.of(q));
        assertThrows(ForbiddenException.class, () -> qbankService.activateQuestion("q-001", "t-other"));
    }

    @Test
    void activateQuestion_draft_successUpdate() {
        Question q = buildQuestion("q-001", "t-001", QuestionStatus.DRAFT);
        Question after = buildQuestion("q-001", "t-001", QuestionStatus.ACTIVE);

        when(questionRepository.findById("q-001")).thenReturn(Optional.of(q));
        when(questionRepository.countPublishedPaperReferQuestion("q-001")).thenReturn(0);
        when(questionRepository.updateStatusIfDraft(eq("q-001"), eq(QuestionStatus.ACTIVE), eq("t-001"))).thenReturn(1);
        when(questionRepository.findById("q-001")).thenReturn(Optional.of(after));

        QuestionResp resp = qbankService.activateQuestion("q-001", "t-001");
        assertEquals(QuestionStatus.ACTIVE, resp.getStatus());
    }
}
