package com.aiexam.modules.qbank;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Paper 生命周期受控命令 + 只读查询实现（ADR-004）。
 * 只实现内部端口，不暴露 Controller；快照冻结语义见 ADR-001（组卷时已存基线，
 * 发布仅做状态迁移，T14 最小实现不新增快照写）。
 */
@Service
@Profile({"dev", "demo"})
public class PaperLifecycleService implements PaperLifecyclePort, PaperDueQueryPort, PaperQueryPort {

    private final PaperRepository paperRepository;
    private final PaperItemRepository paperItemRepository;

    public PaperLifecycleService(PaperRepository paperRepository,
                                 PaperItemRepository paperItemRepository) {
        this.paperRepository = paperRepository;
        this.paperItemRepository = paperItemRepository;
    }

    @Override
    @Transactional
    public PaperForExam markPublished(String paperId, String teacherId,
                                      LocalDateTime startAt, LocalDateTime endAt,
                                      LocalDateTime publishedAt) {
        Paper paper = paperRepository.findById(paperId).orElse(null);
        if (paper == null) {
            throw new PaperValidationException(
                    HttpStatus.NOT_FOUND, "PAPER_NOT_FOUND", "试卷不存在");
        }
        // 1. 归属校验（403）
        if (!paper.getCreatedBy().equals(teacherId)) {
            throw new PaperValidationException(
                    HttpStatus.FORBIDDEN, "FORBIDDEN", "无权发布该试卷");
        }
        // 2. 状态校验（409 PAPER_NOT_DRAFT）
        if (paper.getStatus() != Paper.PaperStatus.DRAFT) {
            throw new PaperValidationException(
                    HttpStatus.CONFLICT, "PAPER_NOT_DRAFT", "仅草稿状态的试卷可发布");
        }
        // 3. items 非空（409 EMPTY_PAPER）
        List<PaperItem> items = paperItemRepository.findByPaperIdOrderBySortOrderAsc(paperId);
        if (items == null || items.isEmpty()) {
            throw new PaperValidationException(
                    HttpStatus.CONFLICT, "EMPTY_PAPER", "试卷未包含任何题目");
        }
        // 4. 总分核对（409 PAPER_SCORE_MISMATCH）
        int sum = items.stream().mapToInt(PaperItem::getScore).sum();
        if (paper.getTotalScore() == null || paper.getTotalScore() != sum) {
            throw new PaperValidationException(
                    HttpStatus.CONFLICT, "PAPER_SCORE_MISMATCH", "试卷总分与各题分值之和不一致");
        }
        // 5. 时间窗口校验（409 INVALID_EXAM_WINDOW）；统一用 publishedAt 作为“当前时间”基准，避免双时钟源
        if (publishedAt == null || startAt == null || endAt == null
                || !startAt.isBefore(endAt)
                || !endAt.isAfter(publishedAt)) {
            throw new PaperValidationException(
                    HttpStatus.CONFLICT, "INVALID_EXAM_WINDOW", "考试时间窗口无效或已过期");
        }
        // 6. 条件更新写入状态与窗口（AC-B3：WHERE status='DRAFT'，影响 0 行即并发/重复发布）
        int updated = paperRepository.publishIfDraft(
                paperId, startAt, endAt, publishedAt,
                Paper.PaperStatus.DRAFT, Paper.PaperStatus.PUBLISHED);
        if (updated == 0) {
            throw new PaperValidationException(
                    HttpStatus.CONFLICT, "PAPER_NOT_DRAFT", "仅草稿状态的试卷可发布");
        }

        // 不修改受管实体，直接用参数 + 读取到的元数据组装返回，避免脏检查再发一条无 WHERE status 的 UPDATE
        return toPublishedPaperForExam(paper, items, startAt, endAt, publishedAt);
    }

    @Override
    @Transactional
    public void markClosed(String paperId) {
        Paper paper = paperRepository.findById(paperId).orElse(null);
        if (paper == null) {
            throw new PaperValidationException(
                    HttpStatus.NOT_FOUND, "PAPER_NOT_FOUND", "试卷不存在");
        }
        // 已是 CLOSED：幂等成功（ADR-004 §1）
        if (paper.getStatus() == Paper.PaperStatus.CLOSED) {
            return;
        }
        // 非 PUBLISHED（即 DRAFT）不可关闭（AC-B3 签名表登记码 PAPER_NOT_PUBLISHED）
        if (paper.getStatus() != Paper.PaperStatus.PUBLISHED) {
            throw new PaperValidationException(
                    HttpStatus.CONFLICT, "PAPER_NOT_PUBLISHED", "仅已发布试卷可关闭");
        }
        // 条件更新：仅当仍为 PUBLISHED 时迁移到 CLOSED（并发/重复关闭由影响行数兜底）
        int updated = paperRepository.closeIfPublished(
                paperId, Paper.PaperStatus.PUBLISHED, Paper.PaperStatus.CLOSED);
        if (updated == 0) {
            // 期间被并发关闭为 CLOSED → 幂等成功
            return;
        }
        // 不修改受管实体，条件更新已落库，无需回写 paper 状态
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaperDue> findDuePapers(LocalDateTime now) {
        return paperRepository.findByStatusAndEndAtLessThanEqual(Paper.PaperStatus.PUBLISHED, now)
                .stream()
                .map(p -> new PaperDue(p.getId(), p.getEndAt()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PaperForExam getPaperSnapshot(String paperId) {
        Paper paper = paperRepository.findById(paperId).orElse(null);
        if (paper == null) {
            throw new PaperValidationException(
                    HttpStatus.NOT_FOUND, "PAPER_NOT_FOUND", "试卷不存在");
        }
        List<PaperItem> items = paperItemRepository.findByPaperIdOrderBySortOrderAsc(paperId);
        return toPaperForExam(paper, items == null ? List.of() : items);
    }

    private PaperForExam toPaperForExam(Paper paper, List<PaperItem> items) {
        List<PaperForExam.Item> itemList = items.stream()
                .map(i -> new PaperForExam.Item(
                        i.getQuestionId(),
                        i.getSortOrder(),
                        i.getScore(),
                        i.getTypeSnapshot(),
                        i.getStemSnapshot()))
                .toList();
        return new PaperForExam(
                paper.getId(),
                paper.getTitle(),
                paper.getTotalScore(),
                paper.getStatus().name(),
                paper.getStartAt(),
                paper.getEndAt(),
                paper.getPublishedAt(),
                paper.getCreatedBy(),
                itemList);
    }

    /**
     * 发布成功后组装返回：状态/窗口字段用入参与条件更新结果，不依赖受管实体的脏检查回写。
     */
    private PaperForExam toPublishedPaperForExam(Paper paper, List<PaperItem> items,
                                                 LocalDateTime startAt, LocalDateTime endAt,
                                                 LocalDateTime publishedAt) {
        List<PaperForExam.Item> itemList = items.stream()
                .map(i -> new PaperForExam.Item(
                        i.getQuestionId(),
                        i.getSortOrder(),
                        i.getScore(),
                        i.getTypeSnapshot(),
                        i.getStemSnapshot()))
                .toList();
        return new PaperForExam(
                paper.getId(),
                paper.getTitle(),
                paper.getTotalScore(),
                Paper.PaperStatus.PUBLISHED.name(),
                startAt,
                endAt,
                publishedAt,
                paper.getCreatedBy(),
                itemList);
    }
}
