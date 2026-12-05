package com.aiexam.modules.qbank.service;

import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.request.RubricItemReq;
import com.aiexam.modules.qbank.exception.BadRequestException;
import com.aiexam.modules.qbank.exception.BusinessConflictException;
import com.aiexam.modules.qbank.exception.QuestionNotFoundException;
import com.aiexam.modules.qbank.service.impl.QbankServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class QbankServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private TransactionTemplate transactionTemplate;

    @InjectMocks
    private QbankServiceImpl qbankService;

    @Test
    void createQuestion_rubricEmpty_throwConflict() {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setTitle("题");
        req.setTotalScore(new BigDecimal("10"));
        req.setRubrics(List.of());

        assertThrows(BusinessConflictException.class, () -> qbankService.createQuestion(req));
    }

    @Test
    void createQuestion_scoreMismatch_throwConflict() {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setTitle("题");
        req.setTotalScore(new BigDecimal("10"));
        RubricItemReq item = new RubricItemReq();
        item.setDescription("评分点");
        item.setScore(new BigDecimal("5"));
        req.setRubrics(List.of(item));

        assertThrows(BusinessConflictException.class, () -> qbankService.createQuestion(req));
    }

    @Test
    void createQuestion_negativeScore_throwBadRequest() {
        QuestionCreateReq req = new QuestionCreateReq();
        req.setTitle("题");
        req.setTotalScore(new BigDecimal("10"));
        RubricItemReq item = new RubricItemReq();
        item.setDescription("评分点");
        item.setScore(new BigDecimal("-1"));
        req.setRubrics(List.of(item));

        assertThrows(BadRequestException.class, () -> qbankService.createQuestion(req));
    }

    @Test
    void activateQuestion_notExists_throwNotFound() {
        when(jdbcTemplate.queryForObject(anyString(), eq(String.class), anyString())).thenReturn(null);
        assertThrows(QuestionNotFoundException.class, () -> qbankService.activateQuestion("q-xxx"));
    }

    @Test
    void activateQuestion_notDraft_throwConflict() {
        when(jdbcTemplate.queryForObject("SELECT status FROM questions WHERE id = ?", String.class, "q1"))
                .thenReturn("ACTIVE");
        assertThrows(BusinessConflictException.class, () -> qbankService.activateQuestion("q1"));
    }
}
