package com.aiexam.modules.qbank.service.impl;

import com.aiexam.modules.qbank.dto.request.PaperCreateReq;
import com.aiexam.modules.qbank.dto.request.QuestionCreateReq;
import com.aiexam.modules.qbank.dto.request.QuestionUpdateReq;
import com.aiexam.modules.qbank.dto.response.PaperItemResp;
import com.aiexam.modules.qbank.dto.response.PaperResp;
import com.aiexam.modules.qbank.dto.response.QuestionResp;
import com.aiexam.modules.qbank.entity.Paper;
import com.aiexam.modules.qbank.entity.PaperItem;
import com.aiexam.modules.qbank.entity.Question;
import com.aiexam.modules.qbank.entity.enums.QuestionStatus;
import com.aiexam.modules.qbank.exception.BusinessConflictException;
import com.aiexam.modules.qbank.exception.ForbiddenException;
import com.aiexam.modules.qbank.exception.QuestionNotFoundException;
import com.aiexam.modules.qbank.repository.PaperItemRepository; // 👈 新增
import com.aiexam.modules.qbank.repository.PaperRepository;     // 👈 新增
import com.aiexam.modules.qbank.repository.QuestionRepository;
import com.aiexam.modules.qbank.service.QbankService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Profile({"dev", "demo"})
public class QbankServiceImpl implements QbankService {

    private final QuestionRepository questionRepository;
    private final PaperRepository paperRepository;         // 👈 注入
    private final PaperItemRepository paperItemRepository; // 👈 注入

    @Override
    @Transactional
    public QuestionResp activateQuestion(String id, String teacherId) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new QuestionNotFoundException("QUESTION_NOT_FOUND"));
        if (!question.getCreatedBy().equals(teacherId)) {
            throw new ForbiddenException("FORBIDDEN");
        }
        if (QuestionStatus.ACTIVE.equals(question.getStatus())) {
            return toResp(question);
        }
        if (QuestionStatus.ARCHIVED.equals(question.getStatus())) {
            throw new BusinessConflictException("QUESTION_NOT_DRAFT");
        }
        int affectedRows = questionRepository.updateStatusIfDraft(id, QuestionStatus.ACTIVE);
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

    @Override
    public String createQuestion(QuestionCreateReq req, String teacherId) {
        return null; // 占位
    }

    @Override
    public void updateQuestion(String id, QuestionUpdateReq req, String teacherId) {
        // 占位
    }

    // 👇 核心新增：T4 组卷实现（包含快照深拷贝和总分汇总）
    @Override
    @Transactional
    public PaperResp createDraftPaper(String teacherId, PaperCreateReq req) {
        // 1. 校验题目数量 (2-5题)
        if (req.getQuestionIds() == null || req.getQuestionIds().size() < 2 || req.getQuestionIds().size() > 5) {
            throw new BusinessConflictException("PAPER_QUESTION_COUNT_INVALID");
        }

        // 2. 查询并校验所有题目状态
        List<Question> questions = new ArrayList<>();
        int totalScore = 0;
        
        for (String qId : req.getQuestionIds()) {
            Question q = questionRepository.findById(qId)
                    .orElseThrow(() -> new QuestionNotFoundException("QUESTION_NOT_FOUND"));
            if (!QuestionStatus.ACTIVE.equals(q.getStatus())) {
                throw new BusinessConflictException("QUESTION_NOT_ACTIVE"); // 对应你测试里的 409
            }
            questions.add(q);
            totalScore += q.getTotalScore();
        }

        // 3. 创建试卷实体
        Paper paper = new Paper();
        paper.setTitle(req.getTitle());
        paper.setStatus("DRAFT");
        paper.setTotalScore(totalScore);
        paper.setCreatedBy(teacherId);

        // 4. 创建快照子项 (ADR-001 要求)
        List<PaperItem> items = new ArrayList<>();
        int order = 1;
        for (Question q : questions) {
            PaperItem item = new PaperItem();
            item.setPaper(paper); // 关联父级
            item.setQuestionId(q.getId());
            item.setScore(q.getTotalScore());
            item.setSortOrder(order++);
            
            // 深拷贝快照数据
            item.setTypeSnapshot(q.getType().name());
            item.setStemSnapshot(q.getStem());
            item.setReferenceAnswerSnapshot(q.getReferenceAnswer());
            // 这里假设 rubrics 转 JSON 的字符串，如果 q 实体没有提供直接获取 JSON 的方法，可以自己用 Jackson 序列化
            item.setRubricJsonSnapshot("[]"); // 占位，等补全题目 rubric 序列化
            item.setTotalScoreSnapshot(q.getTotalScore());

            items.add(item);
        }
        paper.setItems(items);

        // 5. 同一事务内保存（级联保存 PaperItem）
        Paper savedPaper = paperRepository.save(paper);

        // 6. 转换为响应 DTO
        return toPaperResp(savedPaper);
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

    private PaperResp toPaperResp(Paper p) {
        PaperResp resp = new PaperResp();
        resp.setId(p.getId());
        resp.setTitle(p.getTitle());
        resp.setStatus(p.getStatus());
        resp.setTotalScore(p.getTotalScore());
        resp.setCreatedBy(p.getCreatedBy());
        
        if (p.getItems() != null) {
            List<PaperItemResp> itemResps = new ArrayList<>();
            for (PaperItem item : p.getItems()) {
                PaperItemResp iResp = new PaperItemResp();
                iResp.setQuestionId(item.getQuestionId());
                iResp.setSortOrder(item.getSortOrder());
                iResp.setScore(item.getScore());
                iResp.setTypeSnapshot(item.getTypeSnapshot());
                iResp.setStemSnapshot(item.getStemSnapshot());
                iResp.setReferenceAnswerSnapshot(item.getReferenceAnswerSnapshot());
                iResp.setRubricJsonSnapshot(item.getRubricJsonSnapshot());
                iResp.setTotalScoreSnapshot(item.getTotalScoreSnapshot());
                itemResps.add(iResp);
            }
            resp.setItems(itemResps);
        }
        return resp;
    }
}
