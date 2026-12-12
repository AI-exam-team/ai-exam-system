package com.aiexam.modules.qbank;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Profile({"dev", "demo"})
public class QuestionService {

    /** 不可判定表述禁用词（FR-3 / contract-v0.1 §2.2 锁定规则 2）。 */
    private static final String[] VAGUE_WORDS = {"以及", "等等", "酌情", "其他合理"};

    private final QuestionRepository questionRepository;
    private final RubricItemRepository rubricItemRepository;

    public QuestionService(QuestionRepository questionRepository,
                           RubricItemRepository rubricItemRepository) {
        this.questionRepository = questionRepository;
        this.rubricItemRepository = rubricItemRepository;
    }

    @Transactional
    public Question createQuestion(CreateQuestionRequest request, String teacherId) {
        // 1. 评分点描述模糊词拦截 -> 409 RUBRIC_DESCRIPTION_VAGUE（AC-2）
        for (CreateQuestionRequest.RubricItemRequest item : request.rubric()) {
            for (String word : VAGUE_WORDS) {
                if (item.description().contains(word)) {
                    throw new QuestionValidationException(
                            HttpStatus.CONFLICT, "RUBRIC_DESCRIPTION_VAGUE",
                            "评分点描述包含不可判定表述，请改写为可判定的单一要点");
                }
            }
        }

        // 2. 分值一致性校验 -> 409 RUBRIC_SCORE_MISMATCH（AC-3）
        int rubricSum = request.rubric().stream().mapToInt(CreateQuestionRequest.RubricItemRequest::score).sum();
        if (rubricSum != request.totalScore().intValue()) {
            throw new QuestionValidationException(
                    HttpStatus.CONFLICT, "RUBRIC_SCORE_MISMATCH",
                    "评分点分值之和与题目总分不一致");
        }

        // 3. 落库：题目 + 评分点，状态默认 DRAFT（AC-1）
        Question question = new Question();
        question.setId(java.util.UUID.randomUUID().toString());
        question.setType(request.type());
        question.setStem(request.stem());
        question.setReferenceAnswer(request.referenceAnswer());
        question.setTotalScore(request.totalScore());
        question.setStatus(Question.QuestionStatus.DRAFT);
        question.setCreatedBy(teacherId);
        question = questionRepository.save(question);

        int order = 1;
        for (CreateQuestionRequest.RubricItemRequest item : request.rubric()) {
            RubricItem rubric = new RubricItem();
            rubric.setId(java.util.UUID.randomUUID().toString());
            rubric.setQuestionId(question.getId());
            rubric.setDescription(item.description());
            rubric.setScore(item.score());
            rubric.setSortOrder(order++);
            rubricItemRepository.save(rubric);
        }

        return question;
    }

    @Transactional
    public Question activate(String questionId, String teacherId) {
        // ADR-005 §5：状态流转用条件更新，避免先查后写（并发安全）。
        int updated = questionRepository.activateIfDraft(questionId, teacherId);
        if (updated == 1) {
            return questionRepository.findById(questionId).orElseThrow();
        }
        // 未命中：区分 404 / 403 / 409
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new QuestionValidationException(
                        HttpStatus.NOT_FOUND, "QUESTION_NOT_FOUND", "题目不存在"));
        if (!question.getCreatedBy().equals(teacherId)) {
            throw new QuestionValidationException(
                    HttpStatus.FORBIDDEN, "FORBIDDEN", "无权操作该题目");
        }
        throw new QuestionValidationException(
                HttpStatus.CONFLICT, "QUESTION_NOT_ACTIVATABLE", "仅 DRAFT 状态的题目可激活");
    }

    @Transactional(readOnly = true)
    public List<Question> listMine(String teacherId) {
        return questionRepository.findByCreatedBy(teacherId);
    }

    @Transactional(readOnly = true)
    public List<RubricItem> rubricsOf(String questionId) {
        return rubricItemRepository.findByQuestionIdOrderBySortOrderAsc(questionId);
    }

    @Transactional(readOnly = true)
    public Map<String, List<RubricItem>> listMineWithRubrics(String teacherId) {
        List<Question> questions = questionRepository.findByCreatedBy(teacherId);
        List<String> ids = questions.stream().map(Question::getId).toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        List<RubricItem> all = rubricItemRepository.findByQuestionIdInOrderBySortOrderAsc(ids);
        return all.stream().collect(Collectors.groupingBy(RubricItem::getQuestionId));
    }
}
