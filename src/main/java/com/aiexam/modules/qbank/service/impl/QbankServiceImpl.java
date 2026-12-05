package com.aiexam.modules.qbank.service.impl;

import com.aiexam.modules.qbank.dto.response.QuestionResp;
import com.aiexam.modules.qbank.entity.Question;
import com.aiexam.modules.qbank.entity.enums.QuestionStatus;
import com.aiexam.modules.qbank.exception.BusinessConflictException;
import com.aiexam.modules.qbank.exception.ForbiddenException;
import com.aiexam.modules.qbank.exception.QuestionNotFoundException;
import com.aiexam.modules.qbank.repository.QuestionRepository;
import com.aiexam.modules.qbank.service.QbankService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QbankServiceImpl implements QbankService {

    private final QuestionRepository questionRepository;

    // 手写构造函数，不依赖lombok @RequiredArgsConstructor
    public QbankServiceImpl(QuestionRepository questionRepository) {
        this.questionRepository = questionRepository;
    }

    @Override
    @Transactional
    public QuestionResp activateQuestion(String id, String teacherId) {
        //1.题目不存在
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new QuestionNotFoundException("QUESTION_NOT_FOUND"));

        //2.校验创建人
        if (!question.getCreatedBy().equals(teacherId)) {
            throw new ForbiddenException("FORBIDDEN");
        }

        //3.已是ACTIVE，幂等直接返回
        if (QuestionStatus.ACTIVE.equals(question.getStatus())) {
            return toResp(question);
        }

        //4.归档不能激活
        if (QuestionStatus.ARCHIVED.equals(question.getStatus())) {
            throw new BusinessConflictException("QUESTION_NOT_DRAFT");
        }

        //5.条件更新：仅DRAFT更新为ACTIVE，防止先查后写竞态
        int affectedRows = questionRepository.updateStatusIfDraft(id, QuestionStatus.ACTIVE);
        if (affectedRows == 0) {
            // 更新0行，重读状态
            Question fresh = questionRepository.findById(id)
                    .orElseThrow(() -> new QuestionNotFoundException("QUESTION_NOT_FOUND"));
            if (QuestionStatus.ACTIVE.equals(fresh.getStatus())) {
                return toResp(fresh);
            } else {
                throw new BusinessConflictException("QUESTION_NOT_DRAFT");
            }
        }

        // 更新成功，读取最新实体返回
        Question saved = questionRepository.findById(id).orElseThrow();
        return toResp(saved);
    }

    @Override
    public String createQuestion(com.aiexam.modules.qbank.dto.request.QuestionCreateReq req, String teacherId) {
        // T3其他业务待实现
        return null;
    }

    @Override
    public void updateQuestion(String id, com.aiexam.modules.qbank.dto.request.QuestionUpdateReq req, String teacherId) {
        // T3其他业务待实现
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
