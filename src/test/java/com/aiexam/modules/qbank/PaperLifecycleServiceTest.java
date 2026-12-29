package com.aiexam.modules.qbank;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * PaperLifecycleService 单元测试（ADR-005 §7：Service 手动构造，不启动 Spring 上下文）。
 * 覆盖 ADR-004 验证方式：发布状态迁移、重复发布 409、关闭幂等、分值/窗口校验。
 */
class PaperLifecycleServiceTest {

    private PaperRepository paperRepository;
    private PaperItemRepository paperItemRepository;
    private PaperLifecycleService service;

    @BeforeEach
    void setUp() {
        paperRepository = mock(PaperRepository.class);
        paperItemRepository = mock(PaperItemRepository.class);
        service = new PaperLifecycleService(paperRepository, paperItemRepository);
    }

    private Paper draftPaper(String id, String createdBy, int totalScore) {
        Paper p = new Paper();
        p.setId(id);
        p.setTitle("期中考试");
        p.setStatus(Paper.PaperStatus.DRAFT);
        p.setTotalScore(totalScore);
        p.setCreatedBy(createdBy);
        return p;
    }

    private PaperItem item(String paperId, String questionId, int score, int order) {
        PaperItem i = new PaperItem();
        i.setPaperId(paperId);
        i.setQuestionId(questionId);
        i.setScore(score);
        i.setSortOrder(order);
        i.setTypeSnapshot("SHORT_ANSWER");
        i.setStemSnapshot("题干" + questionId);
        return i;
    }

    @Test
    void markPublished_success_returnsPaperForExam() {
        Paper paper = draftPaper("p-1", "t-1", 30);
        List<PaperItem> items = List.of(
                item("p-1", "q-1", 10, 1),
                item("p-1", "q-2", 20, 2));
        when(paperRepository.findById("p-1")).thenReturn(java.util.Optional.of(paper));
        when(paperItemRepository.findByPaperIdOrderBySortOrderAsc("p-1")).thenReturn(items);

        LocalDateTime publishedAt = LocalDateTime.now();
        LocalDateTime start = publishedAt.plusMinutes(10);
        LocalDateTime end = start.plusHours(2);
        when(paperRepository.publishIfDraft(
                eq("p-1"), eq(start), eq(end), eq(publishedAt),
                eq(Paper.PaperStatus.DRAFT), eq(Paper.PaperStatus.PUBLISHED)))
                .thenReturn(1);
        PaperForExam result = service.markPublished("p-1", "t-1", start, end, publishedAt);

        assertNotNull(result);
        assertEquals("PUBLISHED", result.getStatus());
        assertEquals(30, result.getTotalScore());
        assertEquals(2, result.getItems().size());
        assertEquals(start, result.getStartAt());
        assertEquals(end, result.getEndAt());
        verify(paperRepository).publishIfDraft(
                eq("p-1"), eq(start), eq(end), eq(publishedAt),
                eq(Paper.PaperStatus.DRAFT), eq(Paper.PaperStatus.PUBLISHED));
    }

    @Test
    void markPublished_notFound_throwsPAPER_NOT_FOUND() {
        when(paperRepository.findById("missing")).thenReturn(java.util.Optional.empty());

        PaperValidationException ex = assertThrows(PaperValidationException.class,
                () -> service.markPublished("missing", "t-1",
                        LocalDateTime.now().plusMinutes(10),
                        LocalDateTime.now().plusHours(2),
                        LocalDateTime.now()));
        assertEquals("PAPER_NOT_FOUND", ex.getCode());
        verify(paperRepository, never()).publishIfDraft(any(), any(), any(), any(), any(), any());
    }

    @Test
    void markPublished_conditionUpdateAffectsZeroRows_throwsPAPER_NOT_DRAFT() {
        Paper paper = draftPaper("p-1", "t-1", 30);
        when(paperRepository.findById("p-1")).thenReturn(java.util.Optional.of(paper));
        when(paperItemRepository.findByPaperIdOrderBySortOrderAsc("p-1"))
                .thenReturn(List.of(item("p-1", "q-1", 10, 1), item("p-1", "q-2", 20, 2)));

        LocalDateTime publishedAt = LocalDateTime.now();
        LocalDateTime start = publishedAt.plusMinutes(10);
        LocalDateTime end = start.plusHours(2);
        // 条件更新影响 0 行：并发/重复发布（期间已被他人发布）
        when(paperRepository.publishIfDraft(
                eq("p-1"), eq(start), eq(end), eq(publishedAt),
                eq(Paper.PaperStatus.DRAFT), eq(Paper.PaperStatus.PUBLISHED)))
                .thenReturn(0);

        PaperValidationException ex = assertThrows(PaperValidationException.class,
                () -> service.markPublished("p-1", "t-1", start, end, publishedAt));
        assertEquals("PAPER_NOT_DRAFT", ex.getCode());
        verify(paperRepository).publishIfDraft(
                eq("p-1"), eq(start), eq(end), eq(publishedAt),
                eq(Paper.PaperStatus.DRAFT), eq(Paper.PaperStatus.PUBLISHED));
    }

    @Test
    void markPublished_notOwner_throwsForbidden() {
        Paper paper = draftPaper("p-1", "t-1", 30);
        when(paperRepository.findById("p-1")).thenReturn(java.util.Optional.of(paper));

        PaperValidationException ex = assertThrows(PaperValidationException.class,
                () -> service.markPublished("p-1", "t-2",
                        LocalDateTime.now().plusMinutes(10),
                        LocalDateTime.now().plusHours(2),
                        LocalDateTime.now()));
        assertEquals("FORBIDDEN", ex.getCode());
        verify(paperRepository, never()).publishIfDraft(any(), any(), any(), any(), any(), any());
    }

    @Test
    void markPublished_alreadyPublished_throwsPAPER_NOT_DRAFT() {
        Paper paper = draftPaper("p-1", "t-1", 30);
        paper.setStatus(Paper.PaperStatus.PUBLISHED);
        when(paperRepository.findById("p-1")).thenReturn(java.util.Optional.of(paper));

        PaperValidationException ex = assertThrows(PaperValidationException.class,
                () -> service.markPublished("p-1", "t-1",
                        LocalDateTime.now().plusMinutes(10),
                        LocalDateTime.now().plusHours(2),
                        LocalDateTime.now()));
        assertEquals("PAPER_NOT_DRAFT", ex.getCode());
    }

    @Test
    void markPublished_emptyItems_throwsEMPTY_PAPER() {
        Paper paper = draftPaper("p-1", "t-1", 30);
        when(paperRepository.findById("p-1")).thenReturn(java.util.Optional.of(paper));
        when(paperItemRepository.findByPaperIdOrderBySortOrderAsc("p-1")).thenReturn(List.of());

        PaperValidationException ex = assertThrows(PaperValidationException.class,
                () -> service.markPublished("p-1", "t-1",
                        LocalDateTime.now().plusMinutes(10),
                        LocalDateTime.now().plusHours(2),
                        LocalDateTime.now()));
        assertEquals("EMPTY_PAPER", ex.getCode());
    }

    @Test
    void markPublished_scoreMismatch_throwsPAPER_SCORE_MISMATCH() {
        Paper paper = draftPaper("p-1", "t-1", 99); // 总分与 items 和不一致
        when(paperRepository.findById("p-1")).thenReturn(java.util.Optional.of(paper));
        when(paperItemRepository.findByPaperIdOrderBySortOrderAsc("p-1"))
                .thenReturn(List.of(item("p-1", "q-1", 10, 1), item("p-1", "q-2", 20, 2)));

        PaperValidationException ex = assertThrows(PaperValidationException.class,
                () -> service.markPublished("p-1", "t-1",
                        LocalDateTime.now().plusMinutes(10),
                        LocalDateTime.now().plusHours(2),
                        LocalDateTime.now()));
        assertEquals("PAPER_SCORE_MISMATCH", ex.getCode());
    }

    @Test
    void markPublished_invalidWindow_throwsINVALID_EXAM_WINDOW() {
        Paper paper = draftPaper("p-1", "t-1", 30);
        when(paperRepository.findById("p-1")).thenReturn(java.util.Optional.of(paper));
        when(paperItemRepository.findByPaperIdOrderBySortOrderAsc("p-1"))
                .thenReturn(List.of(item("p-1", "q-1", 10, 1), item("p-1", "q-2", 20, 2)));

        // endAt 早于 startAt
        PaperValidationException ex = assertThrows(PaperValidationException.class,
                () -> service.markPublished("p-1", "t-1",
                        LocalDateTime.now().plusHours(2),
                        LocalDateTime.now().plusMinutes(10),
                        LocalDateTime.now()));
        assertEquals("INVALID_EXAM_WINDOW", ex.getCode());
    }

    @Test
    void markPublished_endAtExpired_throwsINVALID_EXAM_WINDOW() {
        Paper paper = draftPaper("p-1", "t-1", 30);
        when(paperRepository.findById("p-1")).thenReturn(java.util.Optional.of(paper));
        when(paperItemRepository.findByPaperIdOrderBySortOrderAsc("p-1"))
                .thenReturn(List.of(item("p-1", "q-1", 10, 1), item("p-1", "q-2", 20, 2)));

        // endAt 已过 publishedAt（即发布时刻窗口已过期）
        LocalDateTime publishedAt = LocalDateTime.now();
        LocalDateTime start = publishedAt.minusHours(2);
        LocalDateTime end = publishedAt.minusHours(1);

        PaperValidationException ex = assertThrows(PaperValidationException.class,
                () -> service.markPublished("p-1", "t-1", start, end, publishedAt));
        assertEquals("INVALID_EXAM_WINDOW", ex.getCode());
        verify(paperRepository, never()).publishIfDraft(any(), any(), any(), any(), any(), any());
    }

    @Test
    void markClosed_success_transitionsToClosed() {
        Paper paper = draftPaper("p-1", "t-1", 30);
        paper.setStatus(Paper.PaperStatus.PUBLISHED);
        when(paperRepository.findById("p-1")).thenReturn(java.util.Optional.of(paper));
        when(paperRepository.closeIfPublished(
                eq("p-1"), eq(Paper.PaperStatus.PUBLISHED), eq(Paper.PaperStatus.CLOSED)))
                .thenReturn(1);

        service.markClosed("p-1");
        verify(paperRepository).closeIfPublished(
                eq("p-1"), eq(Paper.PaperStatus.PUBLISHED), eq(Paper.PaperStatus.CLOSED));
    }

    @Test
    void markClosed_alreadyClosed_isIdempotent() {
        Paper paper = draftPaper("p-1", "t-1", 30);
        paper.setStatus(Paper.PaperStatus.CLOSED);
        when(paperRepository.findById("p-1")).thenReturn(java.util.Optional.of(paper));

        service.markClosed("p-1");
        verify(paperRepository, never()).closeIfPublished(any(), any(), any());
    }

    @Test
    void markClosed_draft_throwsPAPER_NOT_PUBLISHED() {
        Paper paper = draftPaper("p-1", "t-1", 30);
        when(paperRepository.findById("p-1")).thenReturn(java.util.Optional.of(paper));

        PaperValidationException ex = assertThrows(PaperValidationException.class,
                () -> service.markClosed("p-1"));
        assertEquals("PAPER_NOT_PUBLISHED", ex.getCode());
        verify(paperRepository, never()).closeIfPublished(any(), any(), any());
    }

    @Test
    void markClosed_conditionUpdateAffectsZeroRows_isIdempotent() {
        // 并发关闭：findById 时仍 PUBLISHED，但条件更新时已被他人关闭为 CLOSED → 影响 0 行，幂等成功
        Paper paper = draftPaper("p-1", "t-1", 30);
        paper.setStatus(Paper.PaperStatus.PUBLISHED);
        when(paperRepository.findById("p-1")).thenReturn(java.util.Optional.of(paper));
        when(paperRepository.closeIfPublished(
                eq("p-1"), eq(Paper.PaperStatus.PUBLISHED), eq(Paper.PaperStatus.CLOSED)))
                .thenReturn(0);

        service.markClosed("p-1");
        verify(paperRepository).closeIfPublished(
                eq("p-1"), eq(Paper.PaperStatus.PUBLISHED), eq(Paper.PaperStatus.CLOSED));
    }

    @Test
    void findDuePapers_returnsOnlyPublishedAndDue() {
        Paper due = draftPaper("p-1", "t-1", 30);
        due.setStatus(Paper.PaperStatus.PUBLISHED);
        due.setEndAt(LocalDateTime.now().minusMinutes(5));
        when(paperRepository.findByStatusAndEndAtLessThanEqual(
                eq(Paper.PaperStatus.PUBLISHED), any(LocalDateTime.class)))
                .thenReturn(List.of(due));

        List<PaperDue> result = service.findDuePapers(LocalDateTime.now());
        assertEquals(1, result.size());
        assertEquals("p-1", result.get(0).paperId());
    }

    @Test
    void getPaperSnapshot_returnsFrozenItems() {
        Paper paper = draftPaper("p-1", "t-1", 30);
        paper.setStatus(Paper.PaperStatus.PUBLISHED);
        when(paperRepository.findById("p-1")).thenReturn(java.util.Optional.of(paper));
        when(paperItemRepository.findByPaperIdOrderBySortOrderAsc("p-1"))
                .thenReturn(List.of(item("p-1", "q-1", 10, 1), item("p-1", "q-2", 20, 2)));

        PaperForExam snapshot = service.getPaperSnapshot("p-1");
        assertEquals(2, snapshot.getItems().size());
        assertEquals("q-1", snapshot.getItems().get(0).getQuestionId());
        assertEquals("题干q-1", snapshot.getItems().get(0).getStem());
    }

    @Test
    void getPaperSnapshot_notFound_throwsPAPER_NOT_FOUND() {
        when(paperRepository.findById("missing")).thenReturn(java.util.Optional.empty());
        PaperValidationException ex = assertThrows(PaperValidationException.class,
                () -> service.getPaperSnapshot("missing"));
        assertEquals("PAPER_NOT_FOUND", ex.getCode());
    }
}
