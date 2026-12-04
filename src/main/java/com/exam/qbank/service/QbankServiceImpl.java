package com.exam.qbank.service;

import com.exam.qbank.dto.request.QuestionCreateReq;
import com.exam.qbank.dto.request.QuestionUpdateReq;
import com.exam.qbank.dto.response.QuestionResp;
import com.exam.qbank.dto.response.RubricItemResp;
import com.exam.qbank.entity.Question;
import com.exam.qbank.entity.RubricItem;
import com.exam.qbank.entity.enums.QuestionStatus;
import com.exam.qbank.entity.enums.QuestionType;
import com.exam.qbank.exception.BusinessConflictException;
import com.exam.qbank.repository.QuestionRepository;
import com.exam.qbank.repository.RubricItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QbankServiceImpl implements QbankService {
    private final QuestionRepository questionRepo;
    private final RubricItemRepository rubricRepo;

    private static final List<String> BAN_WORDS = List.of("以及", "等等", "酌情", "其他合理");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionResp createQuestion(String creatorSubject, QuestionCreateReq req) {
        //1、校验评分点总和等于题目总分
        int rubricSum = req.getRubric().stream().mapToInt(QuestionCreateReq.RubricItemReq::getScore).sum();
        if(rubricSum != req.getTotalScore()){
            throw new BusinessConflictException("RUBRIC_SCORE_MISMATCH");
        }
        //2、禁用词校验
        for(var ri : req.getRubric()){
            boolean hitBan = BAN_WORDS.stream().anyMatch(ri.getDescription()::contains);
            if(hitBan){
                throw new BusinessConflictException("RUBRIC_DESCRIPTION_VAGUE");
            }
        }

        Question q = new Question();
        q.setType(QuestionType.valueOf(req.getType()));
        q.setStem(req.getStem());
        q.setReferenceAnswer(req.getReferenceAnswer());
        q.setTotalScore(req.getTotalScore());
        q.setStatus(QuestionStatus.DRAFT);
        q.setCreatedBy(creatorSubject);

        List<RubricItem> rubricList = req.getRubric().stream().map(r->{
            RubricItem item = new RubricItem();
            item.setDescription(r.getDescription());
            item.setScore(r.getScore());
            item.setSortOrder(r.getSortOrder());
            return item;
        }).collect(Collectors.toList());
        q.setRubrics(rubricList);
        Question saved = questionRepo.save(q);
        return convertQuestion(saved);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionResp updateQuestion(String creatorSubject, String qId, QuestionUpdateReq req) {
        Question q = questionRepo.findById(qId).orElseThrow();
        //权限：只能修改自己创建的题目
        if(!q.getCreatedBy().equals(creatorSubject)){
            throw new org.springframework.security.access.AccessDeniedException("not owner");
        }
        //ADR‑001锁题规则：题目被任意PUBLISHED试卷引用，禁止修改返回409 QUESTION_ALREADY_USED
        long refCount = questionRepo.countPublishedPaperReferQuestion(qId);
        if(refCount > 0){
            throw new BusinessConflictException("QUESTION_ALREADY_USED");
        }

        //更新rubric，重新执行全套校验
        if(req.getRubric() != null && !req.getRubric().isEmpty()){
            int sum = req.getRubric().stream().mapToInt(QuestionCreateReq.RubricItemReq::getScore).sum();
            if(sum != req.getTotalScore()){
                throw new BusinessConflictException("RUBRIC_SCORE_MISMATCH");
            }
            for(var ri : req.getRubric()){
                boolean hitBan = BAN_WORDS.stream().anyMatch(ri.getDescription()::contains);
                if(hitBan){
                    throw new BusinessConflictException("RUBRIC_DESCRIPTION_VAGUE");
                }
            }
            List<RubricItem> newRubric = req.getRubric().stream().map(r->{
                RubricItem ri = new RubricItem();
                ri.setQuestionId(q.getId());
                ri.setDescription(r.getDescription());
                ri.setScore(r.getScore());
                ri.setSortOrder(r.getSortOrder());
                return ri;
            }).collect(Collectors.toList());
            q.setRubrics(newRubric);
        }

        Optional.ofNullable(req.getType()).ifPresent(t-> q.setType(QuestionType.valueOf(t)));
        Optional.ofNullable(req.getStem()).ifPresent(q::setStem);
        Optional.ofNullable(req.getReferenceAnswer()).ifPresent(q::setReferenceAnswer);
        Optional.ofNullable(req.getTotalScore()).ifPresent(q::setTotalScore);

        Question updated = questionRepo.save(q);
        return convertQuestion(updated);
    }

    @Override
    public List<QuestionResp> listMyQuestion(String creatorSubject, String status) {
        QuestionStatus st = QuestionStatus.valueOf(status);
        List<Question> list = questionRepo.findByCreatedByAndStatus(creatorSubject, st);
        return list.stream().map(this::convertQuestion).collect(Collectors.toList());
    }

    //对象转换工具
    private QuestionResp convertQuestion(Question q){
        QuestionResp resp = new QuestionResp();
        resp.setId(q.getId());
        resp.setType(q.getType());
        resp.setStem(q.getStem());
        resp.setReferenceAnswer(q.getReferenceAnswer());
        resp.setTotalScore(q.getTotalScore());
        resp.setStatus(q.getStatus());
        resp.setCreatedBy(q.getCreatedBy());
        resp.setCreatedAt(q.getCreatedAt());
        List<RubricItemResp> rubricResps = q.getRubrics().stream().map(ri->{
            RubricItemResp rr = new RubricItemResp();
            rr.setId(ri.getId());
            rr.setDescription(ri.getDescription());
            rr.setScore(ri.getScore());
            rr.setSortOrder(ri.getSortOrder());
            return rr;
        }).collect(Collectors.toList());
        resp.setRubric(rubricResps);
        return resp;
    }
}
