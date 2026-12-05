package com.aiexam.modules.qbank.service.impl;

import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.request.QuestionUpdateReq;
import com.aiexam.modules.qbank.dto.request.RubricItemReq;
import com.aiexam.modules.qbank.exception.BadRequestException;
import com.aiexam.modules.qbank.exception.BusinessConflictException;
import com.aiexam.modules.qbank.exception.QuestionNotFoundException;
import com.aiexam.modules.qbank.service.QbankService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallbackWithoutResult;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class QbankServiceImpl implements QbankService {

    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;

    public QbankServiceImpl(JdbcTemplate jdbcTemplate, TransactionTemplate transactionTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public String createQuestion(QuestionCreateReq req) {
        // FR-2：至少一条评分点
        if (req.getRubrics() == null || req.getRubrics().isEmpty()) {
            throw new BusinessConflictException("题目必须至少包含一条评分点");
        }
        BigDecimal rubricSum = sumRubricScore(req.getRubrics());
        if (rubricSum.compareTo(req.getTotalScore()) != 0) {
            throw new BusinessConflictException("评分点总分与题目总分不一致");
        }
        // 简单校验分值不能负
        for (RubricItemReq item : req.getRubrics()) {
            if (item.getScore().compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException("评分分值不能为负数");
            }
        }

        String qid = UUID.randomUUID().toString();
        final String questionId = qid;
        transactionTemplate.execute(new TransactionCallbackWithoutResult() {
            @Override
            protected void doInTransactionWithoutResult(TransactionStatus status) {
                // 插入题目，初始状态 DRAFT
                jdbcTemplate.update("""
                                INSERT INTO questions(id, title, content, total_score, type, sort_order, status)
                                VALUES (?, ?, ?, ?, ?, ?, ?)
                                """,
                        questionId,
                        req.getTitle(),
                        req.getContent(),
                        req.getTotalScore(),
                        req.getType(),
                        req.getOrder(),
                        "DRAFT");
                // 批量插入评分点，绑定 question_id
                for (RubricItemReq r : req.getRubrics()) {
                    jdbcTemplate.update("""
                                    INSERT INTO rubric_items(id, question_id, description, score, sort_order)
                                    VALUES (?, ?, ?, ?, ?)
                                    """,
                            UUID.randomUUID().toString(),
                            questionId,
                            r.getDescription(),
                            r.getScore(),
                            r.getOrder());
                }
            }
        });
        return qid;
    }

    @Override
    public void updateQuestion(String id, QuestionUpdateReq req) {
        // 先查题目是否存在
        Integer exist = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM questions WHERE id = ?", Integer.class, id);
        if (exist == null || exist == 0) {
            throw new QuestionNotFoundException("题目不存在");
        }

        // 如果传入 rubric 列表，校验总分一致性
        if (req.getRubrics() != null && !req.getRubrics().isEmpty()) {
            BigDecimal rubricSum = sumRubricScore(req.getRubrics());
            if (rubricSum.compareTo(req.getTotalScore()) != 0) {
                throw new BusinessConflictException("更新后评分点总分和题目总分不一致");
            }
            for (RubricItemReq item : req.getRubrics()) {
                if (item.getScore().compareTo(BigDecimal.ZERO) < 0) {
                    throw new BadRequestException("评分分值不能为负数");
                }
            }
            // 事务：删除旧评分点 + 插入新评分点 + 更新题目
            transactionTemplate.execute(new TransactionCallbackWithoutResult() {
                @Override
                protected void doInTransactionWithoutResult(TransactionStatus status) {
                    updateQuestionBase(id, req);
                    jdbcTemplate.update("DELETE FROM rubric_items WHERE question_id = ?", id);
                    for (RubricItemReq r : req.getRubrics()) {
                        jdbcTemplate.update("""
                                        INSERT INTO rubric_items(id, question_id, description, score, sort_order)
                                        VALUES (?, ?, ?, ?, ?)
                                        """,
                                UUID.randomUUID().toString(),
                                id,
                                r.getDescription(),
                                r.getScore(),
                                r.getOrder());
                    }
                }
            });
        } else {
            // 不传 rubric：只更新题目基础信息，保留原有评分点
            updateQuestionBase(id, req);
        }
    }

    @Override
    public void activateQuestion(String id) {
        String status = jdbcTemplate.queryForObject("SELECT status FROM questions WHERE id = ?", String.class, id);
        if (status == null) {
            throw new QuestionNotFoundException("题目不存在");
        }
        if (!"DRAFT".equals(status)) {
            throw new BusinessConflictException("仅草稿状态题目可以激活为 ACTIVE");
        }
        jdbcTemplate.update("UPDATE questions SET status = ? WHERE id = ?", "ACTIVE", id);
    }

    private BigDecimal sumRubricScore(java.util.List<RubricItemReq> rubrics) {
        return rubrics.stream()
                .map(RubricItemReq::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void updateQuestionBase(String id, QuestionUpdateReq req) {
        jdbcTemplate.update("""
                        UPDATE questions
                        SET title = ?, content = ?, total_score = ?, type = ?, sort_order = ?
                        WHERE id = ?
                        """,
                req.getTitle(),
                req.getContent(),
                req.getTotalScore(),
                req.getType(),
                req.getOrder(),
                id);
    }
}
