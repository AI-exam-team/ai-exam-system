package com.aiexam.modules.qbank.service.impl;

import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.request.QuestionUpdateReq;
import com.aiexam.modules.qbank.dto.response.QuestionResp;
import com.aiexam.modules.qbank.entity.Question;
import com.aiexam.modules.qbank.entity.enums.QuestionStatus;
import com.aiexam.modules.qbank.exception.BusinessConflictException;
import com.aiexam.modules.qbank.exception.ForbiddenException;
import com.aiexam.modules.qbank.exception.QuestionNotFoundException;
import com.aiexam.modules.qbank.repository.QuestionRepository;
import com.aiexam.modules.qbank.service.QbankService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Profile({"dev", "demo"})
public class QbankServiceImpl implements QbankService {

    private final QuestionRepository questionRepository;

    @Override
    @Transactional
    public QuestionResp activateQuestion(String id, String teacherId) {
        // 1. 先查询题目是否存在
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new QuestionNotFoundException("QUESTION_NOT_FOUND"));
        // 2. 校验：仅创建者本人可激活
        if (!question.getCreatedBy().equals(teacherId)) {
            throw new ForbiddenException("FORBIDDEN");
        }
        // 3. 幂等：已经 ACTIVE 直接返回视图
        if (QuestionStatus.ACTIVE.equals(question.getStatus())) {
            return toResp(question);
        }
        // 4. ARCHIVED 不可激活
        if (QuestionStatus.ARCHIVED.equals(question.getStatus())) {
            throw new BusinessConflictException("QUESTION_NOT_DRAFT");
        }
        // 5. 条件更新：只在 DRAFT 时流转为 ACTIVE，防止竞态
        int affectedRows = questionRepository.updateStatusIfDraft(id, QuestionStatus.ACTIVE);
        if (affectedRows == 0) {
            // 更新失败，重读最新状态
            Question fresh = questionRepository.findById(id)
                    .orElseThrow(() -> new QuestionNotFoundException("QUESTION_NOT_FOUND"));
            if (QuestionStatus.ACTIVE.equals(fresh.getStatus())) {
                return toResp(fresh);
            } else {
                throw new BusinessConflictException("QUESTION_NOT_DRAFT");
            }
        }
        // 更新成功，刷新状态返回
        Question saved = questionRepository.findById(id).orElseThrow();
        return toResp(saved);
    }

    // 修复：补全接口完整参数，移除 ... 占位符
    @Override
    public String createQuestion(QuestionCreateReq req, String teacherId) {
        // T3 createQuestion业务后续实现，当前占位返回null
        return null;
    }

    @Override
    public void updateQuestion(String id, QuestionUpdateReq req, String teacherId) {
        // T3 updateQuestion业务后续实现
    }

    /**
     * 实体转契约要求的 QuestionResp
     */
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
