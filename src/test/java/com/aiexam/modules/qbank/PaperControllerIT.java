package com.aiexam.modules.qbank;

// ============================================================================
// 归属任务：T4  Issue-41  组卷 DRAFT + ADR-001 基线快照
// 分支：feature/issue-41-paper-draft
// 仓库路径：src/test/java/com/aiexam/modules/qbank/PaperControllerIT.java
//
// 测试策略：Controller 切片测试（@WebMvcTest）+ Mockito mock Service。
// 不加载 JPA / 数据源，CI 无需 MySQL 即可跑通。
//
// 说明：组卷时的「基线快照深拷贝、事务原子性、非 ACTIVE 校验、锁题规则」属于
// Service 层纯逻辑，应另写 Service 单元测试（见本文件末尾清单）；本类只验证
// 路由、HTTP 状态码、响应 JSON 字段透传与 409/404 异常映射。
//
// ★ 提交前按仓库实际代码核对：控制器名、Service 接口与方法签名、异常类、路由路径。
// ============================================================================

import com.aiexam.modules.qbank.dto.request.PaperCreateReq;
import com.aiexam.modules.qbank.dto.response.PaperItemResp;
import com.aiexam.modules.qbank.dto.response.PaperResp;
import com.aiexam.modules.qbank.service.QbankService;
import com.aiexam.web.GlobalExceptionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaperController.class)
@Import(GlobalExceptionHandler.class)
@AutoConfigureMockMvc(addFilters = false)
class PaperControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private QbankService qbankService;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String TEACHER = "teacher-001";

    // ---------- T4-AC1：正常组卷 DRAFT，返回 201，快照字段随 items 透传 ----------
    @Test
    void createDraftPaper_valid_shouldReturn201() throws Exception {
        PaperCreateReq req = new PaperCreateReq();
        req.setTitle("第 1 次阶段测验");
        req.setQuestionIds(List.of("q-uuid-001", "q-uuid-002"));

        PaperItemResp item = new PaperItemResp();
        item.setQuestionId("q-uuid-001");
        item.setSortOrder(1);
        item.setScore(10);
        item.setTypeSnapshot("SHORT_ANSWER");
        item.setStemSnapshot("题干快照");
        item.setReferenceAnswerSnapshot("参考答案快照");
        item.setRubricJsonSnapshot("[{\"description\":\"要点A\",\"score\":10,\"sortOrder\":1}]");
        item.setTotalScoreSnapshot(10);

        PaperResp resp = new PaperResp();
        resp.setId("paper-uuid-001");
        resp.setTitle(req.getTitle());
        resp.setStatus("DRAFT");
        resp.setTotalScore(10);
        resp.setItems(List.of(item));

        when(qbankService.createDraftPaper(eq(TEACHER), any(PaperCreateReq.class)))
                .thenReturn(resp);

        mockMvc.perform(post("/api/v1/papers")
                        .principal(() -> TEACHER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.totalScore").value(10))
                .andExpect(jsonPath("$.items[0].questionId").value("q-uuid-001"))
                .andExpect(jsonPath("$.items[0].stemSnapshot").value("题干快照"))
                .andExpect(jsonPath("$.items[0].rubricJsonSnapshot").exists());
    }

    // ---------- T4-AC2：引用非 ACTIVE 题目 -> 409 QUESTION_NOT_ACTIVE ----------
    @Test
    void createDraftPaper_questionNotActive_shouldReturn409() throws Exception {
        when(qbankService.createDraftPaper(eq(TEACHER), any(PaperCreateReq.class)))
                .thenThrow(new com.aiexam.modules.qbank.exception.BusinessConflictException(
                        "QUESTION_NOT_ACTIVE"));

        String body = """
                {
                  "title": "非法组卷",
                  "questionIds": ["q-draft-009"]
                }
                """;

        mockMvc.perform(post("/api/v1/papers")
                        .principal(() -> TEACHER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUESTION_NOT_ACTIVE"));
    }

    // ---------- T4-AC3：受控命令 markPublished，DRAFT -> PUBLISHED（快照沿用基线，不重新生成） ----------
    @Test
    void markPublished_draftPaper_shouldReturnPublished() throws Exception {
        PaperResp resp = new PaperResp();
        resp.setId("paper-uuid-001");
        resp.setStatus("PUBLISHED");
        resp.setTotalScore(10);

        when(qbankService.markPublished(eq("paper-uuid-001"), eq(TEACHER)))
                .thenReturn(resp);

        // 路径以仓库 PaperController 实际映射为准：可能是 /papers/{id}/markPublished 或 /papers/{id}/publish
        mockMvc.perform(post("/api/v1/papers/paper-uuid-001/markPublished")
                        .principal(() -> TEACHER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
    }

    // ---------- T4-AC4：重复发布（试卷已非 DRAFT）-> 409 PAPER_NOT_DRAFT ----------
    @Test
    void markPublished_alreadyPublished_shouldReturn409() throws Exception {
        when(qbankService.markPublished(eq("paper-uuid-001"), eq(TEACHER)))
                .thenThrow(new com.aiexam.modules.qbank.exception.BusinessConflictException(
                        "PAPER_NOT_DRAFT"));

        mockMvc.perform(post("/api/v1/papers/paper-uuid-001/markPublished")
                        .principal(() -> TEACHER))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PAPER_NOT_DRAFT"));
    }
}

// ============================================================================
// 【需另补】Service 层单元测试（不连库，纯 Mockito 验证业务规则），建议新建：
//   src/test/java/com/aiexam/modules/qbank/QbankServiceImplTest.java
//
// 覆盖清单：
// [T3] 评分点分值求和 != totalScore -> 抛 RUBRIC_SCORE_MISMATCH
// [T3] 评分点描述命中 以及/等等/酌情/其他合理 -> 抛 RUBRIC_DESCRIPTION_VAGUE
// [T3] 题目被任一 PUBLISHED 试卷引用 -> 抛 QUESTION_ALREADY_USED（锁题规则）
// [T3] 非本人创建的题目 -> 拒绝修改（权限）
// [T4] 组卷时每道题的 type/stem/referenceAnswer/totalScore/rubric 被深拷贝进快照列
// [T4] paper_items 行数 == questionIds 长度；不一致则事务回滚（ADR-001 风险 R-01）
// [T4] markPublished 只改状态为 PUBLISHED，不重新生成快照（沿用组卷基线）
// [T4] 非 ACTIVE 题目入卷 -> 抛 QUESTION_NOT_ACTIVE
//
// 对齐核对：
// [ ] PaperController 实际路由：组卷 /papers、详情 /papers/{id}、发布命令路径（markPublished 或 publish）。
// [ ] Service 是否拆分为 QuestionService / PaperService；@MockBean 类型随之调整。
// [ ] 冲突异常类全限定名与 GlobalExceptionHandler 捕获类型一致；409 响应体字段（code/message）与 ApiError 一致。
// [ ] PaperItemResp 快照字段名与实体/契约一致（order 还是 sortOrder）。
// ============================================================================
