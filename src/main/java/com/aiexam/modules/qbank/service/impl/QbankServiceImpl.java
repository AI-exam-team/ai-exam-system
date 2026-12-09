package com.aiexam.modules.qbank.service.impl;

import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.request.QuestionUpdateReq;
import com.aiexam.modules.qbank.dto.request.RubricItemReq;
import com.aiexam.modules.qbank.dto.response.QuestionResp;
import com.aiexam.modules.qbank.entity.Question;
import com.aiexam.modules.qbank.entity.enums.QuestionStatus;
import com.aiexam.modules.qbank.entity.enums.QuestionType;
import com.aiexam.modules.qbank.exception.BusinessConflictException;
import com.aiexam.modules.qbank.exception.ForbiddenException;
import com.aiexam.modules.qbank.exception.QuestionNotFoundException;
import com.aiexam.modules.qbank.repository.QuestionRepository;
import com.aiexam.modules.qbank.service.QbankService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QbankServiceImpl implements QbankService {

    private final QuestionRepository questionRepository;

    @Override
    @Transactional
    public String createQuestion(QuestionCreateReq req, String teacherId) {
        // 1. 校验分值
        BigDecimal rubricsSum = req.getRubrics().stream()
                .map(RubricItemReq::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (rubricsSum.compareTo(req.getTotalScore()) != 0) {
            throw new BusinessConflictException("RUBRIC_SCORE_MISMATCH");
        }

        // 2. 校验模糊词
        List<String> vagueWords = List.of("以及", "等等", "酌情", "其他合理");
        for (RubricItemReq item : req.getRubrics()) {
            for (String word : vagueWords) {
                if (item.getDescription() != null && item.getDescription().contains(word)) {
                    throw new BusinessConflictException("RUBRIC_DESCRIPTION_VAGUE");
                }
            }
        }

        // 3. 落库
        Question q = new Question();
        q.setId(UUID.randomUUID().toString());
        q.setType(QuestionType.valueOf(req.getType()));
        q.setStem(req.getContent()); // 假设 content 映射到 stem
        q.setReferenceAnswer("参考答案占位"); 
        q.setTotalScore(req.getTotalScore().intValue());
        q.setStatus(QuestionStatus.DRAFT);
        q.setCreatedBy(teacherId);
        questionRepository.save(q);

        return q.getId();
    }

    @Override
    @Transactional
    public void updateQuestion(String id, QuestionUpdateReq req, String teacherId) {
        Question q = questionRepository.findById(id)
                .orElseThrow(() -> new QuestionNotFoundException("QUESTION_NOT_FOUND"));
        if (!q.getCreatedBy().equals(teacherId)) {
            throw new ForbiddenException("FORBIDDEN");
        }
        q.setStem(req.getContent());
        q.setTotalScore(req.getTotalScore().intValue());
        questionRepository.save(q);
    }

    @Override
    @Transactional
    public QuestionResp activateQuestion(String id, String teacherId) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new QuestionNotFoundException("QUESTION_NOT_FOUND"));

        if (!question.getCreatedBy().equals(teacherId)) {
            throw new ForbiddenException("FORBIDDEN");
        }

        // 👈 修复：锁题规则拦截
        int usedCount = questionRepository.countPublishedPaperReferQuestion(id);
        if (usedCount > 0) {
            throw new BusinessConflictException("QUESTION_ALREADY_USED");
        }

        if (QuestionStatus.ACTIVE.equals(question.getStatus())) {
            return toResp(question);
        }
        if (QuestionStatus.ARCHIVED.equals(question.getStatus())) {
            throw new BusinessConflictException("QUESTION_NOT_DRAFT");
        }

        // 👈 修复：传入 teacherId 兜底
        int affectedRows = questionRepository.updateStatusIfDraft(id, QuestionStatus.ACTIVE, teacherId);
        if (affectedRows == 0) {
            Question fresh = questionRepository.findById(id)
                    .orElseThrow(() -> new QuestionNotFoundException("QUESTION_NOT_FOUND"));
            if (QuestionStatus.ACTIVE.equals(fresh.getStatus())) {
                return toResp(fresh);
            } else {
                throw new BusinessConflictException("QUESTION_NOT_DRAFT");
            }
        }
        Question saved = questionRepository.findById(id).orElseThrow();
        return toResp(saved);
    }

    private QuestionResp toResp(Question q) {
        QuestionResp resp = new QuestionResp();
        resp.setId(q.getId());
        resp.setType(q.getType());
        resp.setStem(q.getStem());
        resp.setReferenceAnswer(q.getReferenceAnswer());
        resp.setTotalScore(q.getTotalScore());
        resp.setStatus(q.getStatus());
        resp.setCreatedAt(q.getCreatedAt());
        resp.setUpdatedAt(q.getUpdatedAt());
        resp.setCreatedBy(q.getCreatedBy());
        return resp;
    }
}
